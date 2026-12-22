package com.kuroneko.fruitylauncher

import java.util.Locale

/*
 * Pure logic with no Android dependencies, so it can be unit-tested on the laptop.
 */

// ---------- Screen-time aggregation ----------

const val EV_RESUMED = 1
const val EV_PAUSED = 2

data class UsageEvent(val pkg: String, val type: Int, val time: Long)

data class UsageTotal(val foregroundMs: Long, val lastUsed: Long)

/**
 * Turns resume/pause events into time-on-screen per app between [start] and [end].
 * - An app paused without a resume in the window was already open at [start].
 * - An app still resumed at the end is counted up to [end].
 */
fun aggregateUsage(events: List<UsageEvent>, start: Long, end: Long): Map<String, UsageTotal> {
    val openSince = HashMap<String, Long>()
    val total = HashMap<String, Long>()
    val lastUsed = HashMap<String, Long>()
    val seen = HashSet<String>()

    for (e in events) {
        when (e.type) {
            EV_RESUMED -> {
                openSince[e.pkg] = e.time
                seen += e.pkg
            }
            EV_PAUSED -> {
                val s = openSince.remove(e.pkg) ?: if (e.pkg !in seen) start else null
                if (s != null) total[e.pkg] = (total[e.pkg] ?: 0L) + (e.time - s).coerceAtLeast(0L)
                lastUsed[e.pkg] = e.time
                seen += e.pkg
            }
        }
    }
    openSince.forEach { (pkg, s) ->
        total[pkg] = (total[pkg] ?: 0L) + (end - s).coerceAtLeast(0L)
        lastUsed[pkg] = end
    }
    return (total.keys + lastUsed.keys).associateWith { UsageTotal(total[it] ?: 0L, lastUsed[it] ?: 0L) }
}

// ---------- App drawer A–Z index ----------

/** Letter used in the A–Z bar for a label: A–Z, or '#' for numbers/symbols/other scripts. */
fun indexLetter(label: String): Char {
    val c = label.trimStart().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (c in 'A'..'Z') c else '#'
}

/** The letter whose section contains list row [row] (the last heading at or above it). */
fun letterAtRow(row: Int, headings: Map<Char, Int>): Char? =
    headings.entries.lastOrNull { it.value <= row }?.key ?: headings.keys.firstOrNull()

/** First position of each letter in an already-sorted list of labels. */
fun letterIndex(labels: List<String>): Map<Char, Int> {
    val map = LinkedHashMap<Char, Int>()
    labels.forEachIndexed { i, label -> map.putIfAbsent(indexLetter(label), i) }
    return map
}

// ---------- Validation (used when importing a backup) ----------

private val PACKAGE_RE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
private val COMPONENT_RE = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+/[A-Za-z0-9_.$]+$")

fun isValidPackage(s: String) = s.length <= 255 && PACKAGE_RE.matches(s)
fun isValidAppKey(s: String) = s.length <= 512 && COMPONENT_RE.matches(s)

const val MAX_TODO_LENGTH = 300
const val MAX_LABEL_LENGTH = 40
const val MAX_FAVORITES = 24

// ---------- Formatting ----------

fun gb(bytes: Long) = String.format(Locale.US, "%.1f", bytes / 1_073_741_824.0)

fun duration(ms: Long): String {
    val m = ms / 60_000
    return when {
        m < 1 -> "<1m"
        m < 60 -> "${m}m"
        else -> "${m / 60}h ${m % 60}m"
    }
}

fun mmss(ms: Long): String {
    val s = (ms.coerceAtLeast(0) + 999) / 1000
    return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
}

fun ago(time: Long, now: Long = System.currentTimeMillis()): String {
    val m = (now - time) / 60_000
    return when {
        m < 1 -> "just now"
        m < 60 -> "${m}m ago"
        else -> "${m / 60}h ago"
    }
}

fun ghz(mhz: Int) = String.format(Locale.US, "%.1f", mhz / 1000.0)

// ---------- Habits ----------

const val MAX_HABITS = 8
const val MAX_HABIT_LENGTH = 40
const val MAX_NOTE_LENGTH = 2000

/** Days are counted as epoch days (LocalDate.toEpochDay). */
data class Habit(val id: Long, val name: String, val days: Set<Long>)

