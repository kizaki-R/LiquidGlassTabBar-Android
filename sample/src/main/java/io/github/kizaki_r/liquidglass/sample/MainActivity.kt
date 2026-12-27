package io.github.kizaki_r.liquidglass.sample

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.kizaki_r.liquidglass.LiquidGlassButton
import io.github.kizaki_r.liquidglass.LiquidGlassDefaults
import io.github.kizaki_r.liquidglass.LiquidGlassIconButton
import io.github.kizaki_r.liquidglass.LiquidGlassLegibility
import io.github.kizaki_r.liquidglass.LiquidGlassScaffold
import io.github.kizaki_r.liquidglass.LiquidGlassSegmentedControl
import io.github.kizaki_r.liquidglass.LiquidGlassSlider
import io.github.kizaki_r.liquidglass.LiquidGlassSwitch
import io.github.kizaki_r.liquidglass.LiquidGlassTab
import io.github.kizaki_r.liquidglass.LiquidGlassTabBar
import io.github.kizaki_r.liquidglass.adaptedTo
import io.github.kizaki_r.liquidglass.rememberLiquidGlassSystemSettings
import io.github.kizaki_r.liquidglass.sliderStyle
import io.github.kizaki_r.liquidglass.switchStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private class Tab(@param:StringRes val label: Int, val icon: ImageVector)

/** The null slot holds the "+" button: the pill skips it. */
private val tabs = listOf(
    Tab(R.string.home, Icons.Rounded.Home),
    Tab(R.string.controls, Icons.Rounded.Settings),
    null,
    Tab(R.string.saved, Icons.Rounded.Favorite),
    Tab(R.string.profile, Icons.Rounded.Person),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val systemDark = isSystemInDarkTheme()
            var dark by rememberSaveable { mutableStateOf(systemDark) }
            MaterialTheme(if (dark) darkColorScheme() else lightColorScheme()) {
                SystemBarIcons(dark)
                SampleScreen(dark, onDarkChange = { dark = it })
            }
        }
    }
}

