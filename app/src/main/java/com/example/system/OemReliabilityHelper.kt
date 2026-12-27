package com.example.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

data class OemAutoStartGuide(
    val manufacturerLabel: String,
    val stepsSummary: String,
    val candidateComponents: List<Pair<String, String>>
)

object OemReliabilityHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(PowerManager::class.java) ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val directIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(directIntent) }
            .onFailure { openAppDetailsSettings(context) }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun guideForManufacturer(manufacturerRaw: String = Build.MANUFACTURER.orEmpty()): OemAutoStartGuide {
        val m = manufacturerRaw.lowercase()
        return when {
            m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") -> OemAutoStartGuide(
                manufacturerLabel = "Xiaomi / MIUI / HyperOS",
                stepsSummary = "Enable Autostart for Cadence and set Battery saver to No restrictions so timers and Shield survive cleanup.",
                candidateComponents = listOf(
                    "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity"
                )
            )
            m.contains("samsung") -> OemAutoStartGuide(
                manufacturerLabel = "Samsung One UI",
                stepsSummary = "Set Battery to Unrestricted and remove Cadence from Sleeping or Deep sleeping apps under Device Care.",
                candidateComponents = listOf(
                    "com.samsung.android.lool" to "com.samsung.android.sm.battery.ui.BatteryActivity",
                    "com.samsung.android.sm" to "com.samsung.android.sm.ui.battery.BatteryActivity"
                )
            )
            m.contains("oneplus") -> OemAutoStartGuide(
                manufacturerLabel = "OnePlus / OxygenOS",
                stepsSummary = "Turn on Allow background activity and Allow auto-launch for Cadence inside App battery management.",
                candidateComponents = listOf(
                    "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
                    "com.oplus.battery" to "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"
                )
            )
            m.contains("oppo") || m.contains("realme") -> OemAutoStartGuide(
                manufacturerLabel = "OPPO / Realme / ColorOS",
                stepsSummary = "Enable Auto-launch and Allow background activity so scheduled blocks trigger right on time.",
                candidateComponents = listOf(
                    "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
                    "com.oplus.safecenter" to "com.oplus.safecenter.permission.startup.StartupAppListActivity",
                    "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity"
                )
            )
            m.contains("vivo") || m.contains("iqoo") -> OemAutoStartGuide(
                manufacturerLabel = "Vivo / iQOO / Funtouch",
                stepsSummary = "Enable Autostart and High background power usage in iManager so blocking does not pause overnight.",
                candidateComponents = listOf(
                    "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
                    "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
                )
            )
            m.contains("huawei") || m.contains("honor") -> OemAutoStartGuide(
                manufacturerLabel = "Huawei / Honor",
                stepsSummary = "Switch App launch to Manage manually and keep Auto-launch and Run in background enabled.",
                candidateComponents = listOf(
                    "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
                    "com.huawei.systemmanager" to "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
                )
            )
            else -> OemAutoStartGuide(
                manufacturerLabel = manufacturerRaw.ifBlank { "Android Device" },
                stepsSummary = "Set Battery usage to Unrestricted in App Info and allow background activity for dependable blocking and reminders.",
                candidateComponents = emptyList()
            )
        }
    }

    fun openOemAutoStartSettings(context: Context): Boolean {
        val guide = guideForManufacturer()
        for ((pkg, cls) in guide.candidateComponents) {
            val intent = Intent().apply {
                component = ComponentName(pkg, cls)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val resolved = runCatching { intent.resolveActivity(context.packageManager) != null }.getOrDefault(false)
            if (resolved) {
                val ok = runCatching { context.startActivity(intent) }.isSuccess
                if (ok) return true
            }
        }
        openAppDetailsSettings(context)
        return false
    }
}