/**
 * Current streak: consecutive done days ending today. If today isn't ticked yet the streak
 * still counts up to yesterday, so it doesn't look broken first thing in the morning.
 */
fun streak(days: Set<Long>, today: Long): Int {
    var d = if (today in days) today else today - 1
    var n = 0
    while (d in days) { n++; d-- }
    return n
}

/** Keeps only the last [keep] days (and nothing in the future) so saved data stays small. */
fun pruneDays(days: Set<Long>, today: Long, keep: Int = 400): Set<Long> =
    days.filter { it in (today - keep + 1)..today }.toSet()

// ---------- Calendar ----------

/** Julian day number used by CalendarContract.Instances.CONTENT_BY_DAY_URI. */
fun julianDay(epochDay: Long): Int = (epochDay + 2_440_588L).toInt()

// ---------- Screen-time goal ----------

val GOAL_OPTIONS = listOf(0, 60, 120, 180, 240) // minutes, 0 = off

fun goalLabel(minutes: Int) = if (minutes <= 0) "off" else "${minutes / 60}h"

/** How far past the goal [usedMs] is, or 0 when under it or the goal is off. */
fun overGoalMs(usedMs: Long, goalMinutes: Int): Long =
    if (goalMinutes <= 0) 0L else (usedMs - goalMinutes * 60_000L).coerceAtLeast(0L)

// ---------- Shizuku shell commands ----------
// Commands are passed as argument arrays (no shell parsing) and package names are validated first.

fun forceStopCommand(pkg: String): Array<String>? =
    if (isValidPackage(pkg)) arrayOf("am", "force-stop", pkg) else null

fun disableCommand(pkg: String): Array<String>? =
    if (isValidPackage(pkg)) arrayOf("pm", "disable-user", "--user", "0", pkg) else null

fun enableCommand(pkg: String): Array<String>? =
    if (isValidPackage(pkg)) arrayOf("pm", "enable", pkg) else null

val LOCK_SCREEN_COMMAND = arrayOf("input", "keyevent", "223") // KEYCODE_SLEEP

// ---------- Home widgets: catalog and layout ----------

const val W_CLOCK = "clock"
const val W_STATUS = "status" // resources widget
const val W_FAVORITES = "favorites"
const val W_FOCUS = "focus"
const val W_TODO = "todo"
const val W_USAGE = "usage"
const val W_CALENDAR = "calendar"
const val W_HABITS = "habits"
const val W_NOTE = "note"
const val W_PROGRESS = "progress"
const val W_COUNTDOWN = "countdown"
const val W_WORLD = "worldclock"
const val W_ALARM = "alarm"
const val W_FOCUS_STATS = "focusstats"
const val W_SEARCH = "search"
const val W_SPOTIFY = "spotify"
const val W_ALBUM = "album"

/** A home widget the user can pick. [uses] says what it needs from the phone, in plain words. */
data class WidgetInfo(val key: String, val name: String, val about: String, val uses: String)

val WIDGET_CATALOG = listOf(
    WidgetInfo(W_CLOCK, "clock", "big time and date. tap for alarms or calendar", "nothing extra"),
    WidgetInfo(W_SEARCH, "Google search", "type, speak or use the camera", "opens the Google app"),
    WidgetInfo(W_SPOTIFY, "Spotify", "what's playing, with pause and next", 
        if (BuildConfig.SPOTIFY_ACCESS) "notification access (to see the song)" else "Spotify's own broadcast setting"),
    WidgetInfo(W_ALBUM, "photo album", "one photo that keeps changing", "only the pictures you pick"),
    WidgetInfo(W_STATUS, "resources", "battery, temperature, ram, storage, cpu", "nothing extra"),
    WidgetInfo(W_CALENDAR, "today's calendar", "today's events", "calendar permission (read only)"),
    WidgetInfo(W_FAVORITES, "apps on home", "apps you pin from the app list, each with its own place", "nothing extra"),
    WidgetInfo(W_FOCUS, "focus timer", "15 / 25 / 50 min sessions", "notifications, alarms & reminders"),
    WidgetInfo(W_FOCUS_STATS, "focus stats", "sessions and minutes today, week total, day streak", "nothing extra"),
    WidgetInfo(W_TODO, "to-do list", "add, check off, hold to delete", "nothing extra, or your calendar if you link it"),
    WidgetInfo(W_HABITS, "habits", "daily habits with streaks", "nothing extra"),
    WidgetInfo(W_NOTE, "quick note", "one scratch note", "nothing extra"),
    WidgetInfo(W_COUNTDOWN, "countdown", "days left until a date you pick", "nothing extra"),
    WidgetInfo(W_PROGRESS, "day progress", "how much of today, the week, month and year is gone", "nothing extra"),
    WidgetInfo(W_WORLD, "world clock", "the time in another city", "nothing extra"),
    WidgetInfo(W_ALARM, "next alarm", "your next alarm from the clock app", "nothing extra"),
    WidgetInfo(W_USAGE, "screen time", "today's total and top 3 apps", "usage access"),
)
val WIDGET_KEYS = WIDGET_CATALOG.map { it.key }.toSet()
fun widgetInfo(key: String) = WIDGET_CATALOG.first { it.key == key }

