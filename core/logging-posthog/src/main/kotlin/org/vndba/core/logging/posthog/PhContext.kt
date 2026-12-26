package org.vndba.core.logging.posthog

import com.posthog.internal.PostHogContext
import org.vndba.core.info.AppInfo
import java.util.Locale

/** The only facts about the device that an event holds. The privacy policy page lists each of them. */
internal class PhContext(
    private val appInfo: AppInfo,
) : PostHogContext {
    override fun getStaticContext(): Map<String, Any> =
        mapOf(
            "\$app_version" to appInfo.versionName,
            "\$os_version" to appInfo.osVersion,
            "\$device_model" to appInfo.deviceModel,
        )

    /** Read at each event: the user can change the language while the app runs. */
    override fun getDynamicContext(): Map<String, Any> = mapOf("\$locale" to Locale.getDefault().toLanguageTag())

    /** Required by the interface. Empty on purpose: the name and the version of the PostHog library are not sent. */
    override fun getSdkInfo(): Map<String, Any> = emptyMap()
}
