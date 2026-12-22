package org.vndba.core.info

import java.io.File

/** What a class needs to know about the running application. `:app` implements it, so no other module reads Android. */
interface AppInfo {
    /** True in a debuggable build (the debug variant), false in a release build. */
    val isDebug: Boolean

    /** The `versionName` of the running application, for example `5.0.0`. Never blank. */
    val versionName: String

    /**
     * The directory of the DataStore files, inside the private storage of the app: `<filesDir>/datastore`. It may not
     * exist yet.
     */
    val dataStoreDirectory: File
}
