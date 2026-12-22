package org.vndba.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import org.vndba.core.info.AppInfo
import java.io.File

/** The [AppInfo] of the running application. The debuggable flag needs no `BuildConfig`. */
class AndroidAppInfo(
    context: Context,
) : AppInfo {
    override val isDebug: Boolean = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    override val versionName: String = readVersionName(context)

    override val dataStoreDirectory: File = File(context.filesDir, "datastore")

    private companion object {
        const val UNKNOWN_VERSION_NAME = "unknown"

        fun readVersionName(context: Context): String {
            val packageManager = context.packageManager
            val info =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(context.packageName, 0)
                }
            return info.versionName?.takeIf { it.isNotBlank() } ?: UNKNOWN_VERSION_NAME
        }
    }
}
