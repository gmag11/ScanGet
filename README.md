<p align="center">
  <img src="metadata/en-US/images/icon.png" alt="ScanGet icon" width="120" />
</p>

<h1 align="center">ScanGet</h1>

<p align="center">
  Scan and organize your documents on Android.
<br/>Everything stays on your device.
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: GPLv3" src="https://img.shields.io/badge/license-GPLv3-blue"></a>
  <a href="https://github.com/pynicolas/FairScan"><img alt="Based on FairScan" src="https://img.shields.io/badge/based%20on-FairScan-0fae57"></a>
</p>

---

ScanGet is a document scanner for Android that keeps your scans in a library, so that you can
reopen, edit and export them again at any time.

## Based on FairScan

**ScanGet is a fork of [FairScan](https://github.com/pynicolas/FairScan)**, created by
[Pierre-Yves Nicolas](https://github.com/pynicolas) and its contributors. The scanner at the heart
of this app is their work: document detection and the model behind it, perspective correction, the
base image enhancement, PDF generation, most translations and the icon. Thank you!

ScanGet is an independent project. It is not affiliated with FairScan or endorsed by its authors, so
please report problems with ScanGet [here](https://github.com/gmag11/ScanGet/issues), not to them.

**Which one do you want?** FairScan is deliberately simple: a clean PDF in seconds, with no manual
adjustments. If that is what you need, use [the original](https://github.com/pynicolas/FairScan).
ScanGet is for those who also want to keep their documents and have more control over each page.

## What ScanGet adds

- **Document library**: every scan is saved automatically, with its original photos and your edits.
  Search by name, and share or delete several documents at once.
- **Your own folder**: the library is kept in a folder you choose, and stays there if you uninstall
  the app. ScanGet only gets access to that folder.
- **More filters**: Lighten, Enhance, No shadows and Negative, besides Original, Color, Grayscale
  and Black & white.
- **Adjustments for each page**: brightness, contrast, saturation, detail, shadow removal and
  threshold, depending on the filter, with a live preview.
- **Straight lines**: straighten the curved text lines of open books and curled paper, page by page or
  by default.
- **Page management**: see all the pages in a grid, reorder them, and delete, copy or move them to
  another document. Swipe between pages in the editor.
- **Export of selected pages**, together or each one in its own file.
- **Easier cropping**: drag the sides of the outline as well as its corners.
- **Text recognition when saving**: optional, in the background.
- **Torch always on**: optional.

## What it shares with FairScan

- Automatic document detection, perspective correction and image enhancement
- Export to PDF or JPEG, with optional text recognition (OCR) in PDFs
- All the processing is done on your device
- No ads and no tracking
- Open source, GPLv3

## Requirements and permissions

Android 8.0 or later, and a camera. ScanGet asks for:

- **Camera**, to scan
- **Internet**, only to download the OCR languages you choose
- **Storage**, only on old Android versions, to save exported files to Downloads

## Download

APKs are published in the [releases](https://github.com/gmag11/ScanGet/releases) of this repository.
Choose `arm64-v8a` for almost any current phone, or `universal` if you are not sure.

ScanGet has its own application id (`net.gmartin.scanget`), so it can be installed alongside FairScan.

The APKs are signed with the certificate with this SHA-256 fingerprint, which is not FairScan's:

`DB:47:37:B5:19:64:DE:C5:AA:E1:D6:7B:79:2D:DD:FD:77:4F:A0:2B:48:3E:39:5B:AA:4E:3B:0E:B5:28:C9:E3`

To check a downloaded APK:

```bash
apksigner verify --print-certs ScanGet-*.apk
```

## Scan to PDF from other apps

Other Android apps can start ScanGet to scan a document and get a PDF back. The intent is the same as
FairScan's, so apps made for it also work with ScanGet:

Intent action: `org.fairscan.app.action.SCAN_TO_PDF`

- ScanGet opens directly on the camera, and the user scans one or more pages
- The PDF is returned to the calling app as a URI with a limited lifetime: copy its content
  immediately, as it is deleted later
- These scans are not saved to the library

If both apps are installed, Android may ask which one to use. FairScan provides an example app:
[fairscan-intent-sample](https://github.com/pynicolas/fairscan-intent-sample).

## Build

```bash
./gradlew assembleRelease
```

Add `-PuniversalApk` to also get an APK with all the ABIs. The build downloads FairScan's
segmentation model automatically.

To run the tests:

```bash
./gradlew :app:testDebugUnitTest :imageprocessing:test
```

Release APKs are signed with the key described in `../keys/key.properties`, or else with the
`RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD` Gradle
properties. Without either, they are left unsigned.

## Contributing

Problems, ideas and pull requests are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md).

## Technical details

- [Jetpack Compose](https://developer.android.com/compose) for the UI
- [CameraX](https://developer.android.com/media/camera/camerax) for image capture
- [LiteRT](https://ai.google.dev/edge/litert) to run the segmentation model that detects documents
- [OpenCV](https://opencv.org/) for perspective correction and image enhancement
- [Tesseract](https://github.com/tesseract-ocr/tesseract) for text recognition (OCR)
- [PDFBox-Android](https://github.com/TomRoush/PdfBox-Android) for PDF generation

The [segmentation model](https://github.com/pynicolas/fairscan-segmentation-model) and the
[public dataset](https://github.com/pynicolas/fairscan-dataset) it was trained with are part of the
FairScan project.

## License

ScanGet is licensed under the GNU GPLv3, like FairScan. See [LICENSE](LICENSE) for details.

- Original work: Copyright 2025-2026 The FairScan authors
- Changes made in this fork: Copyright 2026 Germán Martín
