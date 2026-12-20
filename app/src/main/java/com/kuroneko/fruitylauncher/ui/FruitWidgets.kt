package com.kuroneko.fruitylauncher.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Arrangement
import com.kuroneko.fruitylauncher.Screen
import com.kuroneko.fruitylauncher.SpotifyBroadcast
import com.kuroneko.fruitylauncher.Prefs
import com.kuroneko.fruitylauncher.BuildConfig
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.animation.core.tween
import androidx.compose.animation.Crossfade
import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.Album
import com.kuroneko.fruitylauncher.FruityViewModel
import com.kuroneko.fruitylauncher.Google
import com.kuroneko.fruitylauncher.Song
import com.kuroneko.fruitylauncher.Spotify
import com.kuroneko.fruitylauncher.SpotifyWatcher
import kotlinx.coroutines.delay

// ---------- Google search ----------

@Composable
fun SearchWidget() {
    val ctx = LocalContext.current
    val fruit = LocalFruit.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clip(RoundedCornerShape(27.dp)).background(Panel)
            .clickable { Google.search(ctx) }.padding(start = 7.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).background(fruit.tile, fruit.shape), contentAlignment = Alignment.Center) {
            Text("G", color = fruit.onTile, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Text("search Google", color = Dim, fontSize = 18.sp, maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = 12.dp))
        GlyphButton(Glyphs.Mic, "search by voice") { Google.voice(ctx) }
        GlyphButton(Glyphs.Lens, "search with the camera") { Google.lens(ctx) }
    }
}

// ---------- Spotify ----------

@Composable
fun SpotifyWidget(vm: FruityViewModel) {
    val ctx = LocalContext.current
    val installed = remember(vm.tick) { Spotify.installed(ctx) }
    val access = remember(vm.tick) { BuildConfig.SPOTIFY_ACCESS && Spotify.hasAccess(ctx) }
    when {
        !installed -> SpotifyCard("Spotify", "not on this phone yet", { Spotify.install(ctx) }) {
            Pill("get it") { Spotify.install(ctx) }
        }
        !BuildConfig.SPOTIFY_ACCESS -> SpotifyFromBroadcast(vm)
        !access -> SpotifyCard("Spotify", "let KN see what's playing", { Spotify.open(ctx) }) {
            Pill("allow") { Spotify.askAccess(ctx) }
        }
        else -> SpotifyPlayer()
    }
}

@Composable
private fun SpotifyPlayer() {
    val ctx = LocalContext.current
    var song by remember { mutableStateOf<Song?>(null) }
    val watcher = remember { SpotifyWatcher(ctx.applicationContext) { song = it } }
    DisposableEffect(watcher) { watcher.start(); onDispose { watcher.stop() } }
    val s = song
    if (s == null) SpotifyCard("Spotify", "nothing playing", { Spotify.open(ctx) }) { Pill("open") { Spotify.open(ctx) } }
    else SongCard(s, { watcher.previous() }, { watcher.togglePlay() }, { watcher.next() })
}

/** The card for the lite version, fed by Spotify's broadcasts. */
@Composable
private fun SpotifyFromBroadcast(vm: FruityViewModel) {
    val ctx = LocalContext.current
    val s = SpotifyBroadcast.song
    if (s == null) {
        if (remember { Prefs(ctx).spotifyHeard }) {
            SpotifyCard("Spotify", "nothing playing", { Spotify.open(ctx) }) { Pill("open") { Spotify.open(ctx) } }
        } else {
            // Settings explains the switch to turn on in Spotify.
            SpotifyCard("Spotify", "one step left", { Spotify.open(ctx) }) { Pill("set up") { vm.openPage = Screen.Settings } }
        }
    } else SongCard(
        s, { SpotifyBroadcast.press(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
        { SpotifyBroadcast.press(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
        { SpotifyBroadcast.press(ctx, KeyEvent.KEYCODE_MEDIA_NEXT) },
    )
}

@Composable
private fun SongCard(s: Song, onPrevious: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    if (LocalSmall.current) { SongSquare(s, onPrevious, onToggle, onNext); return }
    var progress by remember(s) { mutableStateOf(s.progress()) }
    LaunchedEffect(s) { while (s.playing) { delay(1000); progress = s.progress() } }
    SpotifyCard(s.title, s.artist, { Spotify.open(ctx) }, s, progress) {
        GlyphButton(
            if (s.playing) Glyphs.Pause else Glyphs.Play, if (s.playing) "pause" else "play", filled = true, onClick = onToggle,
        )
        GlyphButton(Glyphs.Next, "next song", onClick = onNext)
    }
}

@Composable
private fun SpotifyCard(
    title: String, line: String, onOpen: () -> Unit, song: Song? = null, progress: Float? = null,
    actions: @Composable () -> Unit,
) {
    if (LocalSmall.current) {
        Column(
            Modifier.clip(RoundedCornerShape(34.dp)).background(Panel).clickable(onClick = onOpen).padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SpotifyMark()
                    Text(title, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                        modifier = Modifier.padding(start = 7.dp))
                }
                Text(line, color = Dim, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 2,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            }
            actions()
        }
        return
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 92.dp).clip(RoundedCornerShape(26.dp)).background(Panel)
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 8.dp, top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val cover = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp)).background(Ink)
            val art = song?.art
            if (art != null) {
                Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = cover)
            } else {
                Box(cover, contentAlignment = Alignment.Center) { FruitArt(LocalFruit.current.key, Modifier.size(50.dp)) }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp)) {
                Text(title, color = Ink, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    SpotifyMark()
                    Text(line, color = Dim, fontSize = 14.sp, lineHeight = 18.sp, maxLines = if (song == null) 3 else 1,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp))
                }
            }
            actions()
        }
        if (progress != null) {
            val track = Track
            val full = Accent
            Canvas(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 86.dp, end = 16.dp).height(14.dp),
            ) {
                val y = 7.dp.toPx()
                val w = 3.dp.toPx()
                val x = size.width * progress
                drawLine(track, Offset(0f, y), Offset(size.width, y), w, StrokeCap.Round)
                drawLine(full, Offset(0f, y), Offset(x, y), w, StrokeCap.Round)
                progressSeed(x, y, full)
            }
        }
    }
}

