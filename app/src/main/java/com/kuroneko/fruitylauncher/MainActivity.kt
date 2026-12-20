package com.kuroneko.fruitylauncher

import com.kuroneko.fruitylauncher.ui.TodosScreen
import com.kuroneko.fruitylauncher.ui.AlbumScreen
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import com.kuroneko.fruitylauncher.ui.fruitOf
import com.kuroneko.fruitylauncher.ui.SwipesScreen
import com.kuroneko.fruitylauncher.ui.MoreScreen
import com.kuroneko.fruitylauncher.ui.LookScreen
import com.kuroneko.fruitylauncher.ui.HiddenScreen
import com.kuroneko.fruitylauncher.ui.Ground
import com.kuroneko.fruitylauncher.ui.FocusScreen
import com.kuroneko.fruitylauncher.ui.BackupScreen
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.layout.ContentScale
import com.kuroneko.fruitylauncher.ui.GrayFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Modifier
import com.kuroneko.fruitylauncher.ui.DrawerScreen
import com.kuroneko.fruitylauncher.ui.FocusBlockDialog
import com.kuroneko.fruitylauncher.ui.HomeScreen
import com.kuroneko.fruitylauncher.ui.FruityTheme
import com.kuroneko.fruitylauncher.ui.SettingsScreen
import com.kuroneko.fruitylauncher.ui.SetupScreen
import com.kuroneko.fruitylauncher.ui.WidgetsScreen
import com.kuroneko.fruitylauncher.ui.UninstallScreen
import com.kuroneko.fruitylauncher.ui.TasksScreen

enum class Screen { Home, Drawer, Tasks, Settings, Setup, Widgets, Uninstall, Look, Focus, Swipes, Hidden, Backup, More, Album, Todos }

/** Where Back leads from each page. Home stays put: a launcher never closes. */
private fun parentOf(s: Screen) = when (s) {
    Screen.Look, Screen.Swipes, Screen.Hidden, Screen.Backup, Screen.More, Screen.Album, Screen.Todos -> Screen.Settings
    Screen.Uninstall -> Screen.More
    else -> Screen.Home
}

