package com.openultron.mobile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

private val Red = Color(0xFFFF2A2A)
private val DarkRed = Color(0xFF3A0000)
private val Bg = Color(0xFF0A0A0A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Red, background = Bg, surface = Color(0xFF151515))) {
                UltronApp()
            }
        }
    }
}

@Composable
fun UltronApp() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val brain = remember { Brain(prefs) }
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<Brain.Msg>() }
    val listState = rememberLazyListState()

    var status by remember { mutableStateOf("Tap the orb and speak") }
    var busy by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(prefs.nvidiaKey.isBlank() && prefs.openrouterKey.isBlank()) }

    val sendRef = remember { mutableStateOf<(String) -> Unit>({}) }
    val voice = remember {
        Voice(
            ctx,
            onResult = { t -> sendRef.value(t) },
            onState = { s -> status = s; listening = s.startsWith("Listening") },
        )
    }
    DisposableEffect(Unit) { onDispose { voice.shutdown() } }

    sendRef.value = { text ->
        if (text.isNotBlank() && !busy) {
            messages.add(Brain.Msg("user", text))
            busy = true
            status = "Thinking…"
            scope.launch {
                val reply = brain.ask(messages.toList())
                messages.add(Brain.Msg("assistant", reply))
                busy = false
                status = "Tap the orb and speak"
                voice.speak(reply)
            }
        }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) voice.listen() else status = "Microphone permission needed"
    }
    fun onOrbTap() {
        val has = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (has) voice.listen() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        Modifier.fillMaxSize().background(Bg).statusBarsPadding().navigationBarsPadding().imePadding().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("ULTRON", color = Red, fontSize = 22.sp, letterSpacing = 6.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { showSettings = true }) { Text("Settings", color = Color.Gray) }
        }

        Spacer(Modifier.height(12.dp))
        Orb(active = listening || busy, fast = listening, onClick = { if (!busy) onOrbTap() })
        Spacer(Modifier.height(8.dp))
        Text(status, color = Color.Gray, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))

        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { m ->
                val mine = m.role == "user"
                Box(Modifier.fillMaxWidth(), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
                    Text(
                        m.content,
                        color = Color.White,
                        modifier = Modifier
                            .background(if (mine) DarkRed else Color(0xFF1C1C1C), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .widthIn(max = 300.dp),
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = typed, onValueChange = { typed = it },
                placeholder = { Text("Type to Ultron…") },
                modifier = Modifier.weight(1f), singleLine = true,
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { sendRef.value(typed); typed = "" }, enabled = !busy && typed.isNotBlank()) { Text("Send") }
        }
    }

    if (showSettings) SettingsDialog(prefs) { showSettings = false }
}

@Composable
fun Orb(active: Boolean, fast: Boolean, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "orb")
    val scale by t.animateFloat(
        initialValue = 0.92f, targetValue = if (active) 1.12f else 1.03f,
        animationSpec = infiniteRepeatable(tween(if (fast) 500 else 1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale",
    )
    Canvas(Modifier.size(190.dp).scale(scale).clickable(onClick = onClick)) {
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFF8080), Red, DarkRed, Color.Transparent)),
            radius = size.minDimension / 2,
        )
    }
}

@Composable
fun SettingsDialog(prefs: Prefs, onClose: () -> Unit) {
    var nk by remember { mutableStateOf(prefs.nvidiaKey) }
    var nm by remember { mutableStateOf(prefs.nvidiaModel) }
    var ok by remember { mutableStateOf(prefs.openrouterKey) }
    var om by remember { mutableStateOf(prefs.openrouterModel) }
    var name by remember { mutableStateOf(prefs.userName) }

    @Composable
    fun field(label: String, v: String, secret: Boolean = false, set: (String) -> Unit) =
        OutlinedTextField(
            value = v, onValueChange = set, label = { Text(label) }, singleLine = true,
            visualTransformation = if (secret) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        )

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Settings") },
        text = {
            Column {
                Text("Keys stay on this phone and are only sent to the provider.", fontSize = 12.sp, color = Color.Gray)
                field("NVIDIA API key (nvapi-…)", nk, true) { nk = it }
                field("NVIDIA model", nm) { nm = it }
                field("OpenRouter key (sk-or-…) optional", ok, true) { ok = it }
                field("OpenRouter model", om) { om = it }
                field("Your name (optional)", name) { name = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                prefs.nvidiaKey = nk; prefs.nvidiaModel = nm
                prefs.openrouterKey = ok; prefs.openrouterModel = om
                prefs.userName = name
                onClose()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancel") } },
    )
}
