package au.com.skater901.wc3.utilities.coroutines

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.cancellation.CancellationException

public suspend fun ensureActive(t: Throwable) {
    if (t is CancellationException) {
        currentCoroutineContext().ensureActive()
    }
}