package org.vndba.core.media

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import org.vndba.core.network.createOkHttpClient

/**
 * Registers the image loader of the app. The loader, its `OkHttpClient` and its disk cache are created at the first
 * image, never here (`PROD-7`). Call it once, in `Application.onCreate`.
 */
fun installImageLoader() {
    SingletonImageLoader.setSafe { context -> createImageLoader(context) }
}

/** One loader with its own `OkHttpClient` (`ARCH-DATA-14`, ADR 0016) and the default caches of Coil. */
internal fun createImageLoader(context: PlatformContext): ImageLoader =
    ImageLoader
        .Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { createOkHttpClient() })) }
        .build()
