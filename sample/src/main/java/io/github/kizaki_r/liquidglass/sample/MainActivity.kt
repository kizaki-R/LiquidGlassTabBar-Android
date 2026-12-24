package io.github.kizaki_r.liquidglass.sample

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.kizaki_r.liquidglass.LiquidGlassDefaults
import io.github.kizaki_r.liquidglass.LiquidGlassScaffold
import io.github.kizaki_r.liquidglass.LiquidGlassTab
import io.github.kizaki_r.liquidglass.LiquidGlassTabBar
import kotlinx.coroutines.launch

private class Tab(val label: String, val icon: ImageVector)

/** The null slot holds the "+" button: the pill skips it. */
private val tabs = listOf(
    Tab("Home", Icons.Rounded.Home),
    Tab("Search", Icons.Rounded.Search),
    null,
    Tab("Saved", Icons.Rounded.Favorite),
    Tab("Profile", Icons.Rounded.Person),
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
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val background = MaterialTheme.colorScheme.background
    val tint = MaterialTheme.colorScheme.onBackground

    LiquidGlassScaffold(
        modifier = Modifier.fillMaxSize(),
        bar = {
            LiquidGlassTabBar(
                selectedIndex = selected,
                onTabSelected = { selected = it },
                tabsCount = tabs.size,
                darkTheme = dark,
                style = if (clear) LiquidGlassDefaults.clearStyle(dark) else LiquidGlassDefaults.style(dark),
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
                            Text(tab.label, color = tint, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        },
    ) {
        // Whatever is drawn in here is what the glass bends, so the background belongs inside too.
        Page(
            title = tabs[selected]?.label.orEmpty(),
            state = listState,
            modifier = Modifier.fillMaxSize().background(background),
        ) {
            FilterChip(selected = clear, onClick = { clear = !clear }, label = { Text("Clear glass") })
            FilterChip(selected = dark, onClick = { onDarkChange(!dark) }, label = { Text("Dark theme") })
        }
    }
}

/** A slot that is not a tab: any composable with weight(1f), handling its own clicks. */
@Composable
private fun RowScope.AddSlot() {
    val context = LocalContext.current
    Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
        FilledIconButton(
            onClick = { Toast.makeText(context, "Add", Toast.LENGTH_SHORT).show() },
            modifier = Modifier.size(width = 48.dp, height = 36.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add")
        }
    }
}

private val posters = listOf(
    "Harbour" to listOf(Color(0xFF0B486B), Color(0xFF3B8686), Color(0xFFF7B267)),
    "Orchard" to listOf(Color(0xFF2D6A4F), Color(0xFF95D5B2), Color(0xFFFFD166)),
    "Dusk" to listOf(Color(0xFF3D1E6D), Color(0xFFD1495B), Color(0xFFFFB38A)),
    "Glacier" to listOf(Color(0xFF1D3557), Color(0xFF457B9D), Color(0xFFE0FBFC)),
    "Ember" to listOf(Color(0xFF6A040F), Color(0xFFE85D04), Color(0xFFFFBA08)),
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
        item {
            Text(
                title,
                Modifier.statusBarsPadding().padding(top = 20.dp),
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), content = switches) }
        items(15) { index ->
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
                Text("$name ${index + 1}", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            }
        }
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
