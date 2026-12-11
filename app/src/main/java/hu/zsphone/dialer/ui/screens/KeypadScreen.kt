package hu.zsphone.dialer.ui.screens

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import hu.zsphone.dialer.ui.bouncyPress
import hu.zsphone.dialer.ui.pressScale
import hu.zsphone.dialer.ui.keyPressFx
import androidx.compose.foundation.shape.RoundedCornerShape
import hu.zsphone.dialer.ui.digitStyle
import hu.zsphone.dialer.ui.razrLines
import hu.zsphone.dialer.ui.meshPanel
import hu.zsphone.dialer.ui.keyDecoration
import hu.zsphone.dialer.ui.KeyDeco
import hu.zsphone.dialer.ui.themedBackground
import androidx.compose.material.icons.outlined.Share
import hu.zsphone.dialer.ui.raised
import hu.zsphone.dialer.ui.convexIfDepth
import hu.zsphone.dialer.ui.LocalDepth
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.KeypadTone
import hu.zsphone.dialer.data.matchKey
import hu.zsphone.dialer.data.normalizeNumber
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.ui.Avatar
import hu.zsphone.dialer.ui.LocalNavOverlay
import hu.zsphone.dialer.ui.glass
import hu.zsphone.dialer.ui.glassRim
import hu.zsphone.dialer.ui.theme.OneUi

private val KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF",
    "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ",
    "*" to "", "0" to "+", "#" to "",
)