/** The 2×2 card: the cover fills it when there is one, with the song and buttons on top. */
@Composable
private fun SongSquare(s: Song, onPrevious: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalContext.current
    val art = s.art
    val text = if (art != null) Color.White else Ink
    Box(
        Modifier.clip(RoundedCornerShape(34.dp)).background(Panel).clickable { Spotify.open(ctx) },
        propagateMinConstraints = true,
    ) {
        if (art != null) {
            Image(art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color(0x33000000), 1f to Color(0xD9000000))))
        }
        Column(verticalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.padding(start = 14.dp, top = 12.dp)) {
                if (art == null) FruitArt(LocalFruit.current.key, Modifier.size(38.dp))
            }
            Column {
                Text(s.artist, color = if (art != null) Color(0xFFE6E6E6) else Dim, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp))
                Text(s.title, color = text, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 16.dp))
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 6.dp)) {
                    SquareButton(Glyphs.Previous, "previous song", text, onPrevious)
                    SquareButton(if (s.playing) Glyphs.Pause else Glyphs.Play, if (s.playing) "pause" else "play", text, onToggle,
                        disc = if (art != null) Color.White else Ink, onDisc = if (art != null) Color.Black else Ground)
                    SquareButton(Glyphs.Next, "next song", text, onNext)
                }
            }
        }
    }
}

@Composable
private fun RowScope.SquareButton(
    glyph: Glyph, description: String, color: Color, onClick: () -> Unit, disc: Color? = null, onDisc: Color = color,
) {
    Box(
        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (disc != null) Box(Modifier.size(40.dp).background(disc, LocalFruit.current.shape))
        GlyphIcon(glyph, if (disc != null) onDisc else color, 21.dp)
    }
}

/** Single-color Spotify mark, so it's clear which app the card belongs to. */
@Composable
private fun SpotifyMark() {
    val disc = Dim
    val bars = Panel
    Canvas(Modifier.size(16.dp)) {
        drawCircle(disc)
        val u = size.width / 24f
        listOf(Triple(6f, 18f, 8.6f), Triple(6.8f, 16.8f, 12.4f), Triple(7.5f, 15.4f, 16f)).forEach { (a, b, y) ->
            val p = Path().apply {
                moveTo(a * u, (y + 0.4f) * u)
                quadraticTo((a + b) / 2 * u, (y - 1.6f) * u, b * u, (y + 1.4f) * u)
            }
            drawPath(p, bars, style = Stroke(1.9f * u, cap = StrokeCap.Round))
        }
    }
}

// ---------- Photo album ----------

/** One chunky photo out of the chosen ones. It changes by itself; tap it to open the photo. */
@Composable
fun AlbumWidget(vm: FruityViewModel) {
    val ctx = LocalContext.current
    val album = vm.album
    if (album == null || album.ids.isEmpty()) {
        val pickPictures = rememberPicturePicker(vm)
        if (LocalSmall.current) {
            Column(
                Modifier.clip(RoundedCornerShape(34.dp)).background(Panel).padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("photos", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(if (album == null) "none picked yet" else "none found", color = Dim, fontSize = 14.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
                }
                Pill("pick", onClick = pickPictures)
            }
            return
        }
        FruitCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("photo album", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if (album == null) "pick pictures and they take turns here" else "no photos found in that folder",
                        color = Dim, fontSize = 14.sp, lineHeight = 18.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Pill("pick", onClick = pickPictures)
            }
        }
        return
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(album, vm.albumEvery) { lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { vm.runAlbum(album) } }
    val small = LocalSmall.current
    Crossfade(
        vm.albumPhoto, animationSpec = tween(700), label = "photo",
        modifier = Modifier.fillMaxWidth().then(if (small) Modifier.aspectRatio(1f) else Modifier.aspectRatio(1.65f))
            .clip(RoundedCornerShape(if (small) 34.dp else 40.dp)).background(Panel)
            .clickable(onClickLabel = "open photo") { vm.albumPhoto?.let { Album.open(ctx, it) } },
    ) { photo ->
        if (photo != null) {
            Image(photo.image, contentDescription = "slideshow photo", contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize())
        }
    }
}
