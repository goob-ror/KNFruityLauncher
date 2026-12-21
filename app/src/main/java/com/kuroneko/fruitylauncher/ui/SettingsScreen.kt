package com.kuroneko.fruitylauncher.ui

import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import com.kuroneko.fruitylauncher.LOCK_PLACES
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import com.kuroneko.fruitylauncher.W_SPOTIFY
import com.kuroneko.fruitylauncher.TodoCalendar
import androidx.compose.runtime.LaunchedEffect
import com.kuroneko.fruitylauncher.Album
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.Image
import android.net.Uri
import com.kuroneko.fruitylauncher.everyLabel
import com.kuroneko.fruitylauncher.W_ALBUM
import com.kuroneko.fruitylauncher.ALBUM_EVERY
import com.kuroneko.fruitylauncher.Spotify
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.Apps
import com.kuroneko.fruitylauncher.BuildConfig
import com.kuroneko.fruitylauncher.CrashLog
import com.kuroneko.fruitylauncher.FONTS
import com.kuroneko.fruitylauncher.FruityViewModel
import com.kuroneko.fruitylauncher.Screen
import com.kuroneko.fruitylauncher.TASK_MANAGER_PACKAGE
import com.kuroneko.fruitylauncher.TEXT_SIZES
import com.kuroneko.fruitylauncher.Usage
import com.kuroneko.fruitylauncher.DIM_LEVELS
import com.kuroneko.fruitylauncher.GOAL_OPTIONS
import com.kuroneko.fruitylauncher.ICON_MODES
import com.kuroneko.fruitylauncher.WALLPAPER_MODES
import com.kuroneko.fruitylauncher.Wallpaper
import com.kuroneko.fruitylauncher.Shell
import com.kuroneko.fruitylauncher.ShizukuState
import com.kuroneko.fruitylauncher.goalLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Main settings page: fruits first, then a few rows that open the other pages. */
@Composable
fun SettingsScreen(vm: FruityViewModel, go: (Screen) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current
    val hiddenCount = vm.apps.count { it.packageName in vm.hidden }
    Page("settings", back) {
        FruitPicker(vm, big = false)

        Section("home") {
            LinkRow("widgets", "${vm.layout.size} on your home", chevron = true) { go(Screen.Widgets) }
            LinkRow("look", "${vm.font}, ${if (vm.iconMode == "off") "no icons" else "${vm.iconMode} icons"}", chevron = true) {
                go(Screen.Look)
            }
            LinkRow("swipes", "apps, settings", chevron = true) { go(Screen.Swipes) }
        }
        Section("connected") {
            SwitchRow("Spotify on home", vm.spotifyOn) { vm.updateSpotify(!vm.spotifyOn) }
            if (vm.spotifyOn) {
                val small = W_SPOTIFY in vm.small
                LinkRow("card size", if (small) "2×2" else "wide") { vm.updateSmall(W_SPOTIFY, !small) }
                SpotifyHelp(vm)
            }
            LinkRow("photo album", when {
                vm.album == null -> "pick pictures"
                vm.album?.picked == true -> "${vm.album?.ids?.size} pictures"
                else -> vm.album?.name?.ifEmpty { "not found" }
            }, chevron = true) { go(Screen.Album) }
            LinkRow("to-dos in Google Calendar", if (vm.todoCalendar != 0L) "on" else "off", chevron = true) { go(Screen.Todos) }
        }
        Section("launcher") {
            LinkRow("hidden apps", if (hiddenCount == 0) "none" else "$hiddenCount", chevron = true) { go(Screen.Hidden) }
            LinkRow("first-time setup", if (remember(vm.tick) { isDefaultHome(ctx) }) "done" else "to do", chevron = true) {
                go(Screen.Setup)
            }
            LinkRow("back up and restore", "", chevron = true) { go(Screen.Backup) }
            LinkRow("more", "focus, goal, Shizuku", chevron = true) { go(Screen.More) }
        }
    }
}

