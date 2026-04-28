package com.demo.lib.storage.impl

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.demo.lib.network.NetworkClient
import com.demo.lib.storage.OperationState
import com.demo.lib.storage.impl.dao.PendingOperationDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Background sync worker that drains pending operations.
 *
 * Uses atomic CAS (Compare-And-Swap) via [PendingOperationDao.claimForSync]
 * to prevent dual execution by concurrent workers or the live sync path.
 *
 * Retry strategy:
 * - On retryable errors: resets state to PENDING and returns [Result.retry()]
 *   (WorkManager re-schedules with exponential backoff)
 * - On permanent errors: sets state to FAILED and returns [Result.failure()]
 *
 * In a Hilt-wired app, this uses `@HiltWorker` + `@AssistedInject`.
 * For the demo, dependencies are passed via constructor.
 */
class SyncWorker(
    context: Context,
    params: WorkerParameters,
    private val dao: PendingOperationDao,
    private val networkClient: NetworkClient,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val key = inputData.getString(KEY_IDEMPOTENCY) ?: return@withContext Result.failure()

        // CAS claim: if another path already claimed this operation, we bail
        val claimed = dao.claimForSync(key)
        if (claimed == 0) return@withContext Result.success() // already being handled

        try {
            val response = networkClient.request(
                method = "POST",
                path = "/v1/operations/sync",
                body = mapOf("idempotencyKey" to key),
            )

            response.fold(
                onSuccess = { resp ->
                    if (resp.statusCode in 200..299) {
                        dao.updateState(key, OperationState.CONFIRMED.name)
                        Result.success()
                    } else if (resp.statusCode in 500..599) {
                        // Server error — retryable
                        dao.updateState(key, OperationState.PENDING.name)
                        Result.retry()
                    } else {
                        // Client error — permanent failure
                        dao.updateState(key, OperationState.FAILED.name)
                        Result.failure()
                    }
                },
                onFailure = {
                    // Transport error — retryable
                    dao.updateState(key, OperationState.PENDING.name)
                    Result.retry()
                },
            )
        } catch (e: Exception) {
            dao.updateState(key, OperationState.FAILED.name)
            Result.failure()
        }
    }

    companion object {
        const val KEY_IDEMPOTENCY = "idempotencyKey"
    }
}
