package com.booboot.vndbandroid.extensions

import okhttp3.ResponseBody
import okio.BufferedSource
import okio.Okio
import okio.buffer
import okio.sink
import java.io.File

fun ResponseBody.saveToDisk(filename: String, directory: File): File =
    File.createTempFile(filename, null, directory).apply {
        source().write(this)
    }

fun BufferedSource.write(file: File) = file.sink().buffer().let {
    it.writeAll(this)
    it.close()
}