/** What a fresh install shows, top to bottom. */
val DEFAULT_LAYOUT = listOf(
    W_CLOCK, W_SEARCH, W_FAVORITES, W_SPOTIFY, W_ALBUM, W_STATUS, W_CALENDAR,
    W_FOCUS, W_TODO, W_HABITS, W_NOTE, W_USAGE,
)

/** Widgets that can be 2×2: half as wide, and at least as tall as that. */
val SQUARE_WIDGETS = setOf(W_ALBUM, W_SPOTIFY)
/** Widgets that can be small. The ones that aren't 2×2 are 2×1. */
val SMALL_WIDGETS = SQUARE_WIDGETS + setOf(W_ALARM, W_COUNTDOWN, W_WORLD, W_NOTE)

fun smallName(key: String) = if (key in SQUARE_WIDGETS) "2×2" else "2×1"

/** Drops unknown and repeated keys (e.g. from an old or edited backup). */
fun sanitizeLayout(keys: List<String>): List<String> = keys.filter { it in WIDGET_KEYS }.distinct()

/** Moves the item at [index] by [delta] places, clamped to the list. */
fun <T> moveItem(list: List<T>, index: Int, delta: Int): List<T> {
    if (index !in list.indices) return list
    val to = (index + delta).coerceIn(0, list.lastIndex)
    if (to == index) return list
    return list.toMutableList().apply { add(to, removeAt(index)) }
}

// ---------- Day progress ----------

data class Progress(val day: Float, val week: Float, val month: Float, val year: Float)

/** How far through the day / week (Monday start) / month / year [now] is, each 0..1. */
fun progress(now: java.time.LocalDateTime): Progress {
    val secOfDay = now.toLocalTime().toSecondOfDay().toFloat()
    val day = secOfDay / 86_400f
    val week = ((now.dayOfWeek.value - 1) + day) / 7f
    val month = ((now.dayOfMonth - 1) + day) / now.toLocalDate().lengthOfMonth()
    val year = ((now.dayOfYear - 1) + day) / now.toLocalDate().lengthOfYear()
    return Progress(day, week, month, year)
}

// ---------- Countdown ----------

fun countdownText(target: Long, today: Long): String {
    val d = target - today
    return when {
        d == 0L -> "today"
        d == 1L -> "tomorrow"
        d > 1 -> "$d days"
        d == -1L -> "yesterday"
        else -> "${-d} days ago"
    }
}

// ---------- Focus stats ----------

data class FocusStats(val todaySessions: Int, val todayMinutes: Int, val weekMinutes: Int, val streakDays: Int)

/** [log] maps epoch day -> (sessions, minutes) of finished focus sessions. */
fun focusStats(log: Map<Long, Pair<Int, Int>>, today: Long): FocusStats {
    val t = log[today]
    val week = (today - 6..today).sumOf { log[it]?.second ?: 0 }
    return FocusStats(t?.first ?: 0, t?.second ?: 0, week, streak(log.keys, today))
}

// ---------- Look ----------

/** The fruit themes, default first. Colors live in ui/Fruit.kt. */
val FRUITS = listOf("peachy", "strawberry", "papaya", "blueberry")
/** chunky = Gabarito, soft = Fredoka, light = Outfit. */
val FONTS = listOf("chunky", "soft", "light")
val ICON_MODES = listOf("off", "fruit", "color")
/** fruit = the theme's plain color, phone = the system wallpaper, image = a picture you chose. */
val WALLPAPER_MODES = listOf("fruit", "phone", "image")
val DIM_LEVELS = listOf(0, 25, 50, 75, 90)

