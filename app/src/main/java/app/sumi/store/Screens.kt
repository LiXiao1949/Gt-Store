package app.sumi.store

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import com.kyant.capsule.ContinuousRoundedRectangle
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.ui.GlasmioButton
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import io.github.neoruaa.glasmio.ui.GlasmioTextField
import kotlinx.coroutines.launch

// ---------------------------------------------------------------- helpers --

@Composable
private fun ScreenTitle(title: String, sub: String? = null) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            title, style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground
        )
        if (sub != null) {
            Text(
                sub, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp, top = 6.dp), contentAlignment = Alignment.CenterStart) {
        GlassSurface(shape = Capsule()) {
            Text(
                text,
                Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
private fun GlassRow(content: @Composable () -> Unit) {
    GlassSurface(modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(16.dp)) { content() }
    }
}

@Composable
private fun SmallButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlasmioButton(onClick = onClick, modifier = modifier) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576L -> String.format("%.1f MB", bytes / 1048576.0)
    bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}

/** Rounded progress bar drawn by hand so it matches the capsule look. */
@Composable
private fun CapsuleProgress(fraction: Float, modifier: Modifier = Modifier) {
    Box(
        modifier
            .height(5.dp)
            .fillMaxWidth()
            .clip(Capsule())
            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(5.dp)
                .clip(Capsule())
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

// ------------------------------------------------------------------ cards --

object ImageCache {
    private val cache = LruCache<String, ImageBitmap>(64)
    suspend fun load(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
        cache.get(url)?.let { return@withContext it }
        try {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 15000
            c.readTimeout = 15000
            c.setRequestProperty("User-Agent", "GtStore/2.1.0")
            val bmp = c.inputStream.use { BitmapFactory.decodeStream(it) }
            if (bmp != null) {
                val ib = bmp.asImageBitmap()
                cache.put(url, ib)
                ib
            } else null
        } catch (_: Throwable) {
            null
        }
    }
}

@Composable
fun RemoteAvatar(url: String, name: String, size: Dp = 46.dp) {
    var bmp by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNotBlank()) bmp = ImageCache.load(url)
    }
    Box(
        Modifier.size(size).clip(Capsule()).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
    ) {
        val img = bmp
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                name.take(1).uppercase(),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun RepoCard(repo: Repo, onClick: () -> Unit) {
    GlassSurface(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RemoteAvatar(url = repo.avatar, name = repo.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    repo.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(
                    repo.description.ifBlank { "开源应用" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    buildString {
                        append("★ ${repo.stars}")
                        if (repo.language.isNotBlank()) append(" · ${repo.language}")
                        append(" · ${if (repo.forge == "github") "GitHub" else "Codeberg"}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ------------------------------------------------------------------- home --

private val categories = listOf("工具" to "android tool", "影音" to "android media", "社交" to "android chat",
    "效率" to "android productivity", "游戏" to "android game", "文件" to "android file manager")

@Composable
fun HomeScreen(onOpen: (Repo) -> Unit, onSearch: (String?) -> Unit) {
    val ctx = LocalContext.current
    var repos by remember { mutableStateOf<List<Repo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            repos = Api.search("github", "android apk", 1)
        } catch (t: Throwable) {
            error = t.message ?: "加载失败"
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("Gt Store", "发现并安装开源应用") }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = Capsule(),
                    onClick = { onSearch(null) }
                ) {
                    Row(
                        Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SfIcon("magnifyingglass", "搜索", size = 18.dp,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "搜索 GitHub / Codeberg 上的应用",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        item { SectionTitle("分类") }
        item {
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { (label, q) ->
                    GlassSurface(shape = Capsule(), onClick = { onSearch(q) }) {
                        Text(
                            label,
                            Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        item { SectionTitle("热门开源应用") }
        if (loading) {
            item {
                Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                    Text("加载中…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else if (error.isNotBlank()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface { Text("加载失败：$error", Modifier.padding(16.dp)) }
                }
            }
        } else {
            items(repos) { repo ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    RepoCard(repo) { onOpen(repo) }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- search --

@Composable
fun SearchScreen(seed: String?, onOpen: (Repo) -> Unit) {
    var query by rememberSaveable { mutableStateOf(seed ?: "") }
    var forge by rememberSaveable { mutableStateOf("github") }
    var results by remember { mutableStateOf<List<Repo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        if (query.isBlank()) return
        scope.launch {
            loading = true
            error = ""
            try {
                results = Api.search(forge, query.trim(), 1)
            } catch (t: Throwable) {
                error = t.message ?: "搜索失败"
            }
            loading = false
        }
    }

    LaunchedEffect(seed) {
        if (!seed.isNullOrBlank()) {
            query = seed
            loading = true
            error = ""
            try {
                results = Api.search(forge, seed, 1)
            } catch (t: Throwable) {
                error = t.message ?: "搜索失败"
            }
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        ScreenTitle("搜索")
        Column(Modifier.padding(horizontal = 16.dp)) {
            GlassSurface(modifier = Modifier.fillMaxWidth(), shape = Capsule()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SfIcon("magnifyingglass", "搜索", size = 18.dp,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f).padding(vertical = 10.dp)) {
                        if (query.isEmpty()) {
                            Text(
                                "搜索开源应用",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    GlasmioButton(onClick = { runSearch() }) { Text("搜索") }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallButton(
                    if (forge == "github") "GitHub ✓" else "GitHub"
                ) { forge = "github"; if (query.isNotBlank()) runSearch() }
                SmallButton(
                    if (forge == "codeberg") "Codeberg ✓" else "Codeberg"
                ) { forge = "codeberg"; if (query.isNotBlank()) runSearch() }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (loading) {
            Text("搜索中…", Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (error.isNotBlank()) {
            Text("搜索失败：$error", Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (results.isEmpty()) {
            Text(
                if (query.isBlank()) "输入关键词开始搜索" else "没有找到结果",
                Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(results) { repo ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    RepoCard(repo) { onOpen(repo) }
                }
            }
        }
    }
}

// ----------------------------------------------------------------- detail --

@Composable
fun DetailScreen(repo: Repo, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var releases by remember { mutableStateOf<List<Release>>(emptyList()) }
    var readme by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf("") }

    LaunchedEffect(repo.key) {
        AppState.addHistory(repo.key)
        try {
            releases = Api.releases(repo)
        } catch (t: Throwable) {
            error = t.message ?: "加载失败"
        }
        readme = Api.readme(repo)
        loading = false
    }

    fun openUrl(url: String) {
        try {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Throwable) {
        }
    }

    val link = repo.url.ifBlank {
        if (repo.forge == "github") "https://github.com/${repo.owner}/${repo.name}"
        else "https://codeberg.org/${repo.owner}/${repo.name}"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallButton("‹ 返回", onClick = onBack)
                Spacer(Modifier.width(8.dp))
                Text(
                    repo.name, style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(repo.fullName, style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(repo.description.ifBlank { "暂无简介" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            buildString {
                                append("★ ${repo.stars}")
                                if (repo.language.isNotBlank()) append(" · ${repo.language}")
                                append(" · ${if (repo.forge == "github") "GitHub" else "Codeberg"}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val fav = AppState.isFavorite(repo.key)
                            SmallButton(if (fav) "已收藏" else "收藏") {
                                AppState.toggleFavorite(repo.key)
                            }
                            SmallButton("打开仓库") { openUrl(link) }
                        }
                    }
                }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                SectionTitle("版本与安装包")
            }
        }
        if (loading) {
            item {
                Text("加载中…", Modifier.padding(horizontal = 26.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else if (error.isNotBlank()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface { Text("获取版本失败：$error", Modifier.padding(16.dp)) }
                }
            }
        } else if (releases.isEmpty()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface { Text("这个仓库还没有发布版本", Modifier.padding(16.dp)) }
                }
            }
        } else {
            items(releases) { rel ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(
                                rel.title.ifBlank { rel.tag },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (rel.date.isNotBlank()) {
                                Text(
                                    rel.date.take(10),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val files = rel.assets.filter {
                                AppState.downloadNonApk || it.name.endsWith(".apk", true)
                            }
                            if (files.isEmpty()) {
                                Text(
                                    if (AppState.downloadNonApk) "该版本没有可下载文件"
                                    else "该版本没有 APK 安装包（可在设置里开启「下载非 APK 文件」）",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            } else {
                                files.forEach { asset ->
                                    var expanded by remember(asset.url) { mutableStateOf(false) }
                                    Row(
                                        Modifier.fillMaxWidth().padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                asset.name,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = if (expanded) Int.MAX_VALUE else 1,
                                                softWrap = expanded,
                                                overflow = if (expanded) TextOverflow.Clip
                                                else TextOverflow.MiddleEllipsis
                                            )
                                            if (asset.size > 0) {
                                                Text(
                                                    formatSize(asset.size),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (expanded) "收起" else "展开",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .clip(Capsule())
                                                .clickable { expanded = !expanded }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        SmallButton("下载") {
                                            Downloads.enqueue(
                                                ctx,
                                                "${repo.name} ${rel.tag}",
                                                asset.name,
                                                asset.url
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (readme.isNotBlank()) {
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SectionTitle("README")
                }
            }
            item {
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            readme.take(6000),
                            Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------- downloads --

@Composable
fun DownloadsScreen() {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        ScreenTitle("下载")
        if (Downloads.tasks.isEmpty()) {
            Text(
                "还没有下载任务",
                Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(Downloads.tasks, key = { it.id }) { task ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    GlassSurface(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(task.fileName, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(8.dp))
                            val frac = if (task.total > 0) task.done.toFloat() / task.total else 0f
                            CapsuleProgress(frac)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    when (task.state) {
                                        Downloads.QUEUED -> "等待中"
                                        Downloads.RUNNING -> "${(frac * 100).toInt()}%  ${task.done / 1048576}MB / ${task.total / 1048576}MB"
                                        Downloads.DONE -> "已完成 · ${task.saved}"
                                        else -> "失败 · ${task.error}"
                                    },
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                when (task.state) {
                                    Downloads.RUNNING, Downloads.QUEUED -> {
                                        SmallButton("取消") { Downloads.cancel(task) }
                                    }
                                    Downloads.DONE -> {
                                        if (task.fileName.endsWith(".apk", true)) {
                                            SmallButton("安装") {
                                                val f = java.io.File(ctx.cacheDir, "apks/${task.fileName}")
                                                Downloads.install(ctx, f)
                                            }
                                        }
                                    }
                                    else -> SmallButton("重试") { Downloads.retry(ctx, task) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(pkg: String, label: String, size: Dp) {
    val ctx = LocalContext.current
    val icon = remember(pkg) {
        try {
            val d = ctx.packageManager.getApplicationIcon(pkg)
            val w = d.intrinsicWidth.coerceAtLeast(1)
            val h = d.intrinsicHeight.coerceAtLeast(1)
            val b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(b)
            d.setBounds(0, 0, w, h)
            d.draw(canvas)
            b.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
    Box(
        Modifier.size(size).clip(ContinuousRoundedRectangle(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        val img = icon
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                label.take(1).uppercase(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// ---------------------------------------------------------------- library --

@Composable
fun LibraryScreen(onOpen: (Repo) -> Unit) {
    val ctx = LocalContext.current
    val installedApps = remember {
        try {
            ctx.packageManager.getInstalledPackages(0)
                .filter { (it.applicationInfo?.flags ?: 0) and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 }
        } catch (_: Throwable) {
            emptyList()
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("应用库") }
        if (AppState.favorites.isNotEmpty()) {
            item { Box(Modifier.padding(horizontal = 16.dp)) { SectionTitle("收藏") } }
            items(AppState.favorites.toList()) { key ->
                val repo = Api.repoFromKey(key)
                if (repo != null) {
                    Box(Modifier.padding(horizontal = 16.dp)) {
                        RepoCard(repo) { onOpen(repo) }
                    }
                }
            }
        }
        item { Box(Modifier.padding(horizontal = 16.dp)) { SectionTitle("已安装的应用") } }
        items(installedApps) { info ->
            val label = try {
                ctx.packageManager.getApplicationLabel(info.applicationInfo ?: return@items).toString()
            } catch (_: Throwable) {
                info.packageName
            }
            val version = info.versionName ?: ""
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIcon(pkg = info.packageName, label = label, size = 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$version · ${info.packageName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------- settings --

@Composable
fun SettingsScreen(onAbout: () -> Unit) {
    val ctx = LocalContext.current
    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Throwable) {
            }
            AppState.saveDownloadTree(uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("设置") }

        item { Box(Modifier.padding(horizontal = 22.dp)) { SectionTitle("外观") } }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("深色模式", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("跟随系统", "深色", "浅色").forEachIndexed { i, name ->
                                SmallButton(
                                    if (AppState.darkMode == i) "$name ✓" else name
                                ) { AppState.setDark(i) }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("强调色", style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AppState.accents.forEach { a ->
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(a.color)
                                        .clickable { AppState.setAccent(a.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Box(Modifier.padding(horizontal = 22.dp)) { SectionTitle("下载") } }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("仅 Wi-Fi 下载", Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge)
                            GlasmioSwitch(AppState.wifiOnly, { AppState.saveWifiOnly(it) })
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("下载完自动安装", Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge)
                            GlasmioSwitch(AppState.autoInstall, { AppState.saveAutoInstall(it) })
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("下载非 APK 文件",
                                    style = MaterialTheme.typography.bodyLarge)
                                Text("开启后可以下载版本里的所有文件（不限 APK）",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            GlasmioSwitch(AppState.downloadNonApk, { AppState.saveDownloadNonApk(it) })
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "下载位置：" + if (AppState.downloadTree.isBlank()) "Download/GtStore（系统下载目录）"
                            else "自选文件夹",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SmallButton("选择文件夹") { treePicker.launch(null) }
                            SmallButton("恢复默认") { AppState.saveDownloadTree("") }
                        }
                    }
                }
            }
        }

        item { Box(Modifier.padding(horizontal = 22.dp)) { SectionTitle("GitHub") } }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("访问令牌（可选，提高 API 限额）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        GlasmioTextField(
                            value = AppState.token,
                            onValueChange = { AppState.saveToken(it) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "ghp_..."
                        )
                    }
                }
            }
        }

        item { Box(Modifier.padding(horizontal = 22.dp)) { SectionTitle("关于") } }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onAbout
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text("Gt Store 2.1.3", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold)
                        Text("界面采用 Glasmio · 更新内容与开源许可",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item {
            Box(Modifier.padding(horizontal = 16.dp)) {
                GlassSurface(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.author_avatar),
                            contentDescription = "作者头像",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(56.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("作者：李晓", style = MaterialTheme.typography.bodyLarge)
                            Text("反馈 QQ 群：1106205868",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

}

@Composable
fun AboutOverlay(onDismiss: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(R.drawable.about_logo),
                    contentDescription = "Gt Store 标志",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(88.dp).clip(CircleShape)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "关于 Gt Store",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "2.1.3",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    "开源应用商店：浏览 GitHub 与 Codeberg 上的开源项目，下载并安装 APK。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "界面与交互采用开源项目 Glasmio（Apache-2.0）\nhttps://github.com/NEORUAA/Glasmio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "2.1.3 更新\n" +
                        "· 应用库里的已安装应用显示真实应用图标\n" +
                        "· 设置新增「下载非 APK 文件」，默认开启\n" +
                        "· 详情页可下载版本里的全部文件（不限 APK）\n" +
                        "· 长文件名默认中间截断，可展开 / 收起查看全名\n\n" +
                        "2.1.2\n" +
                        "· 分节标题左对齐胶囊、Glasmio 原生玻璃导航栏\n" +
                        "· 搜索页玻璃胶囊搜索框、关于面板玻璃化\n\n" +
                        "2.1.1\n" +
                        "· 玻璃卡片 + 项目头像、分类横向胶囊、圆形 Logo / 头像\n\n" +
                        "作者：李晓",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                GlasmioButton(onClick = onDismiss) { Text("关闭") }
            }
        }
    }
}
