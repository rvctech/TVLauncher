package com.leantv.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast

/**
 * Opens the TV manufacturer's own settings pages. Android has no public API
 * for switching HDMI inputs from a third-party launcher, so HDMI/CEC is
 * reached through the system settings activity when the firmware exposes it.
 */
object TvSettingsIntents {

    fun wifi(context: Context) = launch(
        context,
        listOf(
            Intent(Settings.ACTION_WIFI_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        ),
    )

    fun bluetooth(context: Context) = launch(
        context,
        listOf(
            Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        ),
    )

    fun hdmi(context: Context) = launch(
        context,
        listOf(
            Intent("android.settings.HDMI_SETTINGS"),
            Intent("com.android.settings.action.HDMI_SETTINGS"),
            Intent(Intent.ACTION_MAIN).setComponent(
                ComponentName(
                    "com.android.settings",
                    "com.android.settings.Settings\$HdmiControlSettingsActivity",
                ),
            ),
            Intent(Settings.ACTION_DISPLAY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        ),
    )

    fun settings(context: Context) = launch(
        context,
        listOf(Intent(Settings.ACTION_SETTINGS)),
    )

    /** Android's own per-app page (permissions, storage, uninstall, ...). */
    fun appInfo(context: Context, packageName: String) = launch(
        context,
        listOf(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            },
        ),
    )

    fun addAccount(context: Context) = launch(
        context,
        listOf(
            Intent(Settings.ACTION_ADD_ACCOUNT).apply {
                putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayOf("com.google"))
            },
            Intent(Settings.ACTION_SYNC_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        ),
    )

    private fun launch(context: Context, candidates: List<Intent>) {
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    return
                }
            } catch (e: Exception) {
                // Try the next candidate.
            }
        }
        Toast.makeText(context, "This TV does not expose that settings page", Toast.LENGTH_SHORT).show()
    }
}
