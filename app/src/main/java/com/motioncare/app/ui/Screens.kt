package com.motioncare.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motioncare.app.data.settings.AppState
import com.motioncare.app.ui.theme.Danger
import com.motioncare.app.ui.theme.Success
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private fun fmt(sec: Long) = "%d:%02d".format(sec / 60, sec % 60)

@Composable
private fun Page(content: @Composable () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(PaddingValues(20.dp)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun MCard(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() } }
}

@Composable
private fun Muted(t: String) = Text(t, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)

@Composable
fun OnboardingScreen(vm: MainViewModel) {
    val enabled by vm.accessibilityEnabled.collectAsStateWithLifecycle()
    Page {
        Spacer(Modifier.height(32.dp))
        Text("MOTION CARE", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("Break the Scroll. Reclaim Your Time.", fontSize = 16.sp)
        MCard {
            Text("What it does", fontWeight = FontWeight.SemiBold)
            Muted("Detects short-video feeds (YouTube Shorts in this version) and interrupts them with a warning or a block. The rest of the app, like normal videos and search, is left alone. If detection is uncertain, nothing is blocked.")
        }
        MCard {
            Text("What it can see", fontWeight = FontWeight.SemiBold)
            Muted("Using Android's Accessibility service it reads only screen-structure labels (view IDs and selected tab names) of supported apps. It never reads messages, passwords or typed text, takes no screenshots, and nothing leaves your phone.")
        }
        MCard {
            Text("Why permission is needed", fontWeight = FontWeight.SemiBold)
            Muted("Only the Accessibility permission is required. You turn it on yourself in Android Settings. On Android 13+, if the toggle is greyed out for a sideloaded app: App info > ⋮ menu > Allow restricted settings.")
            Text(
                if (enabled) "Status: enabled" else "Status: not enabled",
                color = if (enabled) Success else Danger, fontWeight = FontWeight.SemiBold,
            )
            Button(onClick = vm::openAccessibilitySettings, Modifier.fillMaxWidth()) { Text("Open Accessibility Settings") }
        }
        OutlinedButton(onClick = vm::finishOnboarding, Modifier.fillMaxWidth()) {
            Text(if (enabled) "Continue" else "Continue without protection for now")
        }
    }
}

@Composable
fun DashboardScreen(vm: MainViewModel, s: AppState) {
    val enabled by vm.accessibilityEnabled.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val allowance = s.config.dailyAllowanceMin * 60L
    val used = today.feedSeconds
    val remaining = (allowance - used).coerceAtLeast(0)
    val focusLeft = ((s.focusEndMs - now) / 1000).coerceAtLeast(0)

    Page {
        Text("MOTION CARE", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        MCard {
            Text("Protection", fontWeight = FontWeight.SemiBold)
            Text(
                if (enabled && s.youtubeEnabled) "Active" else "Not active",
                color = if (enabled && s.youtubeEnabled) Success else Danger,
                fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
            if (!enabled) {
                Muted("The Accessibility service is off, so nothing can be detected.")
                Button(onClick = vm::openAccessibilitySettings) { Text("Enable in Settings") }
            } else if (!s.youtubeEnabled) {
                Muted("YouTube Shorts protection is turned off in Settings.")
            }
            if (s.config.strictMode) Text("Strict Mode is ON", color = Danger)
        }
        MCard {
            Text("Today's short-video time (confirmed)", fontWeight = FontWeight.SemiBold)
            Text("${fmt(used)} of ${s.config.dailyAllowanceMin} min", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { (used.toFloat() / allowance).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
                color = if (used >= allowance) Danger else MaterialTheme.colorScheme.primary,
            )
            Muted("Remaining: ${fmt(remaining)}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f)) { MCard { Muted("Blocked attempts"); Text("${today.blockedAttempts}", fontSize = 24.sp, fontWeight = FontWeight.Bold) } }
            Column(Modifier.weight(1f)) {
                MCard {
                    Muted("Focus session")
                    Text(if (focusLeft > 0) fmt(focusLeft) else "Off", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (focusLeft == 0L) {
            Button(onClick = { vm.startFocus(60) }, Modifier.fillMaxWidth()) { Text("Quick start: 60-minute focus") }
        }
    }
}

@Composable
fun FocusScreen(vm: MainViewModel, s: AppState) {
    val now by vm.now.collectAsStateWithLifecycle()
    val history by vm.focusHistory.collectAsStateWithLifecycle()
    var custom by remember { mutableStateOf("") }
    val leftMs = (s.focusEndMs - now).coerceAtLeast(0)
    val active = leftMs > 0
    val zone = ZoneId.systemDefault()
    val fmtTime = DateTimeFormatter.ofPattern("MMM d, HH:mm")

    Page {
        Text("Focus", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        if (active) {
            val total = (s.focusEndMs - s.focusStartMs).coerceAtLeast(1)
            MCard {
                Text("Session in progress", fontWeight = FontWeight.SemiBold)
                Text(fmt(leftMs / 1000), fontSize = 40.sp, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { (1f - leftMs.toFloat() / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Muted("Short-video feeds are blocked until it ends. You can always end it here.")
                OutlinedButton(onClick = vm::endFocus, Modifier.fillMaxWidth()) { Text("End session") }
            }
        } else {
            MCard {
                Text("Start a session", fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(25, 45, 60, 90).forEach { m ->
                        OutlinedButton(onClick = { vm.startFocus(m) }, Modifier.weight(1f), contentPadding = PaddingValues(0.dp)) { Text("$m m") }
                    }
                }
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it.filter(Char::isDigit).take(3) },
                    label = { Text("Custom minutes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { custom.toIntOrNull()?.takeIf { it in 1..600 }?.let { vm.startFocus(it); custom = "" } },
                    enabled = custom.toIntOrNull()?.let { it in 1..600 } == true,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Start custom session") }
            }
        }
        MCard {
            Text("History", fontWeight = FontWeight.SemiBold)
            if (history.isEmpty()) Muted("No sessions yet.")
            history.forEach { h ->
                val endMs = h.startMs + h.plannedMinutes * 60_000L
                val status = when {
                    h.endedEarlyAt != null -> "Ended early"
                    endMs <= now -> "Completed"
                    else -> "In progress"
                }
                Muted("${fmtTime.format(Instant.ofEpochMilli(h.startMs).atZone(zone))} · ${h.plannedMinutes} min · $status")
            }
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Int, range: IntRange, unit: String, onChange: (Int) -> Unit) {
    var v by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Text("$label: ${v.roundToInt()} $unit")
    Slider(
        value = v,
        onValueChange = { v = it },
        onValueChangeFinished = { onChange(v.roundToInt()) },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = (range.last - range.first - 1).coerceAtLeast(0),
    )
}

@Composable
fun SettingsScreen(vm: MainViewModel, s: AppState) {
    var confirmStrict by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val c = s.config

    Page {
        Text("Settings", fontSize = 24.sp, fontWeight = FontWeight.Bold)
        MCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("YouTube Shorts protection", fontWeight = FontWeight.SemiBold)
                    Muted("Detector v0.1.0 (unverified, see README)")
                }
                Switch(checked = s.youtubeEnabled, onCheckedChange = vm::setYoutube)
            }
        }
        MCard {
            Text("Limits", fontWeight = FontWeight.SemiBold)
            SettingSlider("Daily allowance", c.dailyAllowanceMin, 1..120, "min") { v -> vm.updateConfig { it.copy(dailyAllowanceMin = v) } }
            SettingSlider("Warning grace period", c.graceSec, 3..15, "sec") { v -> vm.updateConfig { it.copy(graceSec = v) } }
            SettingSlider("Temporary bypass", c.bypassMin, 1..30, "min") { v -> vm.updateConfig { it.copy(bypassMin = v) } }
            SettingSlider("Max bypasses per day", c.maxBypassesPerDay, 0..10, "") { v -> vm.updateConfig { it.copy(maxBypassesPerDay = v) } }
            SettingSlider("Warning cooldown", c.cooldownSec, 0..120, "sec") { v -> vm.updateConfig { it.copy(cooldownSec = v) } }
        }
        MCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Strict Mode", fontWeight = FontWeight.SemiBold)
                    Muted("Blocks detected feeds with no bypass. You can switch it off here at any time (safety exit).")
                }
                Switch(
                    checked = c.strictMode,
                    onCheckedChange = { on -> if (on) confirmStrict = true else vm.updateConfig { it.copy(strictMode = false) } },
                )
            }
        }
        MCard {
            Text("Privacy", fontWeight = FontWeight.SemiBold)
            Muted("All data stays on this device. Detection events older than 30 days are deleted automatically.")
            Button(
                onClick = { confirmClear = true },
                colors = ButtonDefaults.buttonColors(containerColor = Danger),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Clear all local data") }
        }
        MCard {
            Text("About", fontWeight = FontWeight.SemiBold)
            Muted("MOTION CARE · Break the Scroll. Reclaim Your Time.")
        }
    }

    if (confirmStrict) {
        AlertDialog(
            onDismissRequest = { confirmStrict = false },
            title = { Text("Enable Strict Mode?") },
            text = { Text("Detected short-video feeds will be blocked with no bypass until you turn this off.") },
            confirmButton = { TextButton(onClick = { vm.updateConfig { it.copy(strictMode = true) }; confirmStrict = false }) { Text("Enable") } },
            dismissButton = { TextButton(onClick = { confirmStrict = false }) { Text("Cancel") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear all data?") },
            text = { Text("Usage, history, bypass records and focus sessions will be deleted. Settings are kept.") },
            confirmButton = { TextButton(onClick = { vm.clearAllData(); confirmClear = false }) { Text("Clear") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel") } },
        )
    }
}
