package com.mermela.nearby.core.util

import android.content.Context
import android.content.Intent

/**
 * Full process restart — relaunches the app from its launcher entry and
 * kills the current process. Used after a guest upgrades to a real account
 * so every singleton, cache and ViewModel rebuilds under the new identity.
 */
fun restartApp(context: Context) {
    val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
    val component = launch?.component
    if (component != null) {
        context.startActivity(Intent.makeRestartActivityTask(component))
    }
    Runtime.getRuntime().exit(0)
}
