/*
 * Copyright 2025-2026 The FairScan authors
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation, either version 3 of the License, or (at your option)
 * any later version.
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
 * more details.
 * You should have received a copy of the GNU General Public License along with
 * this program. If not, see <https://www.gnu.org/licenses/>.
 */
package org.fairscan.app.platform

import android.graphics.Bitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import org.fairscan.app.data.ImageTransformations
import org.fairscan.app.domain.CapturedPage
import org.fairscan.app.domain.EncodedImage
import org.fairscan.app.domain.ExportQuality
import org.fairscan.app.domain.Jpeg
import org.fairscan.app.domain.PageMetadata
import org.fairscan.app.domain.Png
import org.fairscan.app.domain.Rotation
import org.fairscan.app.ui.screens.settings.DefaultColorMode
import org.fairscan.imageprocessing.Adjustments
import org.fairscan.imageprocessing.ColorMode
import org.fairscan.imageprocessing.ImageSize
import org.fairscan.imageprocessing.Mask
import org.fairscan.imageprocessing.OpticalMeasures
import org.fairscan.imageprocessing.Point
import org.fairscan.imageprocessing.Quad
import org.fairscan.imageprocessing.autoColorMode
import org.fairscan.imageprocessing.createQuad
import org.fairscan.imageprocessing.decodeJpegOrPng
import org.fairscan.imageprocessing.decodeReductionFor
import org.fairscan.imageprocessing.encodedImageSize
import org.fairscan.imageprocessing.extractDocument
import org.fairscan.imageprocessing.resizeForMaxPixels
import org.fairscan.imageprocessing.rotate
import org.fairscan.imageprocessing.scaledTo
import org.fairscan.imageprocessing.straightenLines
import org.opencv.android.Utils
import org.opencv.core.CvException
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.min

class ImageProcessor(
    private val thumbnailSizePx: Int,
    private val gridThumbnailSizePx: Int = thumbnailSizePx,
) : ImageTransformations {

    override fun rotate(input: EncodedImage, rotationDegrees: Int): EncodedImage {
        return transform(input, ExportQuality.BALANCED.jpegQuality) {
            rotate(it, rotationDegrees)
        }
    }

    override fun resizeToThumbnail(input: EncodedImage): EncodedImage =
        resizeTo(input, thumbnailSizePx)

    override fun resizeToGridThumbnail(input: EncodedImage): EncodedImage =
        resizeTo(input, gridThumbnailSizePx)

    private fun resizeTo(input: EncodedImage, maxSizePx: Int): EncodedImage {
        val maxSize = maxSizePx.toFloat()
        // A JPEG is decoded already reduced (1/2, 1/4 or 1/8) as far as the thumbnail allows: much
        // faster than decoding the whole page to shrink it afterwards
        val reduction = (input as? Jpeg)
            ?.let { encodedImageSize(it.bytes) }
            ?.let { (width, height) -> decodeReductionFor(width, height, maxSizePx) }
            ?: 1
        val src = if (reduction > 1) decodeJpegOrPng(input.bytes, reduction) else input.toMat()
        var scaled: Mat? = null
        try {
            val ratio = min(maxSize / src.width(), maxSize / src.height())
            val newW = (src.width() * ratio).toDouble()
            val newH = (src.height() * ratio).toDouble()
            scaled = Mat()
            try {
                Imgproc.resize(src, scaled, Size(newW, newH))
            } catch (e: CvException) {
                val msg = "Resize failed. src=${src.width()}x${src.height()} dst=${newW}x${newH}"
                throw IllegalStateException(msg, e)
            }
            return when (input) {
                is Jpeg -> Jpeg.fromMat(scaled, 85)
                is Png -> Png.fromMat(scaled)
            }
        } finally {
            src.release()
            scaled?.release()
        }
    }

    private fun transform(
        inputImage: EncodedImage,
        jpegQuality: Int,
        transform: (Mat) -> Mat,
    ): EncodedImage {
        val input = inputImage.toMat()
        var output: Mat? = null
        try {
            output = transform.invoke(input)
            return when (inputImage) {
                is Jpeg -> Jpeg.fromMat(output, jpegQuality)
                is Png -> Png.fromMat(output)
            }
        } finally {
            input.release()
            output?.release()
        }
    }

    override fun process(
        source: Jpeg,
        metadata: PageMetadata,
        colorMode: ColorMode,
        adjustments: Adjustments,
    ): EncodedImage {
        val baseRotation = metadata.baseRotation
        return processedImage(source, metadata, baseRotation, colorMode, ExportQuality.BALANCED, adjustments)
    }
}

