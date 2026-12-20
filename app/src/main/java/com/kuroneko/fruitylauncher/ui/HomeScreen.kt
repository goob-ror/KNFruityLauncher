package com.kuroneko.fruitylauncher.ui

import com.kuroneko.fruitylauncher.homeKeys
import com.kuroneko.fruitylauncher.appKey
import com.kuroneko.fruitylauncher.AppEntry
import androidx.compose.runtime.CompositionLocalProvider
import android.os.SystemClock
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import com.kuroneko.fruitylauncher.W_ALBUM
import com.kuroneko.fruitylauncher.W_SPOTIFY
import com.kuroneko.fruitylauncher.W_SEARCH
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import com.kuroneko.fruitylauncher.sideSwipe
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import com.kuroneko.fruitylauncher.HomeSwipe
import com.kuroneko.fruitylauncher.homeSwipe
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.Apps
import com.kuroneko.fruitylauncher.W_ALARM
import com.kuroneko.fruitylauncher.W_CALENDAR
import com.kuroneko.fruitylauncher.W_CLOCK
import com.kuroneko.fruitylauncher.W_COUNTDOWN
import com.kuroneko.fruitylauncher.W_FOCUS
import com.kuroneko.fruitylauncher.W_FOCUS_STATS
import com.kuroneko.fruitylauncher.W_HABITS
import com.kuroneko.fruitylauncher.W_NOTE
import com.kuroneko.fruitylauncher.W_PROGRESS
import com.kuroneko.fruitylauncher.W_STATUS
import com.kuroneko.fruitylauncher.W_TODO
import com.kuroneko.fruitylauncher.W_USAGE
import com.kuroneko.fruitylauncher.W_WORLD
import com.kuroneko.fruitylauncher.Device
import com.kuroneko.fruitylauncher.FruityViewModel
import com.kuroneko.fruitylauncher.Resources
import com.kuroneko.fruitylauncher.Screen
import com.kuroneko.fruitylauncher.goalLabel
import com.kuroneko.fruitylauncher.overGoalMs
import com.kuroneko.fruitylauncher.duration
import com.kuroneko.fruitylauncher.gb
import com.kuroneko.fruitylauncher.ghz
import com.kuroneko.fruitylauncher.mmss
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(vm: FruityViewModel, go: (Screen) -> Unit, goUp: (Screen) -> Unit = go) {
    val ctx = LocalContext.current
    val openTasks = { if (!Apps.openTaskManager(ctx)) go(Screen.Tasks) }

    // Home swipes:
    //  right-to-left -> apps, left-to-right -> settings. Home follows the finger. Once a touch is
    //  clearly sideways it belongs to the swipe, so a widget under the finger doesn't also get tapped.
    //  Taps, holds and up/down scrolling are left alone.
    //  up (list already at the bottom) -> apps, down (already at the top) -> notifications.
    //  hold an app or widget -> move it (or, let go without moving, its menu); an empty spot -> widgets.
    val scroll = rememberScrollState()
    val sorting = rememberGridDrag(vm, scroll)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val drag = remember { Animatable(0f) }
    var width by remember { mutableFloatStateOf(1f) }
    val onSwipe by rememberUpdatedState { s: HomeSwipe, vertical: Boolean ->
        when (s) {
            HomeSwipe.APPS -> if (vertical) goUp(Screen.Drawer) else go(Screen.Drawer)
            HomeSwipe.SETTINGS -> go(Screen.Settings)
            HomeSwipe.NOTIFICATIONS -> Apps.expandNotifications(ctx)
        }
    }
    CompositionLocalProvider(LocalGridDrag provides sorting) {
    var menu by remember { mutableStateOf<String?>(null) }
    val edit by rememberUpdatedState { key: String? -> if (key == null) go(Screen.Widgets) else menu = key }
    menu?.let { ItemMenu(vm, it, openWidgets = { go(Screen.Widgets) }) { menu = null } }
    Box(
        Modifier.fillMaxSize().dragArea(sorting).onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                val distance = with(density) { 80.dp.toPx() }
                val edge = with(density) { 32.dp.toPx() }
                val fling = with(density) { 600.dp.toPx() }  // per second
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val atTop = scroll.value == 0
                    val atBottom = scroll.value >= scroll.maxValue
                    val canSide = down.position.x > edge && down.position.x < size.width - edge
                    val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                    var last = down.position
                    var sideways = false   // this touch is a side swipe and is ours
                    var other = false      // this touch is a scroll, tap or hold: leave it alone
                    var multi = false
                    var held = false       // held still long enough: moving an app or widget
                    var heldKey: String? = null
                    try {
                    while (true) {
                        val undecided = !sideways && !other && !multi && !held
                        val event = if (!undecided) awaitPointerEvent(PointerEventPass.Initial) else {
                            val left = viewConfiguration.longPressTimeoutMillis - (SystemClock.uptimeMillis() - down.uptimeMillis)
                            withTimeoutOrNull(left.coerceAtLeast(1)) { awaitPointerEvent(PointerEventPass.Initial) }
                        }
                        if (event == null) {
                            if (sorting.hasOwnHold(down.position)) { other = true; continue }
                            held = true
                            heldKey = sorting.itemAt(down.position)?.also { sorting.lift(it, down.position) }
                            continue
                        }
                        if (event.changes.size > 1) multi = true
                        val c = event.changes.firstOrNull { it.id == down.id } ?: break
                        last = c.position
                        tracker.addPosition(c.uptimeMillis, c.position)
                        val dx = last.x - down.position.x
                        val dy = last.y - down.position.y
                        if (held) {
                            c.consume() // so letting go doesn't also tap the widget
                            sorting.follow(c.position)
                        } else if (!sideways && !other && !multi) {
                            if (canSide && abs(dx) > slop && abs(dx) > abs(dy) * 1.5f) sideways = true
                            else if (abs(dy) > slop || abs(dx) > slop) other = true
                        }
                        if (sideways) {
                            // Taking the movement cancels the tap / hold of whatever is underneath.
                            c.consume()
                            scope.launch { drag.snapTo(dx) }
                        }
                        if (!c.pressed) break
                    }
                    } finally {
                        sorting.drop()
                    }
                    val dx = last.x - down.position.x
                    val dy = last.y - down.position.y
                    if (held) {
                        if (abs(dx) < slop * 2 && abs(dy) < slop * 2) edit(heldKey)
                    } else if (sideways) {
                        val target = if (multi) null else sideSwipe(dx, tracker.calculateVelocity().x, distance, fling)
                        scope.launch {
                            if (target == null) {
                                drag.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow))
                            } else {
                                val out = if (target == HomeSwipe.APPS) -size.width.toFloat() else size.width.toFloat()
                                drag.animateTo(out, tween(140))
                                onSwipe(target, false)
                                drag.snapTo(0f)
                            }
                        }
                    } else if (!multi) {
                        homeSwipe(
                            dx = dx, dy = dy, startX = down.position.x, width = size.width.toFloat(),
                            atTop = atTop, atBottom = atBottom, distance = distance, edge = edge,
                        )?.takeIf { it != HomeSwipe.SETTINGS && (it == HomeSwipe.NOTIFICATIONS || abs(dy) > abs(dx)) }
                            ?.let { onSwipe(it, true) }
                    }
                }
            }
    ) {
    // Hints that fade in at the side the page is heading to.
    val pull = (abs(drag.value) / (width * 0.35f)).coerceIn(0f, 1f)
    if (drag.value < 0f) SwipeHint("apps ›", pull, Modifier.align(Alignment.CenterEnd).padding(end = 28.dp))
    if (drag.value > 0f) SwipeHint("‹ settings", pull, Modifier.align(Alignment.CenterStart).padding(start = 28.dp))
    Column(
        Modifier.fillMaxSize()
            .graphicsLayer {
                translationX = drag.value
                alpha = 1f - 0.7f * (abs(drag.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            },
    ) {
        Column(
            Modifier.weight(1f)
                // Double-tap an empty spot to lock the phone (needs Shizuku; see Settings).
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { vm.lockScreen() })
                }
                .verticalScroll(scroll)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val apps = vm.favoriteApps.associateBy { appKey(it.packageName) }
            HomeGrid(vm, sorting, homeKeys(vm.layout, apps.keys.toList()), names = vm.iconMode == "off") { key ->
                val app = apps[key]
                if (app != null) HomeApp(vm, app)
                else when (key) {
                    W_CLOCK -> ClockWidget(vm)
                    W_SEARCH -> SearchWidget()
                    W_SPOTIFY -> SpotifyWidget(vm)
                    W_ALBUM -> AlbumWidget(vm)
                    W_FOCUS -> FocusWidget(vm) { go(Screen.Focus) }
                    W_TODO -> TodoWidget(vm)
                    else -> FruitCard {
                        when (key) {
                            W_STATUS -> ResourceWidget(vm.tick, openTasks)
                            W_CALENDAR -> CalendarWidget(vm)
                            W_FOCUS_STATS -> FocusStatsWidget(vm)
                            W_HABITS -> HabitsWidget(vm)
                            W_NOTE -> NoteWidget(vm)
                            W_COUNTDOWN -> CountdownWidget(vm)
                            W_PROGRESS -> DayProgressWidget(vm)
                            W_WORLD -> WorldClockWidget(vm)
                            W_ALARM -> NextAlarmWidget(vm)
                            W_USAGE -> UsageWidget(vm)
                        }
                    }
                }
            }
            Row(Modifier.padding(horizontal = 24.dp)) { Pill("+ widgets", selected = false) { go(Screen.Widgets) } }
        }
        vm.undo?.let { u ->
            LaunchedEffect(u) { delay(4000); vm.dismissUndo() }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).clip(RoundedCornerShape(24.dp))
                    .background(Ink).padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "deleted \u201c${u.todo.text}\u201d", color = Ground, fontSize = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Text("undo", color = Ground, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { vm.undoDelete() }.padding(start = 16.dp, top = 13.dp, bottom = 13.dp))
            }
        }
        // Where the side swipes go; also tappable.
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            EdgeLink("settings", left = true) { go(Screen.Settings) }
            EdgeLink("apps", left = false) { go(Screen.Drawer) }
        }
    }
    }
    }
}

