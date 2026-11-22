package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.raised
import hu.zsphone.dialer.ui.convexIfDepth
import android.telecom.Call
import android.telecom.CallAudioState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.lerp
import androidx.compose.material3.MaterialTheme
import hu.zsphone.dialer.ui.glass
import hu.zsphone.dialer.ui.glassRim
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.AnswerStyle
import hu.zsphone.dialer.data.InCallPhoto
import hu.zsphone.dialer.telecom.CallUi
import hu.zsphone.dialer.ui.Avatar
import hu.zsphone.dialer.ui.theme.OneUi
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private fun formatDuration(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val h = s / 3600; val m = (s % 3600) / 60; val sec = s % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
}

@Composable
fun InCallScreen(
    ui: CallUi,
    ended: Boolean,
    audio: CallAudioState?,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onHangup: () -> Unit,
    onMute: (Boolean) -> Unit,
    onSpeaker: (Boolean) -> Unit,
    onBluetooth: () -> Unit,
    onHold: () -> Unit,
    onDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    photoStyle: InCallPhoto = InCallPhoto.SMALL,
    glass: Boolean = false,
    answerStyle: AnswerStyle = AnswerStyle.SWIPE,
) {
    CompositionLocalProvider(LocalInCallGlass provides glass) {
        InCallContent(ui, ended, audio, onAnswer, onReject, onHangup, onMute, onSpeaker, onBluetooth, onHold, onDtmf, onAddCall, photoStyle, glass, answerStyle)
    }
}

/** Üveg (Liquid Glass) mód a hívásképernyő gombjaihoz. */
private val LocalInCallGlass = staticCompositionLocalOf { false }

@Composable
private fun InCallContent(
    ui: CallUi,
    ended: Boolean,
    audio: CallAudioState?,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    onHangup: () -> Unit,
    onMute: (Boolean) -> Unit,
    onSpeaker: (Boolean) -> Unit,
    onBluetooth: () -> Unit,
    onHold: () -> Unit,
    onDtmf: (Char) -> Unit,
    onAddCall: () -> Unit,
    photoStyle: InCallPhoto,
    glass: Boolean,
    answerStyle: AnswerStyle,
) {
    val fullPhoto = photoStyle == InCallPhoto.FULLSCREEN && ui.photoUri != null
    val halfPhoto = photoStyle == InCallPhoto.HALF && ui.photoUri != null
    var showKeypad by remember { mutableStateOf(false) }
    var dtmfDigits by remember { mutableStateOf("") }

    val elapsed by produceState(0L, ui.connectTimeMillis, ui.state) {
        while (ui.state == Call.STATE_ACTIVE && ui.connectTimeMillis > 0) {
            value = System.currentTimeMillis() - ui.connectTimeMillis
            delay(500)
        }
    }

    val status = when {
        ended || ui.state == Call.STATE_DISCONNECTED -> "Hívás vége"
        ui.state == Call.STATE_RINGING -> "Bejövő hívás"
        ui.state == Call.STATE_DIALING || ui.state == Call.STATE_CONNECTING -> "Hívás…"
        ui.state == Call.STATE_HOLDING -> "Tartásban"
        ui.state == Call.STATE_ACTIVE -> formatDuration(elapsed)
        else -> ""
    }

    val accent = MaterialTheme.colorScheme.primary
    Box(
        Modifier
            .fillMaxSize()
            .background(
                if (glass) Brush.linearGradient(
                    listOf(lerp(accent, Color.Black, 0.25f), lerp(accent, Color(0xFF2A1450), 0.55f), Color(0xFF0B1220)),
                    start = Offset.Zero, end = Offset.Infinite,
                ) else Brush.verticalGradient(listOf(Color(0xFF22344A), Color(0xFF0E1620)))
            )
    ) {
        // Üveg mód: a névjegykép erősen elmosva tölti ki a hátteret (a gombok mögött „üveg” hatás)
        if (glass && ui.photoUri != null && !fullPhoto) {
            AsyncImage(
                model = ui.photoUri, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(48.dp),
            )
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
        }
        if (fullPhoto) {
            // Teljes képernyős névjegykép, sötétítő átmenettel az olvashatóságért
            AsyncImage(
                model = ui.photoUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.55f),
                            0.35f to Color.Black.copy(alpha = 0.15f),
                            0.6f to Color.Black.copy(alpha = 0.35f),
                            1f to Color.Black.copy(alpha = 0.85f),
                        )
                    )
            )
        }
        if (halfPhoto) {
            // Félképernyős kép: a felső ~55%-ot tölti ki, lefelé a háttérbe olvad
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val h = maxHeight * 0.58f
                Box(Modifier.fillMaxWidth().height(h)) {
                    AsyncImage(
                        model = ui.photoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    0.3f to Color.Transparent,
                                    0.62f to Color(0xFF1C2B3D).copy(alpha = 0.55f),
                                    1f to Color(0xFF1A2839),
                                )
                            )
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(40.dp))
            Text(status, color = Color.White.copy(alpha = 0.75f), fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            // Vékony betű, hosszú névnél kisebb méret, hogy lehetőleg egy sorban maradjon
            val title = ui.name ?: ui.number.ifEmpty { "Ismeretlen" }
            val titleSize = when {
                title.length <= 14 -> 34.sp
                title.length <= 20 -> 28.sp
                else -> 24.sp
            }
            Text(
                title,
                color = Color.White, fontSize = titleSize, fontWeight = FontWeight.Light,
                lineHeight = titleSize * 1.1f, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
            if (ui.name != null) {
                Spacer(Modifier.height(4.dp))
                Text(ui.number, color = Color.White.copy(alpha = 0.7f), fontSize = 16.sp)
            }

            if (showKeypad && ui.state != Call.STATE_RINGING) {
                Spacer(Modifier.weight(1f))
                Text(dtmfDigits, color = Color.White, fontSize = 28.sp, maxLines = 1)
                Spacer(Modifier.height(8.dp))
                DialPad(
                    onKey = { dtmfDigits += it; onDtmf(it) },
                    digitColor = Color.White,
                    letterColor = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(horizontal = 32.dp),
                )
                Text(
                    "Billentyűzet elrejtése", color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(12.dp)
                        .clip(OneUi.CardShape)
                        .clickable { showKeypad = false }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            } else {
                // A kép a fennmaradó helyet tölti ki, de sosem nyomja le a gombokat
                val key = ui.name ?: ui.number
                BoxWithConstraints(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val fit = minOf(maxWidth * 0.72f, maxHeight)
                    when {
                        fullPhoto || halfPhoto -> Unit
                        photoStyle == InCallPhoto.ICON -> Avatar(ui.name, key, minOf(120.dp, fit))
                        photoStyle == InCallPhoto.LARGE ->
                            Avatar(ui.name, key, minOf(280.dp, fit), ui.photoUri, RoundedCornerShape(minOf(280.dp, fit) * 0.2f))
                        else -> Avatar(ui.name, key, minOf(120.dp, fit), ui.photoUri)
                    }
                }

                if (ui.state == Call.STATE_RINGING) {
                    AnswerControls(answerStyle, glass, onAnswer, onReject) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 48.dp, vertical = 32.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SwipeCircle(OneUi.CallGreen, Icons.Filled.Call, "Fogadás", onAnswer)
                            SwipeCircle(OneUi.EndRed, Icons.Filled.CallEnd, "Elutasítás", onReject)
                        }
                    }
                } else if (!ended) {
                    val route = audio?.route ?: CallAudioState.ROUTE_EARPIECE
                    val speakerOn = route == CallAudioState.ROUTE_SPEAKER
                    val btAvailable = (audio?.supportedRouteMask ?: 0) and CallAudioState.ROUTE_BLUETOOTH != 0
                    val muted = audio?.isMuted == true

                    Column(Modifier.padding(horizontal = 24.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ControlButton(Icons.AutoMirrored.Filled.VolumeUp, "Hangszóró", speakerOn) { onSpeaker(!speakerOn) }
                            ControlButton(Icons.Filled.MicOff, "Némítás", muted) { onMute(!muted) }
                            ControlButton(Icons.Filled.Dialpad, "Billentyűzet", false) { showKeypad = true }
                        }
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            ControlButton(Icons.Filled.Pause, "Tartás", ui.state == Call.STATE_HOLDING, enabled = ui.canHold, onClick = onHold)
                            ControlButton(Icons.Filled.Bluetooth, "Bluetooth", route == CallAudioState.ROUTE_BLUETOOTH, enabled = btAvailable, onClick = onBluetooth)
                            ControlButton(Icons.Filled.PersonAdd, "Hívás hozzáad.", false, onClick = onAddCall)
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            if (ui.state != Call.STATE_RINGING && !ended) {
                Box(
                    Modifier
                        .padding(bottom = 32.dp)
                        .size(72.dp)
                        .raised(36.dp, OneUi.EndRed, blur = 14.dp, offsetY = 6.dp)
                        .clip(CircleShape)
                        .background(OneUi.EndRed)
                        .convexIfDepth(3f)
                        .then(if (glass) Modifier.glassRim(CircleShape) else Modifier)
                        .clickable(onClick = onHangup),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.CallEnd, "Bontás", tint = Color.White, modifier = Modifier.size(34.dp)) }
            } else if (ended) {
                Spacer(Modifier.height(112.dp))
            }
        }
        }
    }
}