/** What's still needed before the Spotify card can show a song. */
@Composable
private fun SpotifyHelp(vm: FruityViewModel) {
    val ctx = LocalContext.current
    val installed = remember(vm.tick) { Spotify.installed(ctx) }
    when {
        !installed -> LinkRow("get Spotify", "not installed", chevron = true) { Spotify.install(ctx) }
        BuildConfig.SPOTIFY_ACCESS -> {
            val access = remember(vm.tick) { Spotify.hasAccess(ctx) }
            LinkRow("see what's playing", if (access) "on" else "allow", chevron = true) { Spotify.askAccess(ctx) }
        }
        else -> {
            LinkRow("open Spotify", null, chevron = true) { Spotify.open(ctx) }
            Note("in Spotify's settings, turn on Device Broadcast Status. then KN can show the song, without any permission.")
        }
    }
}

/** Which pictures the photo widget shows and how often it changes. */
@Composable
fun AlbumScreen(vm: FruityViewModel, back: () -> Unit) {
    val pickPictures = rememberPicturePicker(vm)
    val pickFolder = rememberAlbumPicker(vm)
    val album = vm.album
    val mine = album?.takeIf { it.picked }
    Page("photo album", back) {
        BigButton(if (mine == null) "pick pictures" else "add pictures", onClick = pickPictures)
        if (mine != null) {
            Note("${mine.ids.size} ${if (mine.ids.size == 1) "picture" else "pictures"} in the slideshow. tap one to take it out.")
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mine.ids.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { id -> key(id) { PictureTile(mine.uri(id), Modifier.weight(1f)) { vm.removePicture(id) } } }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        LinkRow(
            if (mine == null) "or use a whole folder" else "use a whole folder instead",
            album?.takeIf { !it.picked }?.let { if (it.name.isEmpty()) "not found" else "${it.name}, ${it.ids.size}" },
            chevron = true, onClick = pickFolder,
        )
        Section("change the photo every") {
            Segments(ALBUM_EVERY.map(::everyLabel), everyLabel(vm.albumEvery), { label ->
                ALBUM_EVERY.firstOrNull { everyLabel(it) == label }?.let { vm.updateAlbumEvery(it) }
            })
        }
        Section("on home") {
            val on = W_ALBUM in vm.layout
            SwitchRow("show on home", on) { if (on) vm.removeWidget(W_ALBUM) else vm.addWidget(W_ALBUM) }
            Segments(listOf("wide", "2×2"), if (W_ALBUM in vm.small) "2×2" else "wide", { vm.updateSmall(W_ALBUM, it == "2×2") })
        }
        if (album != null) LinkRow(if (mine == null) "stop using this folder" else "take out all pictures", null) { vm.removeAlbum() }
        Note("KN sees only what you pick here, and copies nothing.")
    }
}

/** The optional link between to-dos and a calendar on the phone. */
@Composable
fun TodosScreen(vm: FruityViewModel, back: () -> Unit) {
    val ctx = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (TodoCalendar.hasAccess(ctx)) vm.linkTodos()
        else Toast.makeText(ctx, "KN needs calendar access for this", Toast.LENGTH_SHORT).show()
    }
    val on = vm.todoCalendar != 0L
    val access = remember(vm.tick, on) { TodoCalendar.hasAccess(ctx) }
    LaunchedEffect(vm.tick, access) { if (access) vm.loadCalendars() }
    Page("to-dos", back) {
        SwitchRow("show in my calendar", on) {
            when {
                on -> vm.useCalendar(0)
                access -> vm.linkTodos()
                else -> ask.launch(TodoCalendar.PERMISSIONS)
            }
        }
        if (on && !access) LinkRow("calendar access", "allow", chevron = true) { ask.launch(TodoCalendar.PERMISSIONS) }
        if (on && access) {
            Section("which calendar") {
                vm.calendars.forEach { c ->
                    LinkRow(c.name.ifEmpty { c.account }, when {
                        c.id == vm.todoCalendar -> "in use"
                        c.google -> c.account.takeIf { it != c.name }
                        else -> "not Google"
                    }) { vm.useCalendar(c.id) }
                }
            }
            if (vm.calendars.none { it.id == vm.todoCalendar }) Note("the calendar you picked isn't on this phone anymore. pick another one.")
            else if (vm.calendars.none { it.google }) Note("there's no Google calendar on this phone yet. add your Google account in the phone's settings.")
        }
        Section("how it works") {
            Note("each to-do becomes an all-day entry. checking it off adds a \u2713, and open ones move along to the next day.")
            Note("rename it or move it to another day in Google Calendar and KN follows. deleting it in KN, or turning this off, takes the entry out.")
            Note("your phone does the syncing with Google. KN itself still has no internet access, which is also why it can't use Google Tasks.")
        }
    }
}

