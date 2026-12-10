package com.jarvis.assistant.data

import android.content.Context
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class ModelDownloader(private val context: Context, private val onDone: (Boolean) -> Unit) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .build()

    private val url = "https://alphacephei.com/vosk/models/vosk-model-small-ru-0.22.zip"
    private val destDir = File(context.filesDir, "vosk-model-small-ru-0.22")

    fun download() {
        val zipFile = File(context.cacheDir, "vosk-model.zip")
        val request = Request.Builder().url(url).build()
        client.newCall(request).enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) { onDone(false) }
            override fun onResponse(call: Call, response: Response) {
                try {
                    response.body?.byteStream()?.use { input ->
                        zipFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    unzip(zipFile, destDir)
                    zipFile.delete()
                    onDone(destDir.exists() && destDir.list()?.isNotEmpty() == true)
                } catch (e: Exception) {
                    onDone(false)
                }
            }
        })
    }

    private fun unzip(zipFile: File, destDir: File) {
        val zis = java.util.zip.ZipInputStream(zipFile.inputStream())
        var entry = zis.nextEntry
        val buffer = ByteArray(8192)
        while (entry != null) {
            val outFile = File(destDir, entry.name)
            if (entry.isDirectory) {
                outFile.mkdirs()
            } else {
                outFile.parentFile?.mkdirs()
                outFile.outputStream().use { fos ->
                    var len = zis.read(buffer)
                    while (len > 0) { fos.write(buffer, 0, len); len = zis.read(buffer) }
                }
            }
            entry = zis.nextEntry
        }
        zis.close()
    }
}