@Composable
private fun SampleScreen(dark: Boolean, onDarkChange: (Boolean) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var clear by rememberSaveable { mutableStateOf(false) }
    var readable by rememberSaveable { mutableStateOf(false) }
    var blur by rememberSaveable { mutableFloatStateOf(1f) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val background = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.onBackground

    val base = if (clear) LiquidGlassDefaults.clearStyle(dark) else LiquidGlassDefaults.style(dark)
    val style = base.copy(
        panel = base.panel.copy(blur = base.panel.blur * blur),
        legibility = LiquidGlassLegibility(minContrast = if (readable) 4.5f else 1f),
    ).adaptedTo(rememberLiquidGlassSystemSettings())

    LiquidGlassScaffold(
        modifier = Modifier.fillMaxSize(),
        bar = {
            // Anything in this slot floats over the page and can be glass.
            LiquidGlassIconButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                darkTheme = dark,
                modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 16.dp, end = 16.dp),
            ) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.to_the_top), tint = tint) }

            LiquidGlassTabBar(
                selectedIndex = selected,
                onTabSelected = { selected = it },
                tabsCount = tabs.size,
                darkTheme = dark,
                style = style,
                accentColor = MaterialTheme.colorScheme.primary,
                isSelectable = { tabs[it] != null },
                onTabReselected = { scope.launch { listState.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 8.dp),
            ) {
                tabs.forEach { tab ->
                    if (tab == null) {
                        AddSlot()
                    } else {
                        LiquidGlassTab {
                            Icon(tab.icon, contentDescription = null, Modifier.size(22.dp), tint = tint)
                            Text(
                                stringResource(tab.label),
                                color = tint,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        },
    ) {
        // Whatever is drawn in here is what the glass bends, so the background belongs inside too.
        val page = Modifier.fillMaxSize().background(background)
        val title = tabs[selected]?.label ?: R.string.home
        if (title == R.string.controls) {
            ControlsPage(
                state = listState,
                modifier = page,
                dark = dark,
                onDarkChange = onDarkChange,
                clear = clear,
                onClearChange = { clear = it },
                readable = readable,
                onReadableChange = { readable = it },
                blur = blur,
                onBlurChange = { blur = it },
            )
        } else {
            Page(title = stringResource(title), state = listState, modifier = page) {
                FilterChip(selected = clear, onClick = { clear = !clear }, label = { Text(stringResource(R.string.clear_glass)) })
                FilterChip(selected = dark, onClick = { onDarkChange(!dark) }, label = { Text(stringResource(R.string.dark_theme)) })
            }
        }
    }
}

/** The controls that live inside a page. They need no scaffold: each one bends a copy of its own track. */
@Composable
private fun ControlsPage(
    state: LazyListState,
    modifier: Modifier,
    dark: Boolean,
    onDarkChange: (Boolean) -> Unit,
    clear: Boolean,
    onClearChange: (Boolean) -> Unit,
    readable: Boolean,
    onReadableChange: (Boolean) -> Unit,
    blur: Float,
    onBlurChange: (Float) -> Unit,
) {
    val context = LocalContext.current
    var view by rememberSaveable { mutableIntStateOf(0) }
    var volume by rememberSaveable { mutableFloatStateOf(3f) }
    var balance by rememberSaveable { mutableFloatStateOf(0.25f) }

    // Your own accent color; without it both are blue.
    val accent = MaterialTheme.colorScheme.primary
    val switch = LiquidGlassDefaults.switchStyle(dark, accentColor = accent)
    val slider = LiquidGlassDefaults.sliderStyle(dark, accentColor = accent)

    LazyColumn(
        modifier,
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Title(stringResource(R.string.controls)) }
        item {
            LiquidGlassSegmentedControl(
                selectedIndex = if (dark) 1 else 0,
                onSelectedIndexChange = { onDarkChange(it == 1) },
                labels = listOf(stringResource(R.string.light), stringResource(R.string.dark)),
                modifier = Modifier.fillMaxWidth(),
                darkTheme = dark,
            )
        }
        item {
            Card {
                Setting(stringResource(R.string.clear_glass)) {
                    LiquidGlassSwitch(clear, onClearChange, darkTheme = dark, style = switch)
                }
                Setting(stringResource(R.string.readable)) {
                    LiquidGlassSwitch(readable, onReadableChange, darkTheme = dark, style = switch)
                }
                Setting(stringResource(R.string.not_available)) {
                    LiquidGlassSwitch(true, {}, enabled = false, darkTheme = dark, style = switch)
                }
            }
        }
        item {
            Card {
                Caption(stringResource(R.string.blur, (blur * 100).roundToInt()))
                LiquidGlassSlider(blur, onBlurChange, valueRange = 0f..2f, darkTheme = dark, style = slider)
                Caption(stringResource(R.string.volume, volume.roundToInt()))
                LiquidGlassSlider(volume, { volume = it }, valueRange = 0f..5f, steps = 4, darkTheme = dark, style = slider)
                Caption(stringResource(R.string.balance))
                LiquidGlassSlider(balance, { balance = it }, valueRange = -1f..1f, neutralValue = 0f, darkTheme = dark, style = slider)
            }
        }
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(posters[2].second))
                    .padding(16.dp)
            ) {
                LiquidGlassSegmentedControl(
                    selectedIndex = view,
                    onSelectedIndexChange = { view = it },
                    labels = listOf(
                        stringResource(R.string.photos),
                        stringResource(R.string.albums),
                        stringResource(R.string.shared),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    darkTheme = dark,
                )
            }
        }
        item {
            // Without a backdrop, i.e. inside a page, a button is a flat fill.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val show = { text: Int -> Toast.makeText(context, text, Toast.LENGTH_SHORT).show() }
                LiquidGlassButton({ show(R.string.save) }, darkTheme = dark, tint = MaterialTheme.colorScheme.primary) {
                    Text(stringResource(R.string.save), color = MaterialTheme.colorScheme.onPrimary)
                }
                LiquidGlassButton({ show(R.string.cancel) }, darkTheme = dark) {
                    Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
        items(6) { index -> Poster(index) }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    content = content,
)

@Composable
private fun Setting(label: String, control: @Composable () -> Unit) = Row(
    Modifier.fillMaxWidth().height(56.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
    control()
}

@Composable
private fun Caption(text: String) =
    Text(text, Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)

/** A slot that is not a tab: any composable with weight(1f), handling its own clicks. */
@Composable
private fun RowScope.AddSlot() {
    val context = LocalContext.current
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        FilledIconButton(
            onClick = { Toast.makeText(context, R.string.add, Toast.LENGTH_SHORT).show() },
            modifier = Modifier.size(width = 48.dp, height = 36.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.add))
        }
    }
}

private val posters = listOf(
    R.string.harbour to listOf(Color(0xFF0B486B), Color(0xFF3B8686), Color(0xFFF7B267)),
    R.string.orchard to listOf(Color(0xFF2D6A4F), Color(0xFF95D5B2), Color(0xFFFFD166)),
    R.string.dusk to listOf(Color(0xFF3D1E6D), Color(0xFFD1495B), Color(0xFFFFB38A)),
    R.string.glacier to listOf(Color(0xFF1D3557), Color(0xFF457B9D), Color(0xFFE0FBFC)),
    R.string.ember to listOf(Color(0xFF6A040F), Color(0xFFE85D04), Color(0xFFFFBA08)),
)

@Composable
private fun Page(
    title: String,
    state: LazyListState,
    modifier: Modifier,
    switches: @Composable RowScope.() -> Unit,
) {
    LazyColumn(
        modifier,
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { Title(title) }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = switches) }
        items(15) { index -> Poster(index) }
    }
}

@Composable
private fun Title(text: String) = Text(
    text,
    Modifier.statusBarsPadding().padding(top = 20.dp),
    color = MaterialTheme.colorScheme.onBackground,
    fontSize = 34.sp,
    fontWeight = FontWeight.Bold,
)

@Composable
private fun Poster(index: Int) {
    val (name, colors) = posters[index % posters.size]
    Box(
        Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors))
            .padding(20.dp),
        contentAlignment = Alignment.BottomStart,
    ) {
        Text("${stringResource(name)} ${index + 1}", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}

/** Keeps the status and navigation bar icons readable when the theme is switched in the app. */
@Composable
private fun SystemBarIcons(dark: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(dark) {
        val clear = Color.Transparent.toArgb()
        val style = if (dark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
        activity.enableEdgeToEdge(style, style)
    }
}
