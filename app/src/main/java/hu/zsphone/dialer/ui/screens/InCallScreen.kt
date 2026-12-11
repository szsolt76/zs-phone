package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.digitStyle
import hu.zsphone.dialer.ui.keyDecoration
import hu.zsphone.dialer.ui.razrLines
import hu.zsphone.dialer.ui.meshPanel
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.ui.platform.LocalContext
import hu.zsphone.dialer.data.CallButton
import hu.zsphone.dialer.data.PhotoPlace
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.ui.ScreenBackground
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
    onQuickMessage: () -> Unit = {},
    onQuickReminder: () -> Unit = {},
) {
    CompositionLocalProvider(LocalInCallGlass provides glass) {
        InCallContent(ui, ended, audio, onAnswer, onReject, onHangup, onMute, onSpeaker, onBluetooth, onHold, onDtmf, onAddCall,
            photoStyle, glass, answerStyle, onQuickMessage, onQuickReminder)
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
    onQuickMessage: () -> Unit,
    onQuickReminder: () -> Unit,
) {
    val context = LocalContext.current
    val style = LocalCallStyle.current
    val ringing = ui.state == Call.STATE_RINGING
    val look = if (ringing) style.ring else style.call
    // fél/teljes képernyős kép csak akkor, ha van névjegykép; különben középre kerül
    val place = if ((look.photoPlace == PhotoPlace.HALF || look.photoPlace == PhotoPlace.FULL) && ui.photoUri == null)
        PhotoPlace.CENTER else look.photoPlace
    val fullPhoto = place == PhotoPlace.FULL && look.showPhoto
    val halfPhoto = place == PhotoPlace.HALF && look.showPhoto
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
    Box(Modifier.fillMaxSize()) {
        // Háttér a beállított stílus szerint (alapértelmezett, elmosott kép, színátmenet, beépített vagy saját kép)
        ScreenBackground(
            look.bg, ui.photoUri,
            if (glass) Brush.linearGradient(
                listOf(lerp(accent, Color.Black, 0.25f), lerp(accent, Color(0xFF2A1450), 0.55f), Color(0xFF0B1220)),
                start = Offset.Zero, end = Offset.Infinite,
            ) else Brush.verticalGradient(listOf(Color(0xFF22344A), Color(0xFF0E1620))),
        )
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
                // A kép alja átlátszó színátmenettel tűnik el, így pontosan a beállított háttérbe
                // (szín, színátmenet vagy háttérkép) olvad bele.
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(h)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    0.55f to Color.Black,
                                    1f to Color.Transparent,
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                ) {
                    AsyncImage(
                        model = ui.photoUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // felül enyhe sötétítés a szöveg olvashatóságáért
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.45f),
                                    0.3f to Color.Transparent,
                                )
                            )
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(if (place == PhotoPlace.TOP_LEFT) 24.dp else 40.dp))
            val title = ui.name ?: ui.number.ifEmpty { "Ismeretlen" }
            val photoKey = ui.name ?: ui.number
            val keypadOpen = showKeypad && !ringing
            if (place == PhotoPlace.TOP_LEFT) {
                // Bal felül: kép és mellette a név
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!keypadOpen && look.showPhoto) {
                        CallPhoto(ui.name, photoKey, ui.photoUri, look, maxSize = 120.dp)
                        Spacer(Modifier.width(18.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        if (look.showStatus) Text(status, style = look.statusStyle.textStyle(Color.White.copy(alpha = 0.75f), 0.94f))
                        Text(
                            title, style = look.nameStyle.textStyle(Color.White, if (title.length <= 14) 0.82f else 0.65f),
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        if (ui.name != null && look.showNumber) Text(ui.number, style = look.numberStyle.textStyle(Color.White.copy(alpha = 0.7f), 0.88f))
                    }
                }
            } else {
                if (place == PhotoPlace.TOP && !keypadOpen && look.showPhoto) {
                    CallPhoto(ui.name, photoKey, ui.photoUri, look, maxSize = 180.dp)
                    Spacer(Modifier.height(16.dp))
                }
                if (look.showStatus) {
                    Text(status, style = look.statusStyle.textStyle(Color.White.copy(alpha = 0.75f)))
                    Spacer(Modifier.height(12.dp))
                }
                // hosszú névnél kisebb méret, hogy lehetőleg egy sorban maradjon (a beállított mérethez képest)
                val titleScale = when {
                    title.length <= 14 -> 1f
                    title.length <= 20 -> 0.82f
                    else -> 0.7f
                }
                Text(
                    title,
                    style = look.nameStyle.textStyle(Color.White, titleScale),
                    textAlign = TextAlign.Center,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                if (ui.name != null && look.showNumber) {
                    Spacer(Modifier.height(4.dp))
                    Text(ui.number, style = look.numberStyle.textStyle(Color.White.copy(alpha = 0.7f)))
                }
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
                    if (place == PhotoPlace.CENTER && look.showPhoto) CallPhoto(ui.name, key, ui.photoUri, look, maxSize = fit)
                }

                // Csörgéskor gyors gombok: üzenet küldése / visszahívási emlékeztető (mindkettő elutasítja a hívást)
                if (ringing && style.quickMessage) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    ) {
                        QuickPill(Icons.AutoMirrored.Filled.Message, "Üzenet küldése", onQuickMessage)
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

                    // A gombsor a szerkesztőben beállított sorrendben és oszlopszámmal
                    val cols = style.columns.coerceIn(3, 4)
                    // közös téma: fémrács-panel vagy RAZR-ívek a gombok mögött
                    val tspec = hu.zsphone.dialer.ui.LocalThemeSpec.current?.takeIf { it.dark }
                    val rowsN = (style.buttons.size + cols - 1) / cols
                    Column(
                        Modifier
                            .then(if (tspec?.meshPad == true) Modifier.meshPanel(tspec).padding(vertical = 8.dp) else Modifier)
                            .then(if (tspec?.keyDeco == hu.zsphone.dialer.ui.KeyDeco.RAZR) Modifier.razrLines(tspec, rowsN) else Modifier)
                            .padding(horizontal = if (cols == 4) 12.dp else 24.dp)
                    ) {
                        style.buttons.chunked(cols).forEachIndexed { rowIndex, row ->
                            if (rowIndex > 0) Spacer(Modifier.height(if (tspec != null) 4.dp else 16.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                row.forEachIndexed { colIndex, b ->
                                    androidx.compose.runtime.CompositionLocalProvider(LocalButtonCell provides (rowIndex to colIndex)) {
                                    when (b) {
                                        CallButton.SPEAKER -> ControlButton(Icons.AutoMirrored.Filled.VolumeUp, b.label, speakerOn, cols = cols) { onSpeaker(!speakerOn) }
                                        CallButton.MUTE -> ControlButton(Icons.Filled.MicOff, b.label, muted, cols = cols) { onMute(!muted) }
                                        CallButton.KEYPAD -> ControlButton(Icons.Filled.Dialpad, b.label, false, cols = cols) { showKeypad = true }
                                        CallButton.HOLD -> ControlButton(Icons.Filled.Pause, b.label, ui.state == Call.STATE_HOLDING, enabled = ui.canHold, cols = cols, onClick = onHold)
                                        CallButton.BLUETOOTH -> ControlButton(Icons.Filled.Bluetooth, b.label, route == CallAudioState.ROUTE_BLUETOOTH, enabled = btAvailable, cols = cols, onClick = onBluetooth)
                                        CallButton.ADD_CALL -> ControlButton(Icons.Filled.PersonAdd, b.label, false, cols = cols, onClick = onAddCall)
                                        CallButton.MESSAGE -> ControlButton(Icons.AutoMirrored.Filled.Message, b.label, false, enabled = ui.number.isNotBlank(), cols = cols) {
                                            CallActions.sendSms(context, ui.number)
                                        }
                                        CallButton.CONTACT -> ControlButton(Icons.Filled.AccountCircle, b.label, false, enabled = ui.number.isNotBlank(), cols = cols) {
                                            openContactForNumber(context, ui.number)
                                        }
                                    }
                                    }
                                }
                                // a hiányos utolsó sor ugyanakkora rácsban maradjon
                                repeat(cols - row.size) { Spacer(Modifier.width(if (cols == 4) 80.dp else 96.dp)) }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }

            if (ui.state != Call.STATE_RINGING && !ended) {
                CallActionFace(
                    answer = false, label = "Bontás",
                    modifier = Modifier
                        .padding(bottom = 32.dp)
                        .clickable(onClick = onHangup),
                )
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
    cols: Int = 3,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) 1f else 0.35f
    val glass = LocalInCallGlass.current
    val tspec = hu.zsphone.dialer.ui.LocalThemeSpec.current?.takeIf { it.dark }
    if (tspec != null) {
        ThemedControlButton(tspec, icon, label, active, alpha, cols, enabled, onClick)
        return
    }
    Column(
        Modifier
            .size(width = if (cols == 4) 80.dp else 96.dp, height = 96.dp)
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

/** A gomb helye a rácsban (sor, oszlop) – a témás elválasztóvonalakhoz. */
private val LocalButtonCell = androidx.compose.runtime.compositionLocalOf { 0 to 0 }

/**
 * Hívásképernyő-gomb a közös téma szerint: neonkeret, varrás, króm, levél, citrom, pirula
 * vagy (rácsos/RAZR témáknál) csak ikon a vonalak között.
 */
@Composable
private fun ThemedControlButton(
    spec: hu.zsphone.dialer.ui.ThemeSpec,
    icon: ImageVector,
    label: String,
    active: Boolean,
    alpha: Float,
    cols: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val (row, col) = LocalButtonCell.current
    val deco = spec.keyDeco
    val lines = deco == hu.zsphone.dialer.ui.KeyDeco.GRID_LINES
    val shaped = deco != hu.zsphone.dialer.ui.KeyDeco.NONE && deco != hu.zsphone.dialer.ui.KeyDeco.RAZR && !lines
    Column(
        Modifier
            .size(width = if (cols == 4) 80.dp else 104.dp, height = 104.dp)
            .then(if (lines) Modifier.keyDecoration(spec, row, col) else Modifier)
            .clip(OneUi.CardShape)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier
                .size(62.dp)
                .then(if (shaped) Modifier.keyDecoration(spec, 0, 0) else Modifier)
                .then(if (active) Modifier.border(2.dp, spec.accent, CircleShape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            val tint = when {
                active -> spec.accent
                shaped && spec.keyFill.alpha > 0.5f -> spec.keyText
                else -> spec.keyText
            }
            Icon(icon, label, tint = tint.copy(alpha = alpha), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = spec.digitStyle(12).copy(fontWeight = FontWeight.Normal, color = spec.text.copy(alpha = 0.9f * alpha)), maxLines = 1)
    }
}

/** Samsung-szerű elhúzható kör: bármely irányba húzva, a küszöböt átlépve aktiválódik. */
@Composable
private fun SwipeCircle(color: Color, icon: ImageVector, label: String, onTrigger: () -> Unit) {
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val progress = (offset.getDistance() / threshold).coerceIn(0f, 1f)

    val answer = icon == Icons.Filled.Call
    Box(contentAlignment = Alignment.Center, modifier = Modifier.defaultMinSize(84.dp, 84.dp)) {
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
        ) { CallActionFace(answer = answer, label = label) }
    }
}

/** Csörgésképernyő gyors gombja (Üzenet küldése / Emlékeztető). */
@Composable
private fun QuickPill(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .raised(20.dp, blur = 10.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        // mindig egy sorban (ne törjön „Emlékezte-tő”-re)
        Text(label, color = Color.White, fontSize = 14.sp, maxLines = 1, softWrap = false)
    }
}