/** A chosen picture; tapping takes it out of the slideshow (the photo itself is never touched). */
@Composable
private fun PictureTile(uri: Uri, modifier: Modifier, onRemove: () -> Unit) {
    val ctx = LocalContext.current
    val image by produceState<ImageBitmap?>(null, uri) { value = Album.thumbnail(ctx, uri, 200) }
    Box(
        modifier.aspectRatio(1f).clip(RoundedCornerShape(18.dp)).background(Panel)
            .clickable(onClickLabel = "take out of the slideshow", onClick = onRemove),
    ) {
        image?.let { Image(it, contentDescription = "picture", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
        Box(
            Modifier.align(Alignment.TopEnd).padding(5.dp).size(22.dp).background(Ink, LocalFruit.current.shape),
            contentAlignment = Alignment.Center,
        ) { GlyphIcon(Glyphs.Close, Ground, 12.dp, 4f) }
    }
}

/** Colors, font, icons, text size and wallpaper. */
@Composable
fun LookScreen(vm: FruityViewModel, back: () -> Unit) {
    val ctx = LocalContext.current
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.pickWallpaper(uri)
    }
    Page("look", back, Modifier.alpha(if (vm.previewWall) 0.08f else 1f)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FruitPicker(vm, big = true)
        }
        Section("font") {
            // Each choice is written in its own font.
            Segments(FONTS, vm.font, { vm.updateFont(it) }) { name ->
                val type = fruitFont(name)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("10:24", fontFamily = type.family, fontWeight = type.head, fontSize = 24.sp, lineHeight = 28.sp)
                    Text(name, fontFamily = type.family, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 18.sp)
                }
            }
        }
        Section("app icons") { Segments(ICON_MODES, vm.iconMode, { vm.updateIconMode(it) }) }
        Section("text size") { Segments(TEXT_SIZES, vm.textSize, { vm.updateTextSize(it) }) }
        Section("wallpaper") {
            Segments(WALLPAPER_MODES, vm.wallpaper, { mode ->
                if (mode == "image" && !Wallpaper.hasImage(ctx)) {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else vm.updateWallpaper(mode)
            })
            if (vm.wallpaper == "image") {
                LinkRow("choose another picture", null) {
                    pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            if (vm.wallpaper != "fruit") {
                Text("theme color over it", color = Ink, fontSize = 17.sp, modifier = Modifier.padding(top = 12.dp, bottom = 8.dp))
                Segments(DIM_LEVELS.map { "$it%" }, "${vm.wallDim}%", { label ->
                    label.removeSuffix("%").toIntOrNull()?.let { vm.updateWallDim(it) }
                })
                // Press and hold: hide this page and show the wallpaper exactly as home will.
                Text(
                    "hold to preview", color = Ink, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 12.dp)
                        .border(1.dp, Ink, RoundedCornerShape(50))
                        .pointerInput(Unit) {
                            detectTapGestures(onPress = {
                                vm.previewWall = true
                                try { tryAwaitRelease() } finally { vm.previewWall = false }
                            })
                        }
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                )
            }
            if (vm.wallpaper == "image") {
                SwitchRow("black & white picture", vm.wallGray) { vm.updateWallGray(!vm.wallGray) }
            }
            Text(
                when (vm.wallpaper) {
                    "phone" -> "shows your phone's wallpaper behind KN, tinted as set above. pages other than home get a bit more color so text stays easy to read."
                    "image" -> "your picture is copied into KN's own storage, scaled to the screen. it isn't in backups."
                    else -> "the plain color of your fruit."
                },
                color = Dim, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp),
            )
        }
        PhoneWallSection(vm)
    }
}

