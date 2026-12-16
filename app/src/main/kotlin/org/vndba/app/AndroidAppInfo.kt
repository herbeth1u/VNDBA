package org.vndba.app

import android.content.Context
import android.content.pm.ApplicationInfo
import org.vndba.core.info.AppInfo

/** The [AppInfo] of the running application. The debuggable flag needs no `BuildConfig`. */
class AndroidAppInfo(
    context: Context,
) : AppInfo {
    override val isDebug: Boolean = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
}
