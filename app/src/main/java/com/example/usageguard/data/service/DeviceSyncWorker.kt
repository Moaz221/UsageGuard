package com.example.usageguard.data.service

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.usageguard.data.DeviceSummaryBuilder
import com.example.usageguard.data.DevicesStore
import com.example.usageguard.data.repository.DevicesRepository
import com.example.usageguard.data.repository.SyncResult
import java.util.concurrent.TimeUnit

/**
 * مزامنة الأجهزة في الخلفية كل ١٥ دقيقة:
 * بنبعت ملخصنا للابتوب بس لو اتغير، وبنقرا اللي عنده.
 * من غير ربط مفيش أي شغل بيتعمل.
 */
class DeviceSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val store = DevicesStore(context)
        val link = store.link() ?: return Result.success()

        val summary = DeviceSummaryBuilder(context).build()
        val signature = summary.contentSignature()
        val changed = signature != store.lastPushedSignature()

        val repository = DevicesRepository()
        if (changed && repository.pushSummary(link, summary)) {
            store.setLastPushedSignature(signature)
        }

        when (val result = repository.fetchDevices(link)) {
            is SyncResult.Success -> {
                store.saveRemoteDevices(result.devices)
                store.setLastSync(System.currentTimeMillis())
            }
            is SyncResult.Failure -> Unit
        }
        return Result.success()
    }

    companion object {
        private const val PERIODIC_NAME = "device-sync"

        /** بيتنادى مرة واحدة: عند الربط وعند فتح التطبيق لو فيه ربط محفوظ */
        fun ensureScheduled(context: Context) {
            if (DevicesStore(context).link() == null) return
            val request = PeriodicWorkRequestBuilder<DeviceSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_NAME)
        }
    }
}
