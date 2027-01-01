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
package org.fairscan.app

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain

/**
 * For the end of a test that sets [main] as Dispatchers.Main: cancels [scopes] and resets Main once
 * their coroutines have ended. Some may still be finishing on IO threads: without Main they fail when
 * they try to resume on it, and the failure lands on another test.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun cancelAndResetMain(main: TestDispatcher, vararg scopes: CoroutineScope?) {
    val jobs = scopes.mapNotNull { it?.coroutineContext?.get(Job) }
    jobs.forEach { it.cancel() }
    // Nothing else runs what is waiting for Main once the test is over: just joining could last forever
    val deadline = System.currentTimeMillis() + 10_000
    while (jobs.any { !it.isCompleted }) {
        main.scheduler.advanceUntilIdle()
        check(System.currentTimeMillis() < deadline) { "The coroutines of the test do not end" }
        Thread.sleep(1)
    }
    Dispatchers.resetMain()
}