/** "apps ›" / "‹ settings": shows where a side swipe on home is going. */
@Composable
private fun SwipeHint(text: String, amount: Float, modifier: Modifier) {
    Text(text, color = Ink, fontSize = 20.sp, fontWeight = HeadWeight, modifier = modifier.graphicsLayer { alpha = amount })
}

@Composable
private fun EdgeLink(text: String, left: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.heightIn(min = 48.dp).clickable(onClick = onClick).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (left) GlyphIcon(Glyphs.Left, Dim, 16.dp, 2.6f)
        Text(text, color = Dim, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        if (!left) GlyphIcon(Glyphs.Right, Dim, 16.dp, 2.6f)
    }
}

// ---------- Clock ----------

/** Hours over minutes next to the cut fruit, which runs off the right edge of the screen. */
@Composable
private fun ClockWidget(vm: FruityViewModel) {
    val ctx = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(vm.tick) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000 + 50) // wake right after the minute changes
        }
    }
    fun text(pattern: String) = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
    val hour = text(if (DateFormat.is24HourFormat(ctx)) "HH" else "h")
    val minute = text("mm")
    val fruit = LocalFruit.current.key
    // Each fruit is placed by hand so it clears the digits: size, distance past the right edge, top.
    val (size, past, top) = when (fruit) {
        Strawberry.key -> Triple(262.dp, 60.dp, 10.dp)
        Papaya.key -> Triple(290.dp, 58.dp, (-12).dp)
        else -> Triple(256.dp, 62.dp, 12.dp)
    }

    Box(Modifier.fillMaxWidth().height(282.dp)) {
        // requiredSize centers in the space it's given, so give it a box of its own size first.
        Box(Modifier.align(Alignment.TopEnd).offset(x = past, y = top)) { FruitArt(fruit, Modifier.requiredSize(size)) }
        Column(Modifier.padding(start = 24.dp, top = 14.dp)) {
            Column(
                Modifier.clickable { Apps.start(ctx, Intent(AlarmClock.ACTION_SHOW_ALARMS)) }
                    .clearAndSetSemantics { contentDescription = "$hour:$minute, open alarms" },
            ) {
                ClockDigits(hour)
                ClockDigits(minute)
            }
            Text(
                (text("EEEE,") + "\n" + text("d MMMM")).lowercase(Locale.getDefault()),
                color = Ink, fontSize = 17.sp, lineHeight = 22.sp,
                modifier = Modifier.padding(top = 8.dp).clickable {
                    val uri = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
                        .appendPath(System.currentTimeMillis().toString()).build()
                    Apps.start(ctx, Intent(Intent.ACTION_VIEW, uri))
                },
            )
        }
    }
}

