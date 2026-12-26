package com.navytv.player.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * In-app update from the app's own GitHub releases. The check is a single small request made in
 * the background; nothing here touches the main thread, and a failed check is silent - a TV that
 * cannot reach GitHub must still open and play.
 */
object Updater {

    /** the repository the app updates itself from */
    const val OWNER = "menazaki60-creator"
    const val REPO = "eco-tv"

    data class Release(
        val version: String,
        val apkUrl: String,
        val sizeBytes: Long,
        val notes: String
    )

    /** true when [candidate] is newer than the version on the device */
    fun isNewer(candidate: String, current: String): Boolean {
        fun parts(v: String) = v.trim().removePrefix("v").removePrefix("V")
            .split('.').map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    suspend fun latest(): Release? = withContext(Dispatchers.IO) {
        runCatching {
            val body = Http.fetchText("https://api.github.com/repos/$OWNER/$REPO/releases/latest")
            val o = JSONObject(body)
            val tag = o.optString("tag_name").ifBlank { return@runCatching null }
            val assets = o.optJSONArray("assets") ?: return@runCatching null
            var url: String? = null
            var size = 0L
            for (i in 0 until assets.length()) {
                val a = assets.optJSONObject(i) ?: continue
                val name = a.optString("name")
                if (name.endsWith(".apk", true)) {
                    url = a.optString("browser_download_url")
                    size = a.optLong("size")
                    break
                }
            }
            val apk = url ?: return@runCatching null
            Release(tag.removePrefix("v"), apk, size, o.optString("body"))
        }.getOrNull()
    }

    /** downloads the release apk to the app's own cache and returns the file */
    suspend fun download(release: Release, onProgress: (Int) -> Unit): File? = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(File(System.getProperty("java.io.tmpdir") ?: "/tmp"), "eco-tv-${release.version}.apk")
            Http.download(release.apkUrl, target)
            onProgress(100)
            target
        }.getOrNull()
    }

    /**
     * Hands the downloaded apk to the system installer through a session, so Android shows its one
     * confirmation and installs the update itself. Falls back to the plain view intent when the
     * session cannot be opened.
     */
    fun install(context: Context, apk: File) {
        val ok = runCatching {
            val installer = context.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            val sessionId = installer.createSession(params)
            val callback = PendingIntent.getBroadcast(
                context,
                sessionId,
                Intent("com.navytv.player.INSTALL_RESULT").setPackage(context.packageName),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out, 64 * 1024) }
                    session.fsync(out)
                }
                // the session's own commit: Android then shows its single install confirmation
                session.commit(callback.intentSender)
            }
            true
        }.getOrDefault(false)
        if (ok) return
        runCatching {
            val uri: Uri = FileProvider.getUriForFile(context, context.packageName + ".updates", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