/** The phone's own lock screen and home wallpapers in the fruit. */
@Composable
private fun PhoneWallSection(vm: FruityViewModel) {
    // Replacing the phone's wallpaper can't be undone (KN can't read the old one), so ask once each.
    var asking by remember { mutableStateOf<String?>(null) }
    asking?.let { which ->
        AlertDialog(
            onDismissRequest = { asking = null },
            containerColor = Panel,
            title = { Text("use your fruit on the $which?", color = Ink) },
            text = {
                Text("this replaces your phone's $which wallpaper. KN can't keep a copy of the one you have now, so to get it back later, set it again from your gallery.",
                    color = Dim, fontSize = 15.sp, lineHeight = 20.sp)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (which == "lock screen") vm.updatePhoneWall(lock = true) else vm.updatePhoneWall(home = true)
                    asking = null
                }) { Text("use fruit", color = Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { asking = null }) { Text("cancel", color = Ink) } },
        )
    }
    Section("phone wallpaper") {
        Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
            LockPreview(
                LocalFruit.current, if (vm.lockWall) vm.lockPlace else "off",
                Modifier.width(92.dp).aspectRatio(9f / 20f).clip(RoundedCornerShape(14.dp)).border(2.dp, Ink, RoundedCornerShape(14.dp)),
            )
            Text(
                "the lock screen and the recents screen belong to your phone, so KN colors them through the phone's own wallpaper. it follows when you change fruit.",
                color = Dim, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.weight(1f),
            )
        }
        SwitchRow("lock screen", vm.lockWall) { if (vm.lockWall) vm.updatePhoneWall(lock = false) else asking = "lock screen" }
        if (vm.lockWall) {
            Text("fruit on the lock screen", color = Ink, fontSize = 17.sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            Segments(LOCK_PLACES, vm.lockPlace, { vm.updatePhoneWall(place = it) })
        }
        SwitchRow("home screen, for recents", vm.homeWall) { if (vm.homeWall) vm.updatePhoneWall(home = false) else asking = "home screen" }
        Text(
            "the plain fruit color, which recents shows behind your open apps. turning either one off sets the phone's standard wallpaper.",
            color = Dim, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun SwipesScreen(vm: FruityViewModel, back: () -> Unit) {
    Page("swipes", back) {
        Section("on home") {
            InfoRow("right to left", "all apps")
            InfoRow("left to right", "settings")
            InfoRow("up, at the end of home", "all apps")
            InfoRow("down", "notifications")
            InfoRow("hold and drag anything", "move it")
            InfoRow("hold and let go", "size, remove")
            InfoRow("hold an empty spot", "widgets")
        }
        Section("lock") {
            SwitchRow("double-tap home to lock", vm.doubleTapLock) { vm.updateDoubleTapLock(!vm.doubleTapLock) }
            Note("needs Shizuku, set up in settings \u203a more")
        }
        Section("in the app list") {
            InfoRow("left to right", "back home")
            InfoRow("hold an app", "pin, rename, hide")
            SwitchRow("open the keyboard right away", vm.autoKeyboard) { vm.updateAutoKeyboard(!vm.autoKeyboard) }
        }
    }
}

@Composable
fun HiddenScreen(vm: FruityViewModel, back: () -> Unit) {
    Page("hidden apps", back) {
        val hiddenApps = vm.apps.filter { it.packageName in vm.hidden }
        if (hiddenApps.isEmpty()) {
            Text("none · hold an app in the app list to hide it", color = Dim, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
        hiddenApps.forEach { app ->
            LinkRow(app.label, "unhide") { vm.setHidden(app.packageName, false) }
        }
    }
}

@Composable
fun BackupScreen(vm: FruityViewModel, back: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportJson().toByteArray()) } != null
                } catch (e: Exception) { false }
            }
            toast(if (ok) "backup saved" else "couldn't save backup")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                try {
                    ctx.contentResolver.openInputStream(uri)?.use { s ->
                        // Backups are small; refuse anything over 1 MB.
                        val bytes = s.readBytes()
                        if (bytes.size > 1_000_000) null else String(bytes)
                    }
                } catch (e: Exception) { null }
            }
            val ok = text != null && vm.importJson(text)
            toast(if (ok) "backup restored" else "not a KN Fruity Launcher backup")
        }
    }

    Page("backup", back) {
        LinkRow("export settings & to-dos", null) {
            val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
            exportLauncher.launch("kn-fruity-backup-$day.json")
        }
        LinkRow("restore from file", null) {
            importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
        }
        Text("the backup file contains your to-dos, habits, note and app list settings", color = Dim, fontSize = 14.sp)
    }
}

