package com.signready.app.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

data class OfflineStatus(
    val isAirplaneModeOn: Boolean,
    val hasInternetPermission: Boolean
) {
    val badgeTitle: String
        get() = if (isAirplaneModeOn) {
            "Airplane Mode • 100% Offline"
        } else {
            "Works without internet"
        }

    val badgeSubtitle: String
        get() = if (!hasInternetPermission) {
            "No INTERNET permission • On-device only"
        } else {
            "On-device only"
        }
}

object OfflineStatusChecker {
    fun check(context: Context): OfflineStatus {
        val airplaneMode = runCatching {
            Settings.Global.getInt(
                context.contentResolver,
                Settings.Global.AIRPLANE_MODE_ON,
                0
            ) != 0
        }.getOrDefault(false)

        val hasInternet = runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            }
            pkgInfo.requestedPermissions?.contains(Manifest.permission.INTERNET) == true
        }.getOrDefault(false)

        return OfflineStatus(
            isAirplaneModeOn = airplaneMode,
            hasInternetPermission = hasInternet
        )
    }
}