private val TONES = mapOf(
    '0' to ToneGenerator.TONE_DTMF_0, '1' to ToneGenerator.TONE_DTMF_1, '2' to ToneGenerator.TONE_DTMF_2,
    '3' to ToneGenerator.TONE_DTMF_3, '4' to ToneGenerator.TONE_DTMF_4, '5' to ToneGenerator.TONE_DTMF_5,
    '6' to ToneGenerator.TONE_DTMF_6, '7' to ToneGenerator.TONE_DTMF_7, '8' to ToneGenerator.TONE_DTMF_8,
    '9' to ToneGenerator.TONE_DTMF_9, '*' to ToneGenerator.TONE_DTMF_S, '#' to ToneGenerator.TONE_DTMF_P,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeypadScreen(
    contacts: List<Contact>,
    incomingNumber: String,
    lastDialed: String?,
    keypadTone: KeypadTone = KeypadTone.SYSTEM,
    keypadHaptic: Boolean = true,
    glass: Boolean = false,
) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    var number by rememberSaveable { mutableStateOf(incomingNumber) }
    LaunchedEffect(incomingNumber) { if (incomingNumber.isNotEmpty()) number = incomingNumber }

    val tone = remember { runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 70) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { tone?.release() } }

    val matches = remember(number, contacts) {
        val digits = matchKey(number)
        if (digits.length < 2) emptyList()
        else contacts.mapNotNull { c ->
            c.numbers.firstOrNull { matchKey(it).contains(digits) }?.let { c to it }
        }.take(3)
    }

    Column(
        Modifier
            .fillMaxSize()
            .themedBackground()
    ) {
        // ---- szám kijelző + javaslat ----
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val size = when {
                number.length <= 11 -> 38.sp
                number.length <= 15 -> 30.sp
                else -> 24.sp
            }
            Text(
                number,
                fontSize = size,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center,
                // hosszú nyomás: a beírt szám a vágólapra
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        enabled = number.isNotEmpty(),
                        onClick = {},
                        onLongClick = { CallActions.copyNumber(context, number) },
                    ),
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.height(64.dp), contentAlignment = Alignment.Center) {
                val first = matches.firstOrNull()
                when {
                    first != null -> Row(
                        Modifier
                            .clip(OneUi.CardShape)
                            .clickable { number = normalizeNumber(first.second) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(first.first.name, first.first.id.toString(), 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(first.first.name, fontSize = 16.sp, color = MaterialTheme.colorScheme.onBackground)
                            Text(first.second, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (matches.size > 1) {
                            Spacer(Modifier.width(12.dp))
                            Text("+${matches.size - 1}", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    number.isNotEmpty() -> Text(
                        "Hozzáadás a névjegyekhez",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .clip(OneUi.CardShape)
                            .clickable { contactNav.openEditor(null, number) }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // ---- billentyűzet ----
        DialPad(
            onKey = { ch ->
                number += ch
                if (toneAllowed(context, keypadTone)) TONES[ch]?.let { tone?.startTone(it, 120) }
            },
            onLongKey = { ch ->
                when (ch) {
                    '0' -> number += "+"
                    else -> number += ch
                }
            },
            // fémrácsos témáknál a panel kitölti a teljes szélességet
            modifier = Modifier.padding(horizontal = if (!glass && hu.zsphone.dialer.ui.LocalThemeSpec.current?.meshPad == true) 0.dp else 28.dp),
            haptics = keypadHaptic,
            glass = glass,
        )

        // ---- hívás gomb + törlés ----
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 20.dp + LocalNavOverlay.current),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // megosztás: a beírt (vagy kiválasztott névjegyhez tartozó) szám küldése másoknak
            ShareButton(visible = number.isNotEmpty()) {
                CallActions.shareNumber(context, number, matches.firstOrNull()?.takeIf { matchKey(it.second) == matchKey(number) }?.first?.name)
            }
            val callColor = hu.zsphone.dialer.ui.LocalThemeSpec.current?.answer ?: OneUi.CallGreen
            Box(
                Modifier
                    .size(72.dp)
                    .raised(36.dp, callColor, blur = 14.dp, offsetY = 6.dp)
                    .clip(CircleShape)
                    .background(callColor)
                    .convexIfDepth(3f)
                    .then(if (glass) Modifier.glassRim(CircleShape) else Modifier)
                    .clickable {
                        if (number.isEmpty()) {
                            // Samsung-szerűen: üres mezőnél az utolsó tárcsázott szám kerül be
                            lastDialed?.let { number = it }
                        } else {
                            CallActions.placeCall(context, number)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Call, "Hívás", tint = Color.White, modifier = Modifier.size(32.dp))
            }
            BackspaceButton(
                visible = number.isNotEmpty(),
                onClick = { number = number.dropLast(1) },
                onLongClick = { number = "" },
            )
        }
    }
}

@Composable
private fun ShareButton(visible: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .clip(CircleShape)
            .then(if (visible) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (visible) {
            Icon(
                Icons.Outlined.Share, "Szám megosztása",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BackspaceButton(visible: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .clip(CircleShape)
            .then(if (visible) Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (visible) {
            Icon(
                Icons.AutoMirrored.Outlined.Backspace, "Törlés",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/** Samsung-stílusú, kör nélküli, „lapos” számbillentyűzet. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialPad(
    onKey: (Char) -> Unit,
    onLongKey: (Char) -> Unit = onKey,
    modifier: Modifier = Modifier,
    digitColor: Color = MaterialTheme.colorScheme.onBackground,
    letterColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    haptics: Boolean = true,
    glass: Boolean = false,
) {
    val haptic = LocalHapticFeedback.current
    // közös téma: díszített billentyűk (neon, varrás, króm, rács, levél, citrom, pirula, RAZR-ív)
    val cs = MaterialTheme.colorScheme
    val spec = hu.zsphone.dialer.ui.LocalThemeSpec.current?.takeIf { !glass }?.let { sp ->
        // Pixel: a gombok a Material You (háttérkép) színeit veszik fel
        if (sp.dynamic) sp.copy(keyFill = cs.secondaryContainer.copy(alpha = 0.55f), keyText = cs.onSurface, keyLetters = cs.onSurfaceVariant) else sp
    }
    Column(
        modifier
            .then(if (spec?.meshPad == true) Modifier.meshPanel(spec).padding(horizontal = 24.dp, vertical = 6.dp) else Modifier)
            .then(if (spec?.keyDeco == KeyDeco.RAZR) Modifier.razrLines(spec) else Modifier)
    ) {
        KEYS.chunked(3).forEachIndexed { rowIdx, row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEachIndexed { colIdx, (digit, letters) ->
                    val ch = digit[0]
                    // Üveg módban kerek üveggombok (Liquid Glass), egyébként lapos One UI billentyűk
                    val depth3d = LocalDepth.current && !glass && spec == null
                    Box(Modifier.weight(1f).height(if (glass || depth3d) 82.dp else if (spec != null) 76.dp else 72.dp), contentAlignment = Alignment.Center) {
                    // lenyomás-animáció a téma szerint (felizzás, fényfolt, benyomódás, rugózás)
                    val src = remember { MutableInteractionSource() }
                    val pressed by src.collectIsPressedAsState()
                    val press by animateFloatAsState(
                        if (pressed) 1f else 0f,
                        if (spec?.bouncyPress == true) spring(dampingRatio = 0.42f, stiffness = 700f) else spring(stiffness = 1100f),
                        label = "keyPress",
                    )
                    Column(
                        Modifier
                            .then(
                                if (spec != null) Modifier.fillMaxSize()
                                    .graphicsLayer { val sc = spec.pressScale(press); scaleX = sc; scaleY = sc }
                                    .keyDecoration(spec, rowIdx, colIdx).keyPressFx(spec, press).clip(RoundedCornerShape(16.dp))
                                else if (glass) Modifier.size(74.dp).glass(CircleShape, blur = false)
                                // 3D: kerek, lebegő, domború billentyűk
                                else if (depth3d) Modifier.size(72.dp).raised(36.dp, blur = 12.dp, offsetY = 5.dp)
                                    .clip(CircleShape).background(MaterialTheme.colorScheme.surface).convexIfDepth(1.5f)
                                else Modifier.fillMaxSize().clip(OneUi.CardShape)
                            )
                            .combinedClickable(
                                interactionSource = src,
                                indication = if (spec != null) null else ripple(bounded = true),
                                onClick = {
                                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onKey(ch)
                                },
                                onLongClick = {
                                    if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongKey(ch)
                                },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (spec != null && spec.lettersSide) {
                            // RAZR-/klasszikus elrendezés: a betűk a szám mellett (a jobb oszlopban balra)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (colIdx == 2 && letters.isNotEmpty()) {
                                    Text(letters, fontSize = 11.sp, color = spec.keyLetters, fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(end = 4.dp, bottom = 10.dp))
                                }
                                Text(digit, style = spec.digitStyle(if (ch == '*' || ch == '#') 28 else 32))
                                if (colIdx != 2 && letters.isNotEmpty()) {
                                    Text(letters, fontSize = 11.sp, color = spec.keyLetters, fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                                }
                            }
                        } else if (spec != null) {
                            Text(digit, style = spec.digitStyle(if (ch == '*' || ch == '#') 28 else 30))
                            Text(letters.ifEmpty { " " }, fontSize = 10.sp, letterSpacing = 1.sp, color = spec.keyLetters)
                        } else {
                        Text(
                            digit,
                            fontSize = if (ch == '*' || ch == '#') 30.sp else 32.sp,
                            color = digitColor,
                            fontWeight = FontWeight.Light,
                        )
                        Text(
                            letters.ifEmpty { " " },
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = letterColor,
                        )
                        }
                    }
                    }
                }
            }
        }
    }
}

/** Szóljon-e a billentyűhang: beállítás, illetve „Rendszer szerint” módban a telefon beállítása és csengőmódja. */
private fun toneAllowed(context: android.content.Context, mode: KeypadTone): Boolean = when (mode) {
    KeypadTone.ON -> true
    KeypadTone.OFF -> false
    KeypadTone.SYSTEM -> {
        val systemOn = runCatching {
            android.provider.Settings.System.getInt(
                context.contentResolver, android.provider.Settings.System.DTMF_TONE_WHEN_DIALING, 1,
            ) == 1
        }.getOrDefault(true)
        val ringerNormal = context.getSystemService(android.media.AudioManager::class.java)
            ?.ringerMode == android.media.AudioManager.RINGER_MODE_NORMAL
        systemOn && ringerNormal
    }
}