/** Two big digits in a fixed 98 dp row. Sized in dp, so a large system font can't push them into the fruit. */
@Composable
private fun ClockDigits(text: String) {
    val density = LocalDensity.current
    Box(Modifier.height(98.dp), contentAlignment = Alignment.CenterStart) {
        Text(
            text, color = Ink, fontWeight = LocalFruitFont.current.clock, maxLines = 1, softWrap = false,
            style = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false)),
            fontSize = with(density) { 124.dp.toSp() }, letterSpacing = with(density) { (-5).dp.toSp() },
            modifier = Modifier.wrapContentHeight(unbounded = true),
        )
    }
}

// ---------- Resources ----------

@Composable
private fun ResourceWidget(tick: Int, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    var r by remember { mutableStateOf<Resources?>(null) }
    LaunchedEffect(tick) {
        while (true) {
            r = Device.resources(ctx)
            delay(10_000)
        }
    }
    val res = r ?: return
    Column(Modifier.fillMaxWidth().clickable(onClick = onOpen), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Label("resources")
        val battery = buildString {
            append("${res.batteryPct}%")
            res.tempC?.let { append(" · ${it.toInt()}°c") }
            if (res.charging) append(" · charging")
        }
        Meter("battery", battery, res.batteryPct / 100f)
        Meter("ram", "${gb(res.mem.used)} / ${gb(res.mem.total)} gb", res.mem.used.toFloat() / res.mem.total)
        Meter("storage", "${gb(res.storageUsed)} / ${gb(res.storageTotal)} gb",
            res.storageUsed.toFloat() / res.storageTotal.coerceAtLeast(1))
        res.cpuMhz?.let {
            Row(Modifier.fillMaxWidth()) {
                Text("cpu", color = Ink, fontSize = 15.sp)
                Spacer(Modifier.weight(1f))
                Text("${ghz(it)} ghz", color = Dim, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun Meter(name: String, value: String, fraction: Float) {
    Column {
        Row(Modifier.fillMaxWidth()) {
            Text(name, color = Ink, fontSize = 15.sp)
            Spacer(Modifier.weight(1f))
            Text(value, color = Dim, fontSize = 15.sp)
        }
        Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).background(Track, RoundedCornerShape(50))) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0.01f, 1f)).height(4.dp).background(Accent, RoundedCornerShape(50)))
        }
    }
}