/**
 * The part of a [srcW] x [srcH] picture that fills a [dstW] x [dstH] screen without stretching:
 * the middle, cut on the sides or top and bottom. Left, top, right, bottom in picture pixels.
 */
fun coverCrop(srcW: Int, srcH: Int, dstW: Int, dstH: Int): List<Int> {
    if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) return listOf(0, 0, srcW.coerceAtLeast(0), srcH.coerceAtLeast(0))
    return if (srcW.toLong() * dstH > srcH.toLong() * dstW) {
        val w = (srcH.toLong() * dstW / dstH).toInt()
        listOf((srcW - w) / 2, 0, (srcW - w) / 2 + w, srcH)
    } else {
        val h = (srcW.toLong() * dstH / dstW).toInt()
        listOf(0, (srcH - h) / 2, srcW, (srcH - h) / 2 + h)
    }
}

/**
 * What the phone's wallpapers should look like for KN's wallpaper setting, as a short key: when it
 * changes, KN paints them again. null for "phone", where KN leaves the phone's wallpaper alone.
 */
fun phoneWallKey(mode: String, look: String, dim: Int, gray: Boolean, pictureStamp: Long): String? = when (mode) {
    "phone" -> null
    "image" -> "image|$look|$dim|$gray|$pictureStamp"
    else -> "plain|$look"
}

/** A square for the fruit on the lock screen: top left corner and side, in px. */
data class FruitSpot(val left: Float, val top: Float, val size: Float)

/** Where the cut fruit goes on a [w] x [h] lock screen, or null for "off". */
fun lockFruitSpot(place: String, w: Float, h: Float): FruitSpot? = when (place) {
    // As on home: large, running off the right edge, in the lower half below the clock.
    "big" -> (w * 1.05f).let { FruitSpot(w - it * 0.72f, h * 0.5f, it) }
    "middle" -> (w * 0.62f).let { FruitSpot((w - it) / 2, h * 0.42f, it) }
    // Low, above the unlock hint, so notifications stay clear of it.
    "small" -> (w * 0.3f).let { FruitSpot((w - it) / 2, h * 0.7f, it) }
    else -> null
}

/**
 * How strongly (0..1) the fruit color covers the wallpaper. Home uses the setting as is; other pages cover
 * 60% of what's left so text stays readable while still following the setting
 * (0% -> 0.6, 50% -> 0.8, 90% -> 0.96).
 */
fun wallDim(percent: Int, home: Boolean): Float {
    val d = percent.coerceIn(0, 100) / 100f
    return if (home) d else d + (1 - d) * 0.6f
}

// ---------- World clock ----------

/** Cities offered by the world clock widget (label, time zone id). */
val WORLD_CITIES = listOf(
    "london" to "Europe/London", "paris" to "Europe/Paris", "berlin" to "Europe/Berlin",
    "moscow" to "Europe/Moscow", "dubai" to "Asia/Dubai", "delhi" to "Asia/Kolkata",
    "bangkok" to "Asia/Bangkok", "jakarta" to "Asia/Jakarta", "bali / makassar" to "Asia/Makassar",
    "singapore" to "Asia/Singapore", "manila" to "Asia/Manila", "hong kong" to "Asia/Hong_Kong",
    "seoul" to "Asia/Seoul", "tokyo" to "Asia/Tokyo", "sydney" to "Australia/Sydney",
    "auckland" to "Pacific/Auckland", "honolulu" to "Pacific/Honolulu", "los angeles" to "America/Los_Angeles",
    "new york" to "America/New_York", "são paulo" to "America/Sao_Paulo", "utc" to "UTC",
)

fun isValidZone(id: String) = try { java.time.ZoneId.of(id); true } catch (e: Exception) { false }

fun cityLabel(zone: String) = WORLD_CITIES.firstOrNull { it.second == zone }?.first ?: zone.substringAfterLast('/').lowercase()

