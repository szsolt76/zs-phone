package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.raised
import hu.zsphone.dialer.ui.convexIfDepth
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.AnswerStyle
import hu.zsphone.dialer.ui.glassRim
import hu.zsphone.dialer.ui.theme.OneUi
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val Hint = Color.White.copy(alpha = 0.6f)

/** Bejövő hívás fogadása / elutasítása a beállított módon. A [swipeAny] a régi „elhúzás bármerre” mód. */
@Composable
fun AnswerControls(
    style: AnswerStyle,
    glass: Boolean,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    swipeAny: @Composable () -> Unit,
) {
    when (style) {
        AnswerStyle.SWIPE -> {
            Text("Húzd el a fogadáshoz vagy elutasításhoz", color = Hint, fontSize = 13.sp)
            swipeAny()
        }
        AnswerStyle.TAP -> TapAnswer(glass, onAnswer, onReject)
        AnswerStyle.FLICK_UP -> FlickUpAnswer(glass, onAnswer, onReject)
        AnswerStyle.DRAG_TO_TARGET -> DragToTargetAnswer(glass, onAnswer, onReject)
    }
}

@Composable
private fun RoundButton(color: Color, icon: ImageVector, label: String, glass: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(72.dp)
            .raised(36.dp, color, blur = 14.dp, offsetY = 6.dp)
            .clip(CircleShape)
            .background(color)
            .convexIfDepth(3f)
            .then(if (glass) Modifier.glassRim(CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Color.White, modifier = Modifier.size(32.dp)) }
}

// ---------- Koppintás ----------
@Composable
private fun TapAnswer(glass: Boolean, onAnswer: () -> Unit, onReject: () -> Unit) {
    Text("Koppints a fogadáshoz vagy elutasításhoz", color = Hint, fontSize = 13.sp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 32.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RoundButton(OneUi.EndRed, Icons.Filled.CallEnd, "Elutasítás", glass, Modifier.clickable(onClick = onReject))
            Spacer(Modifier.height(8.dp)); Text("Elutasítás", color = Hint, fontSize = 13.sp)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RoundButton(OneUi.CallGreen, Icons.Filled.Call, "Fogadás", glass, Modifier.clickable(onClick = onAnswer))
            Spacer(Modifier.height(8.dp)); Text("Fogadás", color = Hint, fontSize = 13.sp)
        }
    }
}

// ---------- Pöccintés felfelé (Huawei-stílus) ----------
@Composable
private fun FlickUpAnswer(glass: Boolean, onAnswer: () -> Unit, onReject: () -> Unit) {
    Text("Pöccintsd felfelé a gombot", color = Hint, fontSize = 13.sp)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 48.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FlickButton(OneUi.EndRed, Icons.Filled.CallEnd, "Elutasítás", glass, onReject)
        FlickButton(OneUi.CallGreen, Icons.Filled.Call, "Fogadás", glass, onAnswer)
    }
}

@Composable
private fun FlickButton(color: Color, icon: ImageVector, label: String, glass: Boolean, onTrigger: () -> Unit) {
    val threshold = with(LocalDensity.current) { 110.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val dy = remember { Animatable(0f) }
    var armed by remember { mutableStateOf(false) }
    // lüktető nyilak a gomb fölött
    val bounce by rememberInfiniteTransition(label = "flick").animateFloat(
        0f, 1f, infiniteRepeatable(tween(900), RepeatMode.Restart), label = "arrows",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.height(60.dp), contentAlignment = Alignment.BottomCenter) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = (-bounce * 14).dp)) {
                repeat(3) { i ->
                    Icon(
                        Icons.Filled.KeyboardArrowUp, null, tint = color,
                        modifier = Modifier.size(22.dp).alpha(((1f - bounce) * (0.4f + 0.3f * (2 - i))).coerceIn(0f, 1f)),
                    )
                }
            }
        }
        RoundButton(
            color, icon, label, glass,
            Modifier
                .offset { IntOffset(0, dy.value.roundToInt()) }
                .scale(1f + (-dy.value / threshold).coerceIn(0f, 1f) * 0.15f)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (-dy.value >= threshold) onTrigger()
                            armed = false
                            scope.launch { dy.animateTo(0f, spring()) }
                        },
                        onDragCancel = { scope.launch { dy.animateTo(0f, spring()) } },
                    ) { change, amount ->
                        change.consume()
                        scope.launch {
                            dy.snapTo((dy.value + amount).coerceIn(-threshold * 1.4f, 0f))
                            val a = -dy.value >= threshold
                            if (a && !armed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            armed = a
                        }
                    }
                },
        )
        Spacer(Modifier.height(8.dp)); Text(label, color = Hint, fontSize = 13.sp)
    }
}

// ---------- Középső kör ráhúzása a célra (Asus-stílus) ----------
@Composable
private fun DragToTargetAnswer(glass: Boolean, onAnswer: () -> Unit, onReject: () -> Unit) {
    Text("Húzd a kört a zöld vagy a piros gombra", color = Hint, fontSize = 13.sp)
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(150.dp).padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val scope = rememberCoroutineScope()
        val targetDx = with(density) { (maxWidth / 2 - 44.dp).toPx() }
        val hitRadius = with(density) { 56.dp.toPx() }
        val pos = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
        var hover by remember { mutableStateOf(0) } // -1 elutasítás, 1 fogadás

        fun hoverOf(p: Offset): Int = when {
            (p - Offset(-targetDx, 0f)).getDistance() < hitRadius -> -1
            (p - Offset(targetDx, 0f)).getDistance() < hitRadius -> 1
            else -> 0
        }

        // célok
        Box(Modifier.align(Alignment.CenterStart).scale(if (hover == -1) 1.25f else 1f)) {
            RoundButton(OneUi.EndRed, Icons.Filled.CallEnd, "Elutasítás", glass, Modifier.alpha(if (hover == -1) 1f else 0.75f))
        }
        Box(Modifier.align(Alignment.CenterEnd).scale(if (hover == 1) 1.25f else 1f)) {
            RoundButton(OneUi.CallGreen, Icons.Filled.Call, "Fogadás", glass, Modifier.alpha(if (hover == 1) 1f else 0.75f))
        }
        // húzható középső kör
        Box(
            Modifier
                .offset { IntOffset(pos.value.x.roundToInt(), pos.value.y.roundToInt()) }
                .size(68.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.92f))
                .then(if (glass) Modifier.glassRim(CircleShape) else Modifier)
                .pointerInput(targetDx) {
                    detectDragGestures(
                        onDragEnd = {
                            when (hover) {
                                1 -> onAnswer()
                                -1 -> onReject()
                            }
                            hover = 0
                            scope.launch { pos.animateTo(Offset.Zero, spring()) }
                        },
                        onDragCancel = { hover = 0; scope.launch { pos.animateTo(Offset.Zero, spring()) } },
                    ) { change, amount ->
                        change.consume()
                        scope.launch {
                            val p = pos.value + amount
                            pos.snapTo(Offset(p.x.coerceIn(-targetDx, targetDx), p.y.coerceIn(-hitRadius, hitRadius)))
                            val h = hoverOf(pos.value)
                            if (h != 0 && h != hover) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            hover = h
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Call, "Húzd", tint = Color(0xFF1B2A3A), modifier = Modifier.size(30.dp)) }
    }
}
