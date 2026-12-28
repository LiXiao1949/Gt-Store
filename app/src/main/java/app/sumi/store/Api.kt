package app.sumi.store

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Repo(
    val forge: String,
    val owner: String,
    val name: String,
    val description: String = "",
    val stars: Int = 0,
    val language: String = "",
    val avatar: String = "",
    val url: String = ""
) {
    val key: String get() = "$forge:$owner/$name"
    val fullName: String get() = "$owner/$name"
}

data class Asset(val name: String, val url: String, val size: Long)
data class Release(
    val tag: String,
    val title: String,
    val body: String,
    val date: String,
    val assets: List<Asset>
)

/** GitHub + Codeberg (Gitea) REST access. */
object Api {
    private const val UA = "GtStore/2.1.0"

    private fun open(url: String, token: String? = null): HttpURLConnection {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 20000
        c.readTimeout = 30000
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept", "application/json")
        if (!token.isNullOrBlank()) c.setRequestProperty("Authorization", "Bearer $token")
        return c
    }

    private fun getText(url: String, token: String? = null): String {
        val c = open(url, token)
        return try {
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) throw RuntimeException("HTTP $code")
            text
        } finally {
            c.disconnect()
        }
    }

    suspend fun search(forge: String, query: String, page: Int = 1): List<Repo> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(query, "UTF-8")
        if (forge == "github") {
            val json = JSONObject(getText(
                "https://api.github.com/search/repositories?q=$q&sort=stars&order=desc&per_page=20&page=$page",
                AppState.token
            ))
            mapGithub(json.optJSONArray("items") ?: JSONArray())
        } else {
            val json = JSONObject(getText("https://codeberg.org/api/v1/repos/search?q=$q&limit=20&page=$page"))
            mapGitea(json.optJSONArray("data") ?: JSONArray())
        }
    }

    private fun mapGithub(arr: JSONArray): List<Repo> {
        val out = ArrayList<Repo>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val owner = o.optJSONObject("owner")
            out.add(
                Repo(
                    "github",
                    owner?.optString("login") ?: "",
                    o.optString("name"),
                    o.optString("description"),
                    o.optInt("stargazers_count"),
                    o.optString("language"),
                    owner?.optString("avatar_url") ?: "",
                    o.optString("html_url")
                )
            )
        }
        return out
    }

    private fun mapGitea(arr: JSONArray): List<Repo> {
        val out = ArrayList<Repo>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val owner = o.optJSONObject("owner")
            out.add(
                Repo(
                    "codeberg",
                    owner?.optString("login") ?: o.optString("owner"),
                    o.optString("name"),
                    o.optString("description"),
                    o.optInt("stars_count"),
                    o.optString("language"),
                    owner?.optString("avatar_url") ?: "",
                    o.optString("html_url")
                )
            )
        }
        return out
    }

    suspend fun releases(repo: Repo): List<Release> = withContext(Dispatchers.IO) {
        if (repo.forge == "github") {
            val arr = JSONArray(getText(
                "https://api.github.com/repos/${repo.owner}/${repo.name}/releases?per_page=20",
                AppState.token
            ))
            parseReleases(arr)
        } else {
            val arr = JSONArray(getText(
                "https://codeberg.org/api/v1/repos/${repo.owner}/${repo.name}/releases?limit=20"
            ))
            parseReleases(arr)
        }
    }

    private fun parseReleases(arr: JSONArray): List<Release> {
        val out = ArrayList<Release>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val assets = ArrayList<Asset>()
            val aa = o.optJSONArray("assets") ?: JSONArray()
            for (j in 0 until aa.length()) {
                val a = aa.getJSONObject(j)
                assets.add(
                    Asset(
                        a.optString("name"),
                        a.optString("browser_download_url"),
                        a.optLong("size")
                    )
                )
            }
            out.add(
                Release(
                    o.optString("tag_name"),
                    o.optString("name"),
                    o.optString("body"),
                    o.optString("published_at"),
                    assets
                )
            )
        }
        return out
    }

    suspend fun readme(repo: Repo): String = withContext(Dispatchers.IO) {
        try {
            if (repo.forge == "github") {
                val o = JSONObject(getText(
                    "https://api.github.com/repos/${repo.owner}/${repo.name}/readme",
                    AppState.token
                ))
                val content = o.optString("content").replace("\n", "").replace("\r", "")
                if (content.isEmpty()) "" else String(
                    android.util.Base64.decode(content, android.util.Base64.DEFAULT)
                )
            } else {
                getText("https://codeberg.org/${repo.owner}/${repo.name}/raw/branch/main/README.md")
            }
        } catch (_: Throwable) {
            ""
        }
    }

    /** Rebuilds a minimal Repo from a stored favorite key. */
    fun repoFromKey(key: String): Repo? {
        val i = key.indexOf(':')
        if (i <= 0) return null
        val forge = key.substring(0, i)
        val rest = key.substring(i + 1)
        val slash = rest.indexOf('/')
        if (slash <= 0) return null
        return Repo(forge, rest.substring(0, slash), rest.substring(slash + 1))
    }
}
