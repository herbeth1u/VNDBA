package org.vndba.app

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import org.vndba.core.info.AppInfo
import java.io.File

/** The [AppInfo] of the running application. The debuggable flag needs no `BuildConfig`. */
class AndroidAppInfo(
    context: Context,
) : AppInfo {
    private val packageInfo: PackageInfo = readPackageInfo(context)

    override val isDebug: Boolean = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    override val versionName: String = packageInfo.versionName.orUnknown()

    override val dataStoreDirectory: File = File(context.filesDir, "datastore")

    override val versionCode: Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }

    override val packageName: String = context.packageName

    override val osVersion: String = Build.VERSION.RELEASE.orUnknown()

    override val deviceModel: String = Build.MODEL.orUnknown()

    override val noBackupDirectory: File = context.noBackupFilesDir

    private companion object {
        const val UNKNOWN = "unknown"

        fun String?.orUnknown(): String = this?.takeIf { it.isNotBlank() } ?: UNKNOWN

        fun readPackageInfo(context: Context): PackageInfo {
            val packageManager = context.packageManager
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(context.packageName, 0)
            }
        }
    }
}
