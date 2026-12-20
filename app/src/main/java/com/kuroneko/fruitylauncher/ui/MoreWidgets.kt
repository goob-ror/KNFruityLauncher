package com.kuroneko.fruitylauncher.ui

import androidx.compose.material3.LocalTextStyle
import android.Manifest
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kuroneko.fruitylauncher.AppEntry
import com.kuroneko.fruitylauncher.CalendarEvents
import com.kuroneko.fruitylauncher.Habit
import com.kuroneko.fruitylauncher.MAX_HABITS
import com.kuroneko.fruitylauncher.MAX_HABIT_LENGTH
import com.kuroneko.fruitylauncher.FruityViewModel
import com.kuroneko.fruitylauncher.mmss
import com.kuroneko.fruitylauncher.W_TODO
import com.kuroneko.fruitylauncher.streak
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------- Today's calendar ----------

@Composable
fun CalendarWidget(vm: FruityViewModel) {
    val ctx = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.loadEvents() }
    val fmt = remember(vm.tick) {
        SimpleDateFormat(if (DateFormat.is24HourFormat(ctx)) "HH:mm" else "h:mm", Locale.getDefault())
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("today")
        val linked = if (W_TODO in vm.layout) vm.todos.map { it.eventId }.toSet() else emptySet() // not twice on home
        val events = vm.events?.filter { it.eventId !in linked }
        when {
            events == null -> Text(
                "tap to show calendar events", color = Dim, fontSize = 15.sp,
                modifier = Modifier.clickable { ask.launch(Manifest.permission.READ_CALENDAR) },
            )
            events.isEmpty() -> Text("nothing scheduled", color = Dim, fontSize = 15.sp)
            else -> events.take(5).forEach { e ->
                Row(
                    Modifier.fillMaxWidth().clickable { CalendarEvents.open(ctx, e) }.padding(vertical = 2.dp),
                ) {
                    Text(
                        if (e.allDay) "all day" else fmt.format(Date(e.begin)),
                        color = Dim, fontSize = 15.sp, modifier = Modifier.width(64.dp),
                    )
                    Text(e.title, color = Ink, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (events != null && events.size > 5) Text("+${events.size - 5} more", color = Dim, fontSize = 14.sp)
    }
}

// ---------- Habits ----------

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HabitsWidget(vm: FruityViewModel) {
    var input by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Habit?>(null) }
    val today = vm.todayDay
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Label("habits", Modifier.padding(bottom = 6.dp))
        vm.habits.forEach { h ->
            val done = today in h.days
            Row(
                Modifier.fillMaxWidth().ownHold()
                    .combinedClickable(onClick = { vm.toggleHabitToday(h.id) }, onLongClick = { deleting = h })
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CheckTile(done)
                Spacer(Modifier.width(14.dp))
                Text(h.name, color = Ink, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f))
                // Last 7 days, oldest first.
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 10.dp)) {
                    for (d in today - 6..today) {
                        Box(Modifier.size(5.dp).background(if (d in h.days) Accent else Track, CircleShape))
                    }
                }
                Text("${streak(h.days, today)}d", color = Dim, fontSize = 14.sp, modifier = Modifier.width(36.dp))
            }
        }
        if (vm.habits.size < MAX_HABITS) {
            BasicTextField(
                value = input,
                onValueChange = { input = it.take(MAX_HABIT_LENGTH) },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(color = Ink, fontSize = 17.sp),
                cursorBrush = SolidColor(Ink),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    if (input.isNotBlank()) { vm.addHabit(input); input = "" }
                }),
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                decorationBox = { inner ->
                    Box {
                        if (input.isEmpty()) Text("+ add a habit", color = Dim, fontSize = 17.sp)
                        inner()
                    }
                },
            )
        }
        if (vm.habits.isNotEmpty()) Text("tap when done today · hold to delete", color = Dim, fontSize = 13.sp)
    }

    deleting?.let { h ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = Panel,
            title = { Text("delete habit?", color = Ink) },
            text = { Text("“${h.name}” and its ${streak(h.days, today)}-day streak will be gone.", color = Dim) },
            confirmButton = {
                TextButton(onClick = { vm.deleteHabit(h.id); deleting = null }) { Text("delete", color = Ink) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("cancel", color = Dim) } },
        )
    }
}

// ---------- Quick note ----------

@Composable
fun NoteWidget(vm: FruityViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Label("note")
        BasicTextField(
            value = vm.note,
            onValueChange = { vm.updateNote(it) },
            textStyle = LocalTextStyle.current.copy(color = Ink, fontSize = 16.sp, lineHeight = 22.sp),
            cursorBrush = SolidColor(Ink),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            // Holding written text selects it; an empty note can be picked up anywhere.
            modifier = Modifier.fillMaxWidth().then(if (vm.note.isEmpty()) Modifier else Modifier.ownHold()),
            decorationBox = { inner ->
                Box {
                    if (vm.note.isEmpty()) Text("write something down", color = Dim, fontSize = 16.sp)
                    inner()
                }
            },
        )
    }
}

// ---------- Focus mode ----------

/** Shown when a distracting app is opened during a focus session. */
@Composable
fun FocusBlockDialog(app: AppEntry, timerEnd: Long, onStay: () -> Unit, onOpen: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerEnd) {
        while (timerEnd > now) { delay(1000); now = System.currentTimeMillis() }
    }
    AlertDialog(
        onDismissRequest = onStay,
        containerColor = Panel,
        title = { Text("you're focusing", color = Ink) },
        text = {
            Text(
                "${mmss(timerEnd - now)} left in this session.\n${app.label} is on your distracting list.",
                color = Dim, lineHeight = 22.sp,
            )
        },
        confirmButton = { TextButton(onClick = onStay) { Text("stay focused", color = Ink) } },
        dismissButton = { TextButton(onClick = onOpen) { Text("open anyway", color = Dim) } },
    )
}
