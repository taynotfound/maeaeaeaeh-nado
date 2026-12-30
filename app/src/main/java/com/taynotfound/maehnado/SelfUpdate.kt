package com.taynotfound.maehnado

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlin.concurrent.thread

/** Was in der neuesten Veroeffentlichung steht. */
class Release(val version: String, val url: String, val size: Long, val sha256: String?) {
    companion object {
        private const val HOME = "https://github.com/taynotfound/sharknadolikegame/releases/download/"

        /** Nur APKs aus dem eigenen Repository zaehlen, alles andere gilt als kein Update. */
        fun parse(json: String): Release? = runCatching {
            val o = JSONObject(json)
            if (o.optBoolean("draft") || o.optBoolean("prerelease")) return null
            val a = o.getJSONArray("assets")
            (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.getString("name").endsWith(".apk") && it.getString("browser_download_url").startsWith(HOME) }?.let {
                Release(o.getString("tag_name").removePrefix("v"), it.getString("browser_download_url"), it.getLong("size"), it.optString("digest").takeIf { d -> d.startsWith("sha256:") }?.substring(7))
            }
        }.getOrNull()

        fun newer(a: String, b: String): Boolean {
            val x = a.split('.').map { it.toIntOrNull() ?: return false }; val y = b.split('.').map { it.toIntOrNull() ?: 0 }
            for (i in 0 until maxOf(x.size, y.size)) { val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }; if (d != 0) return d > 0 }
            return false
        }
    }
}

/**
 * Aktualisiert das Spiel aus den GitHub-Veroeffentlichungen. Gesendet wird nur die Anfrage selbst.
 * Im WLAN laedt es von allein, sonst auf Knopfdruck. Android nimmt das Paket nur an,
 * wenn es mit demselben Schluessel signiert ist wie das installierte Spiel.
 */
class SelfUpdate(private val act: Activity) : Updater {
    private val prefs = act.getSharedPreferences("update", Context.MODE_PRIVATE)
    private val file = File(act.cacheDir, "update.apk")
    private val mine = act.packageManager.getPackageInfo(act.packageName, 0)
    private var found: Release? = null
    @Volatile override var line = ""; private set
    @Volatile override var ready = false; private set
    @Volatile private var loaded = false
    @Volatile private var busy = false
    @Volatile private var dead = false

    fun check() {
        val now = System.currentTimeMillis()
        if (busy || found != null || now - prefs.getLong("zuletzt", 0) in 0 until 6 * 3_600_000L) return
        work {
            val r = Release.parse(open(API).use { it.readBytes().decodeToString() })
            prefs.edit().putLong("zuletzt", now).apply()
            if (r == null || !Release.newer(r.version, mine.versionName ?: "0")) { file.delete(); return@work }
            found = r
            // Naechster Start soll wieder nachsehen, solange das Update offen ist
            prefs.edit().remove("zuletzt").apply()
            if (act.getSystemService(ConnectivityManager::class.java).isActiveNetworkMetered) offer("Update ${r.version} laden (${r.size / 1_000_000 + 1} MB)") else load(r)
        }
    }

    override fun act() {
        val r = found ?: return
        if (busy) return
        if (!loaded) { ready = false; work { load(r) }; return }
        if (!act.packageManager.canRequestPackageInstalls()) {
            act.runOnUiThread { runCatching { act.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + act.packageName))) } }
            offer("Erlaubt? Dann Update ${r.version} installieren"); return
        }
        ready = false; line = "Wird installiert …"
        work { install() }
    }

    /** Rueckmeldung des Systems. */
    internal fun result(i: Intent) {
        when (i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                offer("Update installieren")
                @Suppress("DEPRECATION") val ask = if (Build.VERSION.SDK_INT >= 33) i.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) else i.getParcelableExtra(Intent.EXTRA_INTENT)
                if (ask != null) runCatching { act.startActivity(ask) }
            }
            PackageInstaller.STATUS_SUCCESS -> { line = ""; ready = false }
            PackageInstaller.STATUS_FAILURE_ABORTED -> offer("Update installieren")
            else -> { line = "Update ging nicht. Die Ziege war's."; ready = false }
        }
    }

    fun release() { dead = true; if (current === this) current = null }
    init { current = this }

    private fun offer(s: String) { line = s; ready = true }

    /** Kein Netz, kein Repository, kein Platz: Das Spiel laeuft einfach weiter. */
    private fun work(job: () -> Unit) {
        busy = true
        thread(name = "update", isDaemon = true) {
            try { job() } catch (_: Exception) { val r = found; if (r != null) offer("Update ${r.version} nochmal versuchen") else line = "" } finally { busy = false }
        }
    }

    private fun open(url: String): java.io.InputStream {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 15000; c.setRequestProperty("User-Agent", "Android"); c.setRequestProperty("Accept", if (url == API) "application/vnd.github+json" else "application/octet-stream")
        check(c.url.protocol == "https" && c.responseCode == 200) { "HTTP" }
        return c.inputStream
    }

    private fun load(r: Release) {
        if (!(file.length() == r.size && genuine(r))) {
            open(r.url).use { inp -> file.outputStream().use { out ->
                val buf = ByteArray(65536); var got = 0L
                while (true) { val n = inp.read(buf); if (n < 0) break; check(!dead); out.write(buf, 0, n); got += n; check(got <= r.size); line = "Lädt Update ${r.version}: ${got * 100 / r.size} %" }
            } }
            if (!genuine(r)) { file.delete(); error("Paket passt nicht") }
        }
        loaded = true
        offer("Update ${r.version} installieren")
    }

    /** Pruefsumme, Paketname und hoehere Versionsnummer. Die Signatur prueft Android. */
    private fun genuine(r: Release): Boolean {
        if (file.length() != r.size) return false
        if (r.sha256 != null) {
            val d = MessageDigest.getInstance("SHA-256"); file.inputStream().use { s -> val b = ByteArray(65536); while (true) { val n = s.read(b); if (n < 0) break; d.update(b, 0, n) } }
            if (!d.digest().joinToString("") { "%02x".format(it) }.equals(r.sha256, true)) return false
        }
        val p = act.packageManager.getPackageArchiveInfo(file.path, 0) ?: return false
        return p.packageName == act.packageName && code(p) > code(mine)
    }
    @Suppress("DEPRECATION") private fun code(p: android.content.pm.PackageInfo) = if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()

    private fun install() {
        val pi = act.packageManager.packageInstaller
        val q = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        q.setAppPackageName(act.packageName); q.setSize(file.length())
        if (Build.VERSION.SDK_INT >= 31) q.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        pi.openSession(pi.createSession(q)).use { s ->
            s.openWrite("spiel", 0, file.length()).use { o -> file.inputStream().use { it.copyTo(o) }; s.fsync(o) }
            // Das System traegt Status und Rueckfrage ein, darum veraenderbar; Ziel ist fest der eigene Empfaenger
            val back = PendingIntent.getBroadcast(act, 1, Intent(act, UpdateReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            s.commit(back.intentSender)
        }
    }

    internal companion object {
        @SuppressLint("StaticFieldLeak") var current: SelfUpdate? = null // release() raeumt auf
        private const val API = "https://api.github.com/repos/taynotfound/sharknadolikegame/releases/latest"
    }
}

/** Nicht exportiert: Nur das System darf ueber den PendingIntent antworten. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { SelfUpdate.current?.result(intent) }
}