@Composable
private fun ControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.35f
    val glass = LocalInCallGlass.current
    Column(
        Modifier
            .size(width = 96.dp, height = 96.dp)
            .clip(OneUi.CardShape)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(if (glass) 62.dp else 56.dp)
                .then(
                    when {
                        active -> Modifier.raised(28.dp, blur = 10.dp).clip(CircleShape).background(Color.White).convexIfDepth()
                        glass -> Modifier.glass(CircleShape, blur = false, strength = alpha * 1.3f)
                        else -> Modifier.raised(28.dp, blur = 10.dp).clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.12f * alpha)).convexIfDepth(2.5f)
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, label,
                tint = if (active) Color(0xFF1B2A3A) else Color.White.copy(alpha = alpha),
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Color.White.copy(alpha = 0.85f * alpha), fontSize = 12.sp, maxLines = 1)
    }
}

/** Samsung-szerű elhúzható kör: bármely irányba húzva, a küszöböt átlépve aktiválódik. */
@Composable
private fun SwipeCircle(color: Color, icon: ImageVector, label: String, onTrigger: () -> Unit) {
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val progress = (offset.getDistance() / threshold).coerceIn(0f, 1f)

    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(84.dp)) {
        // táguló gyűrű húzás közben
        Box(
            Modifier
                .size(84.dp)
                .scale(1f + progress * 1.6f)
                .clip(CircleShape)
                .background(color.copy(alpha = 0.18f * progress))
        )
        Box(
            Modifier
                .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
                .size(72.dp)
                .raised(36.dp, color, blur = 14.dp, offsetY = 6.dp)
                .clip(CircleShape)
                .background(color)
                .convexIfDepth(3f)
                .then(if (LocalInCallGlass.current) Modifier.glassRim(CircleShape) else Modifier)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            if (offset.getDistance() >= threshold) onTrigger()
                            offset = Offset.Zero
                        },
                        onDragCancel = { offset = Offset.Zero },
                    ) { change, drag ->
                        change.consume()
                        offset += drag
                    }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(32.dp)) }
    }
}