/** "+3h", "-1h 30m" or "same time": how far [zone] is from the phone's own time zone at [instant]. */
fun zoneOffsetText(zone: String, instant: java.time.Instant, local: java.time.ZoneId): String {
    val diff = java.time.ZoneId.of(zone).rules.getOffset(instant).totalSeconds -
        local.rules.getOffset(instant).totalSeconds
    if (diff == 0) return "same time"
    val sign = if (diff > 0) "+" else "-"
    val m = kotlin.math.abs(diff) / 60
    return if (m % 60 == 0) "$sign${m / 60}h" else "$sign${m / 60}h ${m % 60}m"
}

enum class HomeSwipe { APPS, SETTINGS, NOTIFICATIONS }

/**
 * Where a released side swipe on home goes: far enough ([distance]) or flicked fast enough
 * ([fling] px/s, in the same direction it moved), else null and home springs back.
 */
fun sideSwipe(dx: Float, velocityX: Float, distance: Float, fling: Float): HomeSwipe? {
    val goLeft = dx < -distance || (velocityX < -fling && dx < 0)
    val goRight = dx > distance || (velocityX > fling && dx > 0)
    return when {
        goLeft -> HomeSwipe.APPS
        goRight -> HomeSwipe.SETTINGS
        else -> null
    }
}

/**
 * What a finished one-finger swipe on home does, or null. It must travel [distance] and be mostly
 * in one direction. Side swipes must start more than [edge] from the screen sides (the phone's own
 * Back gesture lives there). Up/down only count when the home list was already at the bottom/top,
 * so scrolling a long home page never opens anything by accident.
 */
fun homeSwipe(
    dx: Float, dy: Float, startX: Float, width: Float,
    atTop: Boolean, atBottom: Boolean, distance: Float, edge: Float,
): HomeSwipe? {
    val ax = kotlin.math.abs(dx)
    val ay = kotlin.math.abs(dy)
    return when {
        ax >= distance && ax > ay * 2 && startX > edge && startX < width - edge ->
            if (dx < 0) HomeSwipe.APPS else HomeSwipe.SETTINGS
        ay >= distance && ay > ax * 2 && dy < 0 && atBottom -> HomeSwipe.APPS
        ay >= distance && ay > ax * 2 && dy > 0 && atTop -> HomeSwipe.NOTIFICATIONS
        else -> null
    }
}

// ---------- Focus seeds ----------

val FOCUS_MINUTES = listOf(15, 25, 50)

