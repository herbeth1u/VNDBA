package com.booboot.vndbandroid.extensions


fun Throwable.errorMessage(): String = cause?.errorMessage() ?: localizedMessage ?: toString()

// Crashlytics (Fabric) a été retiré : on se contente de logger la stack trace.
fun Throwable.log() = printStackTrace()