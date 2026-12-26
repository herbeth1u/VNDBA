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

    /** The `versionCode` of the running application, for example `50000`. */
    val versionCode: Long

    /** The application id, for example `org.vndba.app`. */
    val packageName: String

    /** The version of the operating system, for example `16`. Never blank. */
    val osVersion: String

    /** The model of the device, never the name that the user gave to it. Never blank. */
    val deviceModel: String

    /** A private directory that is never part of a backup. */
    val noBackupDirectory: File
}

/** `<packageName>@<versionName>+<versionCode>`: tells which `mapping.txt` reads a trace. */
val AppInfo.releaseIdentifier: String get() = "$packageName@$versionName+$versionCode"
