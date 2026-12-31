package com.example.languagebridge.data

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import android.widget.Toast
import com.example.languagebridge.BuildConfig
import com.example.languagebridge.R
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

object UpdateInstaller {

    // Return a localized error id or null once PackageInstaller accepts the session.
    suspend fun downloadAndInstall(
        context: Context,
        url: String,
        version: String,
        onProgress: (Float) -> Unit,
    ): Int? = withContext(Dispatchers.IO) {
        var file: File? = null
        var failure = R.string.download_failed
        try {
            val apk = File.createTempFile("HayRus-", ".apk", context.cacheDir)
            file = apk
            download(url, apk, onProgress)
            currentCoroutineContext().ensureActive()
            failure = R.string.install_failed

            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageArchiveInfo(apk.absolutePath, 0)
            if (info == null || info.packageName != context.packageName ||
                info.longVersionCode <= BuildConfig.VERSION_CODE.toLong() ||
                info.versionName != version
            ) {
                return@withContext R.string.install_failed
            }

            install(context, apk)
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("UpdateInstaller", "Update failed", e)
            failure
        } finally {
            file?.delete()
        }
    }

    private suspend fun download(url: String, file: File, onProgress: (Float) -> Unit) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.setRequestProperty("User-Agent", "HayRus-App")
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("Unexpected HTTP status ${connection.responseCode}")
            }

            val total = connection.contentLengthLong
            var downloaded = 0L
            var lastPercent = 0
            connection.inputStream.use { input ->
                file.outputStream().use { output ->
                    val buffer = ByteArray(32 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = (downloaded * 100 / total).toInt().coerceAtMost(99)
                            if (percent > lastPercent) {
                                lastPercent = percent
                                withContext(Dispatchers.Main) { onProgress(percent / 100f) }
                            }
                        }
                    }
                }
            }
            if (downloaded == 0L || (total > 0 && downloaded != total)) {
                throw IOException("Incomplete APK")
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
        } finally {
            connection.disconnect()
        }
    }

    @SuppressLint("RequestInstallPackagesPolicy")
    private suspend fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(
            PackageInstaller.SessionParams.MODE_FULL_INSTALL
        )

        params.setAppPackageName(context.packageName)
        params.setRequireUserAction(
            PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
        )

        val sessionId = installer.createSession(params)

        var committed = false
        try {
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("update.apk", 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }

                val pending = PendingIntent.getBroadcast(
                    context,
                    sessionId,
                    Intent(context, InstallResultReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )

                currentCoroutineContext().ensureActive()
                session.commit(pending.intentSender)
                committed = true
            }
        } finally {
            if (!committed) installer.abandonSession(sessionId)
        }
    }
}

class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (
            intent.getIntExtra(
                PackageInstaller.EXTRA_STATUS,
                PackageInstaller.STATUS_FAILURE
            )
        ) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm: Intent? =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(
                            Intent.EXTRA_INTENT,
                            Intent::class.java
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(Intent.EXTRA_INTENT)
                    }

                try {
                    requireNotNull(confirm).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirm)
                } catch (e: RuntimeException) {
                    Toast.makeText(context, R.string.install_failed, Toast.LENGTH_LONG).show()
                }
            }

            PackageInstaller.STATUS_SUCCESS -> Unit

            else -> {
                Toast.makeText(
                    context,
                    R.string.install_failed,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
