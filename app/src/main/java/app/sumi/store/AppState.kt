package app.sumi.store

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

data class Installed(
    val title: String, val pkg: String, val version: String,
    val repoKey: String, val forge: String, val owner: String, val name: String,
    val apkPath: String
)

/** Settings + library data, kept in SharedPreferences but exposed as Compose state. */
object AppState {
    private lateinit var sp: SharedPreferences

    var darkMode by mutableStateOf(0)          // 0 follow system, 1 dark, 2 light
    var accentId by mutableStateOf("blue")
    var token by mutableStateOf("")
    var wifiOnly by mutableStateOf(false)
    var autoInstall by mutableStateOf(true)
    var downloadNonApk by mutableStateOf(true)
    var downloadTree by mutableStateOf("")
    val favorites = mutableStateListOf<String>()
    val history = mutableStateListOf<String>()
    val installed = mutableStateMapOf<String, Installed>()

    data class Accent(val id: String, val name: String, val color: Color)

    val accents = listOf(
        Accent("blue", "云蓝", Color(0xFF0091FF)),
        Accent("purple", "星紫", Color(0xFF8E5CFF)),
        Accent("pink", "樱粉", Color(0xFFFF5E7E)),
        Accent("orange", "暖橙", Color(0xFFFF9500)),
        Accent("green", "青绿", Color(0xFF30D158)),
        Accent("teal", "湖青", Color(0xFF5AC8FA)),
    )

    fun accent(): Color = accents.firstOrNull { it.id == accentId }?.color ?: accents[0].color

    fun init(c: Context) {
        sp = c.applicationContext.getSharedPreferences("gtstore", Context.MODE_PRIVATE)
        darkMode = sp.getInt("dark", 0)
        accentId = sp.getString("accent", "blue") ?: "blue"
        token = sp.getString("token", "") ?: ""
        wifiOnly = sp.getBoolean("wifi_only", false)
        autoInstall = sp.getBoolean("auto_install", true)
        downloadNonApk = sp.getBoolean("download_non_apk", true)
        downloadTree = sp.getString("download_tree", "") ?: ""
        favorites.clear(); favorites.addAll(readArray("fav"))
        history.clear(); history.addAll(readArray("history"))
        installed.clear()
        try {
            val arr = JSONArray(sp.getString("installed", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                installed[o.optString("pkg")] = Installed(
                    o.optString("title"), o.optString("pkg"), o.optString("version"),
                    o.optString("repoKey"), o.optString("forge"), o.optString("owner"),
                    o.optString("name"), o.optString("apkPath")
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun readArray(k: String): List<String> {
        val out = ArrayList<String>()
        try {
            val a = JSONArray(sp.getString(k, "[]"))
            for (i in 0 until a.length()) out.add(a.getString(i))
        } catch (_: Throwable) {
        }
        return out
    }

    private fun writeArray(k: String, list: List<String>) {
        val a = JSONArray(); list.forEach { a.put(it) }
        sp.edit().putString(k, a.toString()).apply()
    }

    fun setDark(v: Int) { darkMode = v; sp.edit().putInt("dark", v).apply() }
    fun setAccent(v: String) { accentId = v; sp.edit().putString("accent", v).apply() }
    fun saveToken(v: String) { token = v; sp.edit().putString("token", v).apply() }
    fun saveWifiOnly(v: Boolean) { wifiOnly = v; sp.edit().putBoolean("wifi_only", v).apply() }
    fun saveAutoInstall(v: Boolean) { autoInstall = v; sp.edit().putBoolean("auto_install", v).apply() }
    fun saveDownloadNonApk(v: Boolean) { downloadNonApk = v; sp.edit().putBoolean("download_non_apk", v).apply() }
    fun saveDownloadTree(v: String) { downloadTree = v; sp.edit().putString("download_tree", v).apply() }

    fun isFavorite(key: String) = favorites.contains(key)

    fun toggleFavorite(key: String) {
        if (favorites.remove(key)) {
            // removed
        } else if (!favorites.contains(key)) {
            favorites.add(key)
        }
        writeArray("fav", favorites)
    }

    fun addHistory(key: String) {
        history.remove(key)
        history.add(0, key)
        while (history.size > 30) history.removeAt(history.size - 1)
        writeArray("history", history)
    }

    fun saveInstalled(i: Installed) {
        installed[i.pkg] = i
        val a = JSONArray()
        installed.values.forEach { v ->
            a.put(JSONObject().apply {
                put("title", v.title); put("pkg", v.pkg); put("version", v.version)
                put("repoKey", v.repoKey); put("forge", v.forge); put("owner", v.owner)
                put("name", v.name); put("apkPath", v.apkPath)
            })
        }
        sp.edit().putString("installed", a.toString()).apply()
    }

    fun clearHistory() {
        history.clear(); writeArray("history", history)
    }
}
