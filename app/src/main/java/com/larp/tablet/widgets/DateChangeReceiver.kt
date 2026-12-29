package com.larp.tablet.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.larp.tablet.data.LarpRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Automatically refreshes all 4 home-screen widgets at midnight / date rollover
 * or when the user changes date/timezone, so Today and the current week always stay current.
 */
class DateChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                LarpRepository.refreshAllWidgetsSuspend(context.applicationContext)
            } finally {
                pending.finish()
            }
        }
    }
}