/** Everything that rarely changes: goal, focus mode, Shizuku, other pages and about. */
@Composable
fun MoreScreen(vm: FruityViewModel, go: (Screen) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current
    val hasUsage = remember(vm.tick) { Usage.hasAccess(ctx) }
    val hasTaskManager = remember(vm.tick) {
        ctx.packageManager.getLaunchIntentForPackage(TASK_MANAGER_PACKAGE) != null
    }
    var crashTick by remember { mutableIntStateOf(0) }
    val crashLog = remember(vm.tick, crashTick) { CrashLog.read(ctx) }
    fun toast(msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()

    Page("more", back) {
        Section("screen-time goal") {
            Segments(GOAL_OPTIONS.map(::goalLabel), goalLabel(vm.goalMinutes), { label ->
                GOAL_OPTIONS.firstOrNull { goalLabel(it) == label }?.let { vm.updateGoal(it) }
            })
            Note("you get one reminder the day you pass it")
        }

        Label("focus mode", Modifier.padding(top = 24.dp, bottom = 4.dp))
        val distractingApps = vm.apps.filter { it.packageName in vm.distracting }
        if (distractingApps.isEmpty()) {
            Text("hold an app in the app list › mark distracting. during a focus session it asks before opening.",
                color = Dim, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
        }
        distractingApps.forEach { app ->
            LinkRow(app.label, "remove") { vm.toggleDistracting(app.packageName) }
        }

        Label("Shizuku, no root needed", Modifier.padding(top = 24.dp, bottom = 4.dp))
        when (vm.shizuku) {
            ShizukuState.NotInstalled -> LinkRow("install Shizuku", "not installed") { Shell.openShizuku(ctx) }
            ShizukuState.NotRunning -> LinkRow("start Shizuku", "not running") { Shell.openShizuku(ctx) }
            ShizukuState.NoPermission -> LinkRow("allow KN to use Shizuku", "ask") { vm.requestShizuku() }
            ShizukuState.Ready -> LinkRow("Shizuku", "ready") {}
        }
        Text("lets KN force-stop and disable apps and lock the screen. after a restart, open Shizuku and start it again.",
            color = Dim, fontSize = 14.sp, lineHeight = 19.sp)

        if (vm.disabledApps.isNotEmpty()) {
            Label("disabled apps", Modifier.padding(top = 28.dp, bottom = 4.dp))
            vm.disabledApps.forEach { (pkg, label) ->
                LinkRow(label, "enable") {
                    if (vm.shizuku == ShizukuState.Ready) vm.enableApp(pkg) else toast("start Shizuku first")
                }
            }
        }

        Section("phone") {
            LinkRow("recent apps and memory", "tasks", chevron = true) { go(Screen.Tasks) }
            LinkRow("make KN your home screen", null) { Apps.start(ctx, Intent(Settings.ACTION_HOME_SETTINGS)) }
            LinkRow("usage access", if (hasUsage) "on" else "off") {
                Apps.start(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
            LinkRow("KN Task Manager", if (hasTaskManager) "installed" else "not installed") {
                if (!Apps.openTaskManager(ctx)) toast("KN Task Manager isn't installed yet")
            }
        }

        Label("about", Modifier.padding(top = 24.dp, bottom = 4.dp))
        LinkRow("version", BuildConfig.VERSION_NAME) {}
        if (crashLog.isEmpty()) {
            LinkRow("crash log", "empty") {}
        } else {
            LinkRow("crash log", "share") {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_SUBJECT, "KN Fruity Launcher crash log")
                    .putExtra(Intent.EXTRA_TEXT, crashLog.takeLast(50_000))
                Apps.start(ctx, Intent.createChooser(send, "share crash log"))
            }
            LinkRow("clear crash log", null) { CrashLog.clear(ctx); crashTick++ }
        }
        LinkRow("uninstall KN", "", chevron = true) { go(Screen.Uninstall) }
    }
}

// ---------- Building blocks ----------

@Composable
private fun Page(title: String, back: () -> Unit, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().padding(horizontal = 24.dp).verticalScroll(rememberScrollState())) {
        PageHeader(title, back)
        content()
        Spacer(Modifier.padding(bottom = 32.dp))
    }
}

@Composable
private fun Section(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.padding(top = 18.dp)) {
        Label(label, Modifier.padding(bottom = 6.dp))
        content()
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = Dim, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun InfoRow(what: String, does: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(what, color = Ink, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Text(does, color = Dim, fontSize = 15.sp, modifier = Modifier.align(Alignment.CenterVertically))
    }
}

/** Ring with a small gap around the fruit that's in use. Every card keeps the space, so nothing moves. */
@Composable
private fun Modifier.fruitCard(f: Fruit, on: Boolean, radius: Dp, onClick: () -> Unit): Modifier = this
    .border(3.dp, if (on) Ink else Color.Transparent, RoundedCornerShape(radius + 5.dp))
    .padding(5.dp)
    .clip(RoundedCornerShape(radius))
    .background(f.ground)
    .border(if (on) 0.dp else 2.dp, f.card, RoundedCornerShape(radius))
    .clickable(onClick = onClick)
    .semantics { selected = on; role = Role.RadioButton }

/**
 * All fruits in a row that scrolls sideways, out to the screen edges so the next one peeks in. The
 * arrows step to the fruit before or after the current one. A swipe on the row only scrolls it.
 */
@Composable
private fun FruitPicker(vm: FruityViewModel, big: Boolean) {
    val list = rememberLazyListState()
    val now = AllFruits.indexOfFirst { it.key == vm.fruit }.coerceAtLeast(0)
    val margin = 24.dp
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(now) {
        // Bring the current fruit in view, unless it already is.
        val info = list.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == now }
        val whole = item != null && item.offset >= 0 && item.offset + item.size <= info.viewportEndOffset - info.afterContentPadding
        if (!whole) { if (first) list.scrollToItem(now) else list.animateScrollToItem(now) }
        first = false
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LazyRow(
            state = list,
            contentPadding = PaddingValues(horizontal = margin),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.layout { m, c ->
                val extra = margin.roundToPx() * 2
                val p = m.measure(c.copy(minWidth = c.maxWidth + extra, maxWidth = c.maxWidth + extra))
                layout(c.maxWidth, p.height) { p.place(-extra / 2, 0) }
            },
        ) {
            items(AllFruits, key = { it.key }) { f ->
                val pick = { vm.updateFruit(f.key) }
                if (big) BigFruitCard(f, f.key == vm.fruit, pick) else SmallFruitCard(f, f.key == vm.fruit, pick)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            // At either end the arrow goes around to the other side.
            GlyphButton(Glyphs.Left, "previous fruit") { vm.updateFruit(AllFruits[(now + AllFruits.size - 1) % AllFruits.size].key) }
            AllFruits.forEachIndexed { i, _ ->
                Box(Modifier.padding(horizontal = 4.dp).size(if (i == now) 10.dp else 7.dp).background(if (i == now) Ink else Track, CircleShape))
            }
            GlyphButton(Glyphs.Right, "next fruit") { vm.updateFruit(AllFruits[(now + 1) % AllFruits.size].key) }
        }
    }
}

@Composable
private fun SmallFruitCard(f: Fruit, on: Boolean, onClick: () -> Unit) {
    // A fixed size: the longest name only just fits, so it can't grow with the text size.
    val name = with(LocalDensity.current) { 15.dp.toSp() }
    Column(
        Modifier.width(100.dp).fruitCard(f, on, 24.dp, onClick).padding(top = 10.dp, bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        FruitArt(f.key, Modifier.size(68.dp))
        Text(f.key, color = f.ink, fontSize = name, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun BigFruitCard(f: Fruit, on: Boolean, onClick: () -> Unit) {
    Box(Modifier.width(276.dp).fruitCard(f, on, 28.dp, onClick).heightIn(min = 116.dp)) {
        Box(Modifier.matchParentSize()) {
            FruitArt(f.key, Modifier.align(Alignment.TopEnd).offset(x = 34.dp, y = (-4).dp).requiredSize(130.dp))
        }
        Column(
            Modifier.align(Alignment.CenterStart).padding(start = 20.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(f.key, color = f.ink, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = HeadWeight)
            if (on) {
                Text("on your home", color = f.ground, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(f.ink, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp))
            } else Text(f.note, color = f.dim, fontSize = 15.sp)
        }
    }
}

@Composable
private fun SwitchRow(name: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, color = Ink, fontSize = 18.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Ground, checkedTrackColor = Ink, checkedBorderColor = Ink,
                uncheckedThumbColor = Dim, uncheckedTrackColor = Ground, uncheckedBorderColor = Dim,
            ),
        )
    }
}

@Composable
internal fun LinkRow(title: String, value: String?, chevron: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 50.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = Ink, fontSize = 18.sp, modifier = Modifier.weight(1f))
        if (!value.isNullOrEmpty()) {
            Text(value, color = Dim, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 170.dp))
        }
        if (chevron) GlyphIcon(Glyphs.Right, Dim, 16.dp, 2.4f)
    }
}
