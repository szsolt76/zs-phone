package hu.zsphone.dialer.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import hu.zsphone.dialer.ui.BgKind
import hu.zsphone.dialer.ui.BgSpec
import hu.zsphone.dialer.ui.ThemeSpec

private fun Color.argb(): Long = toArgb().toLong() and 0xFFFFFFFFL

private fun Color.darker(f: Float) = Color(red * f, green * f, blue * f, alpha)

/**
 * A közös téma hívás- és csörgésképernyője: a téma háttere (sötét témáknál a téma rajzolata,
 * világosaknál a kiemelőszín színátmenete), gombszínek, gombforma és -kinézet. A gombok
 * sorrendje és a felirat-beállítások az alap stílusból maradnak.
 */
fun ThemeSpec.callStyle(base: CallStyle): CallStyle {
    val bg = if (dark) BgSpec(kind = BgKind.DEFAULT)
    else BgSpec(kind = BgKind.GRADIENT, color1 = accent.darker(0.8f).argb(), color2 = accent.darker(0.35f).argb())
    val frame = if (actionLook == "OUTLINE" || glowText) PhotoFrame.GLOW else PhotoFrame.THIN
    fun look(l: ScreenLook) = l.copy(bg = bg, photoFrame = frame)
    return base.copy(
        call = look(base.call),
        ring = look(base.ring),
        actionShape = runCatching { ActionShape.valueOf(actionShape) }.getOrDefault(ActionShape.CIRCLE),
        actionLook = runCatching { ActionLook.valueOf(actionLook) }.getOrDefault(ActionLook.SOLID),
        // pirula alakú gomb mellé felirat is („Hívás vége”)
        actionLabel = if (actionShape == "PILL") ActionLabel.ICON_TEXT else base.actionLabel,
        answerColor = answer.argb(),
        endColor = end.argb(),
        themeId = null,
    )
}
