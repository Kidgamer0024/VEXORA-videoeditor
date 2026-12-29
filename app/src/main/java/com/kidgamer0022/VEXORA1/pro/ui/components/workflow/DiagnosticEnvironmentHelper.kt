package com.kidgamer0022.VEXORA1.pro.ui.components.workflow

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.kidgamer0022.VEXORA1.pro.BuildConfig
import com.kidgamer0022.VEXORA1.pro.data.StudioSettingsManager
import com.kidgamer0022.VEXORA1.pro.engine.DiagnosticEnvironment

internal fun readDeviceRamMb(context: Context): Int =
    runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val total = (info.totalMem / (1024L * 1024L)).toInt()
        if (total > 256) total else 2048
    }.getOrDefault(2048)

internal fun buildDiagnosticEnvironment(
    context: Context,
    availableRamMb: Int = readDeviceRamMb(context)
): DiagnosticEnvironment {
    val settings = StudioSettingsManager.settings.value
    val model = listOfNotNull(
        Build.MANUFACTURER?.takeIf { it.isNotBlank() },
        Build.MODEL?.takeIf { it.isNotBlank() }
    ).joinToString(" ").ifBlank { "Android Device" }
    return DiagnosticEnvironment(
        appVersionName = BuildConfig.VERSION_NAME,
        appVersionCode = BuildConfig.VERSION_CODE,
        androidSdkInt = Build.VERSION.SDK_INT,
        deviceLabel = model,
        availableRamMb = availableRamMb,
        cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
        previewScale = settings.defaultPreviewScale.name,
        useProxies = settings.defaultUseProxies,
        hardwareAccel = settings.defaultHardwareAcceleration,
        magneticSnap = settings.defaultMagneticSnap
    )
}