/** One seed per minute: how many of [total] are left with [msLeft] to go. A started minute keeps its seed. */
fun seedsLeft(msLeft: Long, total: Int): Int =
    ((msLeft.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt().coerceIn(0, total)

// ---------- Spotify ----------

/**
 * Where a song is now. Players only report the position when something changes ([reportedAt], in
 * elapsed real time), so while it plays the time since then is added.
 */
fun songPosition(reported: Long, reportedAt: Long, now: Long, speed: Float, playing: Boolean, length: Long): Long {
    val moved = if (playing) ((now - reportedAt).coerceAtLeast(0L) * speed).toLong() else 0L
    val p = (reported + moved).coerceAtLeast(0L)
    return if (length > 0) p.coerceAtMost(length) else p
}

/** Spotify's documentation says seconds, but the app sends milliseconds. No song is 10 000 s or 10 s long. */
fun songLengthMs(sent: Int): Long = if (sent in 1..9_999) sent * 1000L else sent.coerceAtLeast(0).toLong()

// ---------- Photo album ----------

/** How long each photo stays, in seconds. */
val ALBUM_EVERY = listOf(30, 300, 3_600, 86_400)

fun everyLabel(seconds: Int) = when {
    seconds < 60 -> "$seconds s"
    seconds < 3_600 -> "${seconds / 60} min"
    seconds < 86_400 -> "${seconds / 3_600} hour"
    else -> "${seconds / 86_400} day"
}

/**
 * The photo for time slot [slot]. Photos come in a mixed order, and each is shown once before any
 * comes back; every round is mixed differently. [ids] must be in a steady (sorted) order.
 */
fun photoAt(ids: List<String>, slot: Long): String? {
    if (ids.isEmpty()) return null
    fun round(n: Long) = ids.shuffled(kotlin.random.Random(n))
    val n = Math.floorDiv(slot, ids.size.toLong())
    val mixed = round(n).toMutableList()
    // Don't start a round with the photo that just ended the last one. (With two photos the last
    // one could have been swapped itself, so those simply alternate.)
    if (ids.size == 2) return ids[Math.floorMod(slot, 2L).toInt()]
    if (ids.size > 2 && mixed[0] == round(n - 1).last()) java.util.Collections.swap(mixed, 0, 1)
    return mixed[Math.floorMod(slot, ids.size.toLong()).toInt()]
}

// ---------- To-dos in the calendar ----------

const val DAY_MS = 86_400_000L
private const val DONE_MARK = "\u2713 "

/** A to-do's entry as it is in the calendar now. */
data class TodoEntry(val title: String, val day: Long, val allDay: Boolean)

/** What to do after comparing: the updated [todo], and the [title] or [day] to write, if any. */
data class TodoStep(val todo: Todo, val title: String?, val day: Long?)

/** Done to-dos get a check mark in front, in both directions. */
fun eventTitle(t: Todo) = (if (t.done) DONE_MARK else "") + t.text

/**
 * Compares a linked to-do with its calendar entry. A change in KN goes to the calendar; otherwise a
 * change in the calendar comes to KN. Open to-dos from earlier days move along to [today].
 */
fun reconcile(t: Todo, entry: TodoEntry, today: Long): TodoStep {
    val mine = eventTitle(t)
    val text = entry.title.removePrefix(DONE_MARK.trim()).trim().take(MAX_TODO_LENGTH)
    var todo = t
    var title: String? = null
    if (mine != t.synced) {
        if (mine != entry.title) title = mine
        todo = t.copy(synced = mine)
    } else if (entry.title != t.synced && text.isNotEmpty()) {
        todo = t.copy(text = text, done = entry.title.startsWith(DONE_MARK.trim()))
        todo = todo.copy(synced = eventTitle(todo))
    }
    val move = if (!todo.done && entry.allDay && entry.day < today) today else null
    return TodoStep(todo.copy(day = move ?: entry.day), title, move)
}

// ---------- Fruit icons ----------

/**
 * Finds the symbol in an app icon: pixels like the icon's main color become see-through, pixels
 * that differ become solid, so it can be tinted like a themed icon. [px] is ARGB; the result is
 * white with the new alpha. Returns null when nothing stands out or the icon is mostly empty.
 */
fun iconGlyph(px: IntArray): IntArray? {
    val counts = HashMap<Int, Int>()
    var solid = 0
    for (p in px) if (p ushr 24 > 200) {
        solid++
        counts.merge(p shr 4 and 0x0F0F0F, 1, Int::plus) // 16 steps per channel
    }
    if (solid < px.size * 0.5f) return null
    val main = counts.maxByOrNull { it.value }?.key ?: return null
    fun far(p: Int): Float {
        var sum = 0f
        for (shift in intArrayOf(16, 8, 0)) {
            val d = (p shr shift and 255) - ((main shr shift and 15) * 16 + 8)
            sum += d * d.toFloat()
        }
        return kotlin.math.sqrt(sum)
    }
    val strength = FloatArray(px.size) { if (px[it] ushr 24 > 200) far(px[it]) else 0f }
    // Measure against strong pixels, not the single strongest one.
    val strong = strength.sortedArray()[(px.size * 0.97f).toInt().coerceAtMost(px.size - 1)]
    if (strong < 40f) return null
    return IntArray(px.size) {
        // Faint differences (gradients, soft shadows) drop out, then it ramps up quickly.
        val a = ((strength[it] / strong - 0.3f) / 0.35f).coerceIn(0f, 1f)
        ((a * 255).toInt() shl 24) or 0xFFFFFF
    }
}

/**
 * How much to enlarge a symbol drawn in a [size] x [size] picture ([alpha] is each pixel's opacity):
 * 1 when its longest side already fills 35% of it, otherwise enough to reach about half.
 */
fun glyphZoom(alpha: (Int) -> Int, size: Int): Float {
    var left = size; var top = size; var right = -1; var bottom = -1
    for (y in 0 until size) for (x in 0 until size) if (alpha(y * size + x) > 100) {
        if (x < left) left = x
        if (x > right) right = x
        if (y < top) top = y
        if (y > bottom) bottom = y
    }
    if (right < 0) return 1f
    val longest = maxOf(right - left, bottom - top) + 1
    return if (longest >= size * 0.35f) 1f else (size * 0.5f / longest).coerceAtMost(5f)
}