// ---------- Apps on home ----------

/** One app on the grid: icon and name, or only its name when icons are off. */
@Composable
private fun HomeApp(vm: FruityViewModel, app: AppEntry) {
    val ctx = LocalContext.current
    if (vm.iconMode == "off") {
        Text(app.label, color = Ink, fontSize = 20.sp, fontWeight = HeadWeight, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clickable { vm.open(ctx, app) }.padding(horizontal = 7.dp, vertical = 10.dp))
        return
    }
    Column(Modifier.clickable { vm.open(ctx, app) }, horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon(app, vm.iconMode, 50.dp)
        Text(app.label, color = Ink, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp, start = 2.dp, end = 2.dp))
    }
}

// ---------- Focus timer ----------

/** Focus card: time, start / stop and one seed per minute. Tapping it while it runs opens the focus page. */
@Composable
private fun FocusWidget(vm: FruityViewModel, openFocus: () -> Unit) {
    val f = rememberFocus(vm)
    val start = rememberStartFocus(vm, openFocus)
    FruitCard(Modifier.clickable(enabled = f.running, onClick = openFocus)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                f.time, color = Ink, fontSize = 38.sp, fontWeight = HeadWeight, letterSpacing = (-1).sp,
                modifier = Modifier.clickable(enabled = !f.running && !f.done) { vm.cycleMinutes() },
            )
            Text(if (f.done) "take a break" else "focus", color = Dim, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 10.dp))
            Spacer(Modifier.weight(1f))
            when {
                f.running -> Pill("stop") { vm.stopTimer() }
                f.done -> Pill("ok") { vm.stopTimer() }
                else -> Pill("start", onClick = start)
            }
        }
        SeedRow(f.total, f.left, Modifier.padding(top = 8.dp))
    }
}

