package app.sumi.store

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kyant.shapes.Capsule
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.core.glasmioColorScheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.icons.SfIcon
import androidx.compose.foundation.isSystemInDarkTheme

private val tabs = listOf("house", "magnifyingglass", "arrow.down.circle", "square.grid.2x2", "gearshape")
private val tabLabels = listOf("首页", "搜索", "下载", "应用库", "设置")

@Composable
fun GtApp() {
    val systemDark = isSystemInDarkTheme()
    val dark = when (AppState.darkMode) {
        1 -> true
        2 -> false
        else -> systemDark
    }
    val accent = AppState.accent()
    GlasmioTheme(
        isDark = dark,
        colorScheme = glasmioColorScheme(dark, accent)
    ) {
        GlasmioBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampledContent = { Wallpaper(dark, accent) },
            overlayContent = {
                var tab by rememberSaveable { mutableStateOf(0) }
                var detail by remember { mutableStateOf<Repo?>(null) }
                var searchSeed by remember { mutableStateOf<String?>(null) }

                BackHandler(enabled = detail != null) { detail = null }

                Box(Modifier.fillMaxSize()) {
                    if (detail != null) {
                        DetailScreen(detail!!, onBack = { detail = null })
                    } else {
                        Box(Modifier.fillMaxSize()) {
                            Box(Modifier.fillMaxSize()) {
                                when (tab) {
                                    0 -> HomeScreen(
                                        onOpen = { detail = it },
                                        onSearch = { q ->
                                            searchSeed = q
                                            tab = 1
                                        }
                                    )
                                    1 -> SearchScreen(seed = searchSeed, onOpen = { detail = it })
                                    2 -> DownloadsScreen()
                                    3 -> LibraryScreen(onOpen = { detail = it })
                                    else -> SettingsScreen()
                                }
                            }
                            BottomDock(
                                selected = tab,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            ) { tab = it }
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun Wallpaper(dark: Boolean, accent: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val top = if (dark) Color(0xFF151A2E) else Color(0xFFF6F8FD)
        val bottom = if (dark) Color(0xFF08090F) else Color(0xFFE4EBF7)
        drawRect(Brush.verticalGradient(listOf(top, bottom)))
        drawCircle(
            brush = Brush.radialGradient(
                listOf(accent.copy(alpha = if (dark) 0.42f else 0.22f), Color.Transparent),
                center = Offset(size.width * 0.15f, size.height * 0.10f),
                radius = size.width * 0.95f
            ),
            radius = size.width * 0.95f,
            center = Offset(size.width * 0.15f, size.height * 0.10f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF7A4DFF).copy(alpha = if (dark) 0.34f else 0.16f), Color.Transparent),
                center = Offset(size.width * 0.95f, size.height * 0.32f),
                radius = size.width * 0.85f
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.95f, size.height * 0.32f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF1FB6A6).copy(alpha = if (dark) 0.26f else 0.14f), Color.Transparent),
                center = Offset(size.width * 0.35f, size.height * 0.92f),
                radius = size.width * 0.9f
            ),
            radius = size.width * 0.9f,
            center = Offset(size.width * 0.35f, size.height * 0.92f)
        )
    }
}

@Composable
fun BottomDock(selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    var dockWidth by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val tabWidthPx = if (dockWidth > 0) dockWidth / tabs.size else 0
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    val indicatorX by animateDpAsState(
        targetValue = with(density) { (tabWidthPx * selected).toDp() },
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 380f),
        label = "dockIndicator"
    )
    val indicatorWidth by animateDpAsState(
        targetValue = with(density) { tabWidthPx.toDp() },
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 380f),
        label = "dockIndicatorWidth"
    )

    GlassSurface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 10.dp)
            .height(66.dp)
            .fillMaxWidth()
            .onSizeChanged { dockWidth = it.width }
            .pointerInput(tabWidthPx) {
                if (tabWidthPx <= 0) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    val idx = (change.position.x / tabWidthPx).toInt()
                        .coerceIn(0, tabs.size - 1)
                    if (idx != currentSelected) currentOnSelect(idx)
                }
            },
        shape = Capsule()
    ) {
        // liquid lens that slides between tabs
        Box(
            Modifier
                .offset(x = indicatorX)
                .width(indicatorWidth)
                .fillMaxHeight()
                .padding(5.dp)
                .clip(Capsule())
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
        )
        Row(
            Modifier.fillMaxSize().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            tabs.forEachIndexed { index, icon ->
                val active = index == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clickable { onSelect(index) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SfIcon(
                        systemName = icon,
                        contentDescription = tabLabels[index],
                        size = 20.dp,
                        tint = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        tabLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
