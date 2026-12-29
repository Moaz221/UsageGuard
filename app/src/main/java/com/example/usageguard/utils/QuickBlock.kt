package com.example.usageguard.utils

import android.content.Context
import android.content.Intent
import com.example.usageguard.data.BlockListDataStore
import com.example.usageguard.data.BlockReason
import com.example.usageguard.data.ProtectedAppsDataStore
import com.example.usageguard.data.repository.DataUsageRepository
import com.example.usageguard.data.service.SmartVpnService
import com.example.usageguard.data.settings.SettingsDataStore
import com.example.usageguard.ui.apps.AppItem
import kotlinx.coroutines.flow.first

/**
 * حجب "أعلى تطبيق مستهلك" بضغطة واحدة، من الإشعار أو الـwidget.
 */
object QuickBlock {

    suspend fun blockTopApp(context: Context): AppItem? {
        val settings = SettingsDataStore(context)
        val repository = DataUsageRepository(context)
        val blockList = BlockListDataStore(context)
        val protectedStore = ProtectedAppsDataStore(context)

        val period = settings.limitPeriod.first()
        val startDay = settings.billingCycleStartDay.first()
        val cycleStart = BillingCycle.startMillis(period, startDay)

        val apps = repository.getAppsDataUsage(cycleStart, includeWifi = false).first()

        val top = LimitEvaluator.selectAutoBlock(
            apps = apps,
            mode = "TOP_3",
            protectedPackages = protectedStore.protectedPackages.first(),
            alreadyBlocked = blockList.blockedPackages.first(),
            selfPackage = context.packageName,
            maxCount = 1
        ).firstOrNull() ?: return null

        blockList.addToBlockList(top.packageName, BlockReason.LIMIT)
        notifyShield(context)
        return top
    }

    /** بنبلّغ خدمة الحماية (لو شغالة) إن قايمة الحجب اتغيرت */
    private fun notifyShield(context: Context) {
        context.sendBroadcast(
            Intent(SmartVpnService.UPDATE_BLOCK_LIST_ACTION).setPackage(context.packageName)
        )
    }
}
