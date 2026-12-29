package app.sumi.store

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.provider.MediaStore
import android.provider.DocumentsContract
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

data class DownloadTask(
    val id: Long,
    val title: String,
    val fileName: String,
    val url: String,
    val state: Int = 0,        // 0 queued, 1 running, 2 done, 3 failed
    val done: Long = 0,
    val total: Long = 0,
    val saved: String = "",
    val error: String = ""
)

/** Download queue + APK installer. Files land in the public Download folder or a SAF tree. */
object Downloads {
    const val QUEUED = 0
    const val RUNNING = 1
    const val DONE = 2
    const val FAILED = 3

    val tasks = mutableStateListOf<DownloadTask>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = HashMap<Long, Job>()
    private var nextId = 1L

    fun enqueue(ctx: Context, title: String, fileName: String, url: String) {
        val safeName = fileName.ifBlank { "app.apk" }
        val task = DownloadTask(nextId++, title, safeName, url)
        tasks.add(0, task)
        val app = ctx.applicationContext
        jobs[task.id] = scope.launch { run(app, task.id) }
    }

    fun retry(ctx: Context, task: DownloadTask) {
        val i = tasks.indexOfFirst { it.id == task.id }
        if (i >= 0) tasks[i] = task.copy(state = QUEUED, done = 0, error = "")
        val app = ctx.applicationContext
        jobs[task.id] = scope.launch { run(app, task.id) }
    }

    fun cancel(task: DownloadTask) {
        jobs[task.id]?.cancel()
        update(task.id) { it.copy(state = FAILED, error = "已取消") }
    }

    fun clearFinished() {
        tasks.removeAll { it.state == DONE || it.state == FAILED }
    }

    private fun update(id: Long, block: (DownloadTask) -> DownloadTask) {
        val i = tasks.indexOfFirst { it.id == id }
        if (i >= 0) tasks[i] = block(tasks[i])
    }

    private fun isWifi(ctx: Context): Boolean {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    private suspend fun run(ctx: Context, id: Long) {
        val task = tasks.firstOrNull { it.id == id } ?: return
        if (AppState.wifiOnly && !isWifi(ctx)) {
            update(id) { it.copy(state = FAILED, error = "仅 Wi-Fi 下载已开启") }
            return
        }
        update(id) { it.copy(state = RUNNING) }
        val dir = File(ctx.cacheDir, "apks").apply { mkdirs() }
        val part = File(dir, task.fileName + ".part")
        val out = File(dir, task.fileName)
        try {
            val conn = URL(task.url).openConnection() as HttpURLConnection
            conn.connectTimeout = 20000
            conn.readTimeout = 30000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "GtStore/2.1.0")
            val total = conn.contentLengthLong
            update(id) { it.copy(total = if (total > 0) total else it.total) }
            conn.inputStream.use { input ->
                part.outputStream().use { output ->
                    val buf = ByteArray(64 * 1024)
                    var done = 0L
                    var last = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        val now = System.currentTimeMillis()
                        if (now - last > 120) {
                            last = now
                            update(id) { it.copy(done = done) }
                        }
                    }
                    update(id) { it.copy(done = done) }
                }
            }
            conn.disconnect()
            if (part.renameTo(out) || part.copyTo(out, overwrite = true).exists()) {
                if (part.exists()) part.delete()
            }
            val saved = savePublic(ctx, out, task.fileName)
            update(id) { it.copy(state = DONE, saved = saved, done = out.length(), total = out.length()) }
            if (AppState.autoInstall && task.fileName.endsWith(".apk", true)) install(ctx, out)
        } catch (e: Throwable) {
            update(id) { it.copy(state = FAILED, error = e.message ?: "下载失败") }
        }
    }

    /** Copies the APK into the system Download folder (MediaStore) or the user-picked SAF folder. */
    private fun savePublic(ctx: Context, file: File, name: String): String {
        try {
            val tree = AppState.downloadTree
            if (tree.isNotBlank()) {
                val doc = DocumentsContract.createDocument(
                    ctx.contentResolver, Uri.parse(tree), mimeOf(name), name
                ) ?: return "缓存/${file.absolutePath}"
                ctx.contentResolver.openOutputStream(doc)?.use { out ->
                    file.inputStream().use { it.copyTo(out) }
                }
                return "自选文件夹/$name"
            }
            val resolver = ctx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.MIME_TYPE, mimeOf(name))
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/GtStore")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            if (uri == null) return "缓存/${file.absolutePath}"
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) },
                null, null
            )
            return "Download/GtStore/$name"
        } catch (e: Throwable) {
            return "缓存/${file.absolutePath}"
        }
    }

    fun mimeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "apk" -> "application/vnd.android.package-archive"
        "zip" -> "application/zip"
        "7z" -> "application/x-7z-compressed"
        "rar" -> "application/vnd.rar"
        "gz", "tgz" -> "application/gzip"
        "txt", "md" -> "text/plain"
        "json" -> "application/json"
        "pdf" -> "application/pdf"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "mp3" -> "audio/mpeg"
        "mp4" -> "video/mp4"
        else -> "application/octet-stream"
    }

    fun install(ctx: Context, file: File) {
        try {
            if (!ctx.packageManager.canRequestPackageInstalls()) {
                ctx.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${ctx.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return
            }
            val installer = ctx.packageManager.packageInstaller
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            params.setSize(file.length())
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite("base.apk", 0, file.length()).use { out ->
                    file.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                val intent = Intent(ctx, InstallReceiver::class.java)
                    .setAction(InstallReceiver.ACTION_INSTALL)
                val pi = PendingIntent.getBroadcast(
                    ctx, sessionId, intent,
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                session.commit(pi.intentSender)
            }
        } catch (e: Throwable) {
            Toast.makeText(ctx, "安装失败：${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}

class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999)
        val msg = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                if (confirm != null) {
                    confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(confirm)
                }
                return
            }
            PackageInstaller.STATUS_SUCCESS -> "安装成功"
            else -> "安装失败：" + (intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: status.toString())
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    companion object {
        const val ACTION_INSTALL = "app.sumi.store.INSTALL_RESULT"
    }
}