// ---------- To-do ----------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoWidget(vm: FruityViewModel) {
    var input by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Label("to do")
            Spacer(Modifier.weight(1f))
            if (vm.todos.any { it.done }) {
                Text("clear done", color = Dim, fontSize = 14.sp, modifier = Modifier.clickable { vm.clearDone() })
            }
        }
        vm.todos.forEach { t ->
            Row(
                Modifier.fillMaxWidth().ownHold()
                    .combinedClickable(onClick = { vm.toggleTodo(t.id) }, onLongClick = { vm.deleteTodo(t.id) })
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckTile(t.done)
                Spacer(Modifier.width(14.dp))
                Text(
                    t.text, fontSize = 17.sp,
                    color = if (t.done) Dim else Ink,
                    textDecoration = if (t.done) TextDecoration.LineThrough else null,
                    modifier = Modifier.weight(1f),
                )
                if (vm.todoCalendar != 0L && t.day > vm.todayDay && !t.done) { // moved to a later day in the calendar
                    val day = java.time.LocalDate.ofEpochDay(t.day).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM"))
                    Text(day.lowercase(), color = Dim, fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
        BasicTextField(
            value = input,
            onValueChange = { input = it.take(com.kuroneko.fruitylauncher.MAX_TODO_LENGTH) },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(color = Ink, fontSize = 17.sp),
            cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = {
                if (input.isNotBlank()) { vm.addTodo(input); input = "" }
            }),
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            decorationBox = { inner ->
                Box {
                    if (input.isEmpty()) Text("+ add a task", color = Dim, fontSize = 17.sp)
                    inner()
                }
            },
        )
        if (vm.todos.isNotEmpty()) Text("tap to check · hold to delete", color = Dim, fontSize = 13.sp)
    }
}

// ---------- Screen time ----------

@Composable
private fun UsageWidget(vm: FruityViewModel) {
    val ctx = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Label("screen time today")
        val items = vm.today
        if (items == null) {
            Text(
                "tap to allow usage access", color = Dim, fontSize = 15.sp,
                modifier = Modifier.clickable { Apps.start(ctx, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
            )
        } else {
            val total = items.sumOf { it.foregroundMs }
            Text(duration(total), color = Ink, fontSize = 32.sp, fontWeight = HeadWeight)
            if (vm.goalMinutes > 0) {
                val over = overGoalMs(total, vm.goalMinutes)
                Meter(
                    "goal ${goalLabel(vm.goalMinutes)}",
                    if (over > 0) "over by ${duration(over)}" else "${duration(vm.goalMinutes * 60_000L - total)} left",
                    total.toFloat() / (vm.goalMinutes * 60_000L),
                )
            }
            val top = items.take(3)
            val max = (top.firstOrNull()?.foregroundMs ?: 1L).coerceAtLeast(1L)
            top.forEach { u -> Meter(u.label, duration(u.foregroundMs), u.foregroundMs.toFloat() / max) }
        }
    }
}

/** Small fruit-shaped checkbox used by to-dos and habits. */
@Composable
fun CheckTile(done: Boolean) {
    val shape = LocalFruit.current.shape
    Box(
        Modifier.size(22.dp).border(2.dp, Accent, shape).background(if (done) Accent else Color.Transparent, shape),
        contentAlignment = Alignment.Center,
    ) { if (done) GlyphIcon(Glyphs.Check, Panel, 13.dp, 4f) }
}
