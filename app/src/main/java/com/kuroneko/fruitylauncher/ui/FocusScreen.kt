package com.kuroneko.fruitylauncher.ui

import androidx.activity.result.PickVisualMediaRequest
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.Album
import com.kuroneko.fruitylauncher.FOCUS_MINUTES
import com.kuroneko.fruitylauncher.FruityViewModel
import com.kuroneko.fruitylauncher.mmss
import com.kuroneko.fruitylauncher.seedsLeft
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** What the focus timer shows right now. */
class FocusNow(val running: Boolean, val done: Boolean, val time: String, val total: Int, val left: Int)

/** Follows the timer, ticking once a second only while a session is running. */
@Composable
fun rememberFocus(vm: FruityViewModel): FocusNow {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(vm.timerEnd, vm.tick) {
        now = System.currentTimeMillis()
        while (vm.timerEnd > now) {
            delay(1000 - (vm.timerEnd - now) % 1000)
            now = System.currentTimeMillis()
        }
    }
    val running = vm.timerEnd > now
    val done = vm.timerEnd in 1..now
    val total = if (running || done) vm.timerLength else vm.timerMinutes
    val leftMs = if (running) vm.timerEnd - now else if (done) 0L else total * 60_000L
    return FocusNow(running, done, if (done) "done" else mmss(leftMs.coerceAtMost(total * 60_000L)), total, seedsLeft(leftMs, total))
}

/** Starts a session and then calls [started]; asks for notifications first if that's still needed. */
@Composable
fun rememberStartFocus(vm: FruityViewModel, started: () -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.startTimer() // start either way; without permission there is just no notification
        started()
    }
    return {
        if (needsNotifications(ctx)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        else { vm.startTimer(); started() }
    }
}

private fun needsNotifications(ctx: Context) = Build.VERSION.SDK_INT >= 33 &&
    ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/** Opens Android's folder picker for the photo album widget. */
@Composable
fun rememberAlbumPicker(vm: FruityViewModel): () -> Unit {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) vm.pickAlbum(uri)
    }
    return { pick.launch(Album.START) }
}

/** Opens Android's photo picker to choose slideshow pictures, from any album. */
@Composable
fun rememberPicturePicker(vm: FruityViewModel): () -> Unit {
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { vm.addPictures(it) }
    return { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

@Composable
fun FocusScreen(vm: FruityViewModel, back: () -> Unit) {
    val ctx = LocalContext.current
    val f = rememberFocus(vm)
    val start = rememberStartFocus(vm) {}
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        PageHeader("focus", back)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.widthIn(max = 340.dp).fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
                SeedRing(f.total, f.left, Modifier.fillMaxSize())
                FruitArt(LocalFruit.current.key, Modifier.fillMaxSize(0.6f))
            }
            Text(f.time, color = Ink, fontSize = 88.sp, lineHeight = 92.sp, fontWeight = LocalFruitFont.current.clock,
                letterSpacing = (-4).sp, maxLines = 1, modifier = Modifier.padding(top = 20.dp))
            Text(
                when {
                    f.running -> "${f.left} ${if (f.left == 1) "seed" else "seeds"} left, ends at " + SimpleDateFormat(
                        if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm", Locale.getDefault(),
                    ).format(Date(vm.timerEnd))
                    f.done -> "take a short break"
                    else -> "one seed for each minute"
                },
                color = Ink, fontSize = 18.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
            )
            if (f.running && vm.distracting.isNotEmpty()) {
                Text("distracting apps will ask first", color = Dim, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        if (!f.running && !f.done) {
            Segments(FOCUS_MINUTES.map { "$it min" }, "${vm.timerMinutes} min", { choice ->
                FOCUS_MINUTES.firstOrNull { "$it min" == choice }?.let { vm.updateMinutes(it) }
            }, Modifier.padding(bottom = 4.dp))
        }
        BigButton(
            if (f.running) "stop" else if (f.done) "ok" else "start",
            Modifier.padding(top = 8.dp, bottom = 16.dp),
        ) { if (f.running || f.done) { vm.stopTimer(); back() } else start() }
    }
}