class MainActivity : ComponentActivity() {
    private val vm: FruityViewModel by viewModels()
    private val screen = mutableStateOf(Screen.Home)
    private val fromBelow = mutableStateOf(false)
    /** The widgets page opens from home (hold) or from settings; Back returns there. */
    private val widgetsFrom = mutableStateOf(Screen.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString("screen")?.let { name -> Screen.entries.firstOrNull { it.name == name } }
            ?.let { screen.value = it }
        if (!vm.setupDone) screen.value = Screen.Setup
        window.setFormat(PixelFormat.TRANSLUCENT)
        showPhoneWallpaper(vm.wallpaper == "phone")
        colorBars()
        setContent {
            FruityTheme(fruit = vm.fruit, font = vm.font, size = vm.textSize) {
                LaunchedEffect(vm.fruit) { colorBars() }
                LaunchedEffect(vm.wallpaper == "phone") { showPhoneWallpaper(vm.wallpaper == "phone") }
                // Plain fruit color unless a wallpaper is actually showing (also while a chosen picture loads).
                val showingWall = vm.wallpaper == "phone" || (vm.wallpaper == "image" && vm.wallImage != null)
                Surface(
                    Modifier.fillMaxSize(),
                    color = if (showingWall) ComposeColor.Transparent else Ground,
                ) {
                    if (showingWall) {
                        vm.wallImage?.takeIf { vm.wallpaper == "image" }?.let { img ->
                            Image(
                                img, contentDescription = null, contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                colorFilter = if (vm.wallGray) GrayFilter else null,
                            )
                        }
                        // Home uses the color setting as is. Other pages add more on top so text stays
                        // readable, but still follow the setting; "hold to preview" shows the home level.
                        val dim by animateFloatAsState(
                            wallDim(vm.wallDim, home = screen.value == Screen.Home || vm.previewWall),
                            tween(240), label = "dim",
                        )
                        Box(Modifier.fillMaxSize().background(Ground.copy(alpha = dim)))
                    }
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        // fromBelow: the app list was opened by swiping up, so it also leaves downwards.
                        val go: (Screen) -> Unit = { s ->
                            if (s != Screen.Home) fromBelow.value = false
                            if (s == Screen.Widgets) widgetsFrom.value = if (screen.value == Screen.Settings) Screen.Settings else Screen.Home
                            screen.value = s
                        }
                        val goBack: () -> Unit = {
                            screen.value = if (screen.value == Screen.Widgets) widgetsFrom.value else parentOf(screen.value)
                        }
                        BackHandler { if (screen.value != Screen.Setup) goBack() }
                        // Pages slide in from the side they were swiped from: apps from the right
                        // (or from below after a swipe up), settings from the left; others fade.
                        AnimatedContent(
                            targetState = screen.value, label = "page",
                            transitionSpec = {
                                val t = 240
                                val from = targetState
                                val back = initialState
                                when {
                                    from == Screen.Drawer && fromBelow.value ->
                                        (slideInVertically(tween(t)) { it / 4 } + fadeIn(tween(t))) togetherWith fadeOut(tween(120))
                                    back == Screen.Drawer && from == Screen.Home && fromBelow.value ->
                                        fadeIn(tween(t)) togetherWith (slideOutVertically(tween(t)) { it / 4 } + fadeOut(tween(160)))
                                    else -> {
                                        val dir = when {
                                            from == Screen.Drawer -> 1
                                            from == Screen.Settings && back == Screen.Home -> -1
                                            back == Screen.Drawer && from == Screen.Home -> -1
                                            back == Screen.Settings && from == Screen.Home -> 1
                                            else -> 0
                                        }
                                        if (dir == 0) fadeIn(tween(200)) togetherWith fadeOut(tween(120))
                                        else (slideInHorizontally(tween(t)) { w -> dir * w / 3 } + fadeIn(tween(t))) togetherWith
                                            (slideOutHorizontally(tween(t)) { w -> -dir * w / 3 } + fadeOut(tween(160)))
                                    }
                                }
                            },
                        ) { page ->
                            when (page) {
                                Screen.Home -> HomeScreen(vm, go, goUp = { fromBelow.value = true; screen.value = it })
                                Screen.Drawer -> Box(Modifier.fillMaxSize().swipeAway(toRight = true) { go(Screen.Home) }) {
                                    DrawerScreen(vm) { go(Screen.Home) }
                                }
                                Screen.Tasks -> TasksScreen(vm) { go(Screen.Home) }
                                Screen.Settings -> Box(Modifier.fillMaxSize().swipeAway(toRight = false) { go(Screen.Home) }) {
                                    SettingsScreen(vm, go, goBack)
                                }
                                Screen.Setup -> SetupScreen(vm) { vm.finishSetup(); go(Screen.Home) }
                                Screen.Widgets -> WidgetsScreen(vm, goBack)
                                Screen.Look -> LookScreen(vm, goBack)
                                Screen.Focus -> FocusScreen(vm, goBack)
                                Screen.Swipes -> SwipesScreen(vm, goBack)
                                Screen.Hidden -> HiddenScreen(vm, goBack)
                                Screen.Todos -> TodosScreen(vm, goBack)
                                Screen.Album -> AlbumScreen(vm, goBack)
                                Screen.Backup -> BackupScreen(vm, goBack)
                                Screen.More -> MoreScreen(vm, go, goBack)
                                Screen.Uninstall -> UninstallScreen(vm, goBack)
                            }
                        }
                        // Pages asked for by the view model (e.g. tapping KN in its own app list).
                        LaunchedEffect(vm.openPage) {
                            vm.openPage?.let { go(it); vm.openPage = null }
                        }
                        vm.blocked?.let { app ->
                            FocusBlockDialog(app, vm.timerEnd, onStay = { vm.stayFocused() }) {
                                vm.openAnyway(this@MainActivity)
                                go(Screen.Home)
                            }
                        }
                    }
                }
            }
        }
    }

    /** Lets the system draw the phone wallpaper behind KN, or stops it (KN then paints its own color). */
    private fun showPhoneWallpaper(show: Boolean) {
        if (show) window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
    }

    /** Status bar icons: dark on a light fruit, light on a dark one. */
    private fun colorBars() {
        val clear = Color.TRANSPARENT
        val style = if (fruitOf(vm.fruit).light) SystemBarStyle.light(clear, clear) else SystemBarStyle.dark(clear)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("screen", screen.value.name)
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    // Pressing the Home button while already in the launcher
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home during the first-run setup keeps you on it (e.g. right after picking KN as home).
        if (screen.value != Screen.Setup) screen.value = Screen.Home
    }
}

/** Swiping back the way the page came in closes it: apps to the right, settings to the left. */
private fun Modifier.swipeAway(toRight: Boolean, close: () -> Unit) = pointerInput(toRight) {
    var moved = 0f
    detectHorizontalDragGestures(
        onDragStart = { moved = 0f },
        onDragEnd = { if ((if (toRight) moved else -moved) > 80.dp.toPx()) close() },
    ) { _, by -> moved += by }
}
