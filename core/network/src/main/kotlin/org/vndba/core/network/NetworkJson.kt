package org.vndba.core.network

import kotlinx.serialization.json.Json

/** The one `Json` configuration of every DTO of the app (`API-FLD-2`). */
val NetworkJson: Json =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
        encodeDefaults = false
    }