fun processedImage(
    source: Jpeg,
    metadata: PageMetadata,
    rotation: Rotation,
    colorMode: ColorMode,
    exportQuality: ExportQuality,
    adjustments: Adjustments = Adjustments.NEUTRAL,
): EncodedImage {
    val rotationDegrees = rotation.degrees
    var sourceMat: Mat? = null
    var page: Mat? = null
    try {
        sourceMat = source.toMat()
        val quad = metadata.normalizedQuad.scaledTo(1, 1, sourceMat.width(), sourceMat.height())
        page = extractDocument(sourceMat, quad, rotationDegrees, colorMode, metadata.autoColorMode,
            exportQuality.maxPixels(colorMode), metadata.opticalMeasures, adjustments)
        return encodeImage(page, colorMode, exportQuality)
    } finally {
        sourceMat?.release()
        page?.release()
    }
}

fun extractDocumentFromBitmap(
    source: Bitmap,
    quadInMask: Quad?,
    rotationDegrees: Int,
    mask: Mask?,
    viewModelScope: CoroutineScope,
    defaultColorMode: DefaultColorMode = DefaultColorMode.AUTO,
    opticalMeasures: OpticalMeasures?,
    adjustments: Adjustments = Adjustments.NEUTRAL,
): CapturedPage {
    val exportQuality = ExportQuality.BALANCED
    var colorMode = ColorMode.COLOR
    var autoColorMode = colorMode
    var normalizedQuad = createQuad(listOf(
        Point(0.0, 0.0), Point(0.0, 1.0), Point(1.0, 1.0), Point(1.0, 0.0))
    )
    var page: Mat

    val rgba = Mat()
    Utils.bitmapToMat(source, rgba)
    val bgr = Mat()
    Imgproc.cvtColor(rgba, bgr, Imgproc.COLOR_RGBA2BGR)
    rgba.release()

    if (mask == null || quadInMask == null) {
        // No document detected
        val resized = resizeForMaxPixels(bgr, exportQuality.maxPixels(ColorMode.COLOR).toDouble())
        val straightened = if (adjustments.straightenLines) straightenLines(resized) else resized
        page = rotate(straightened, rotationDegrees)
        resized.release()
        straightened.release()
    } else {
        val quad = quadInMask.scaledTo(mask.width, mask.height, source.width, source.height)
        normalizedQuad = quad.scaledTo(source.width, source.height, 1, 1)
        autoColorMode = autoColorMode(bgr, mask, quad)
        colorMode = defaultColorMode.colorMode ?: autoColorMode
        page = extractDocument(bgr, quad, rotationDegrees, colorMode, autoColorMode,
            exportQuality.maxPixels(colorMode), opticalMeasures, adjustments)
    }

    val encodedImage = encodeImage(page, colorMode, exportQuality)

    bgr.release()
    page.release()

    val baseRotation = Rotation.fromDegrees(rotationDegrees)
    val sourceSize = ImageSize(source.width, source.height)
    val metadata =
        PageMetadata(normalizedQuad, baseRotation, autoColorMode, sourceSize, opticalMeasures)
    val sourceJpegDeferred = viewModelScope.async(Dispatchers.IO) {
        compressSource(source)
    }
    return CapturedPage(encodedImage, sourceJpegDeferred, metadata, colorMode, adjustments)
}

private fun encodeImage(image: Mat, colorMode: ColorMode, quality: ExportQuality): EncodedImage {
    return if (colorMode.isBitonal)
        Png.fromMat(image)
    else
        Jpeg.fromMat(image, quality.jpegQuality)
}

private fun compressSource(source: Bitmap): Jpeg {
    val rgba = Mat()
    Utils.bitmapToMat(source, rgba)
    val bgr = Mat()
    Imgproc.cvtColor(rgba, bgr, Imgproc.COLOR_RGBA2BGR)
    rgba.release()
    return try {
        Jpeg.fromMat(bgr, 90)
    } finally {
        bgr.release()
    }
}
