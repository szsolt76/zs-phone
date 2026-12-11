package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.keyDecoration
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.ActionLabel
import hu.zsphone.dialer.data.ActionLook
import hu.zsphone.dialer.data.ActionShape
import hu.zsphone.dialer.data.CallStyle
import hu.zsphone.dialer.data.PhotoFrame
import hu.zsphone.dialer.data.ScreenLook
import hu.zsphone.dialer.data.TextFont
import hu.zsphone.dialer.data.TextShadow
import hu.zsphone.dialer.data.TextSpec
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import hu.zsphone.dialer.ui.Avatar
import hu.zsphone.dialer.ui.IconShape
import hu.zsphone.dialer.ui.LocalDepth
import hu.zsphone.dialer.ui.convexLight
import hu.zsphone.dialer.ui.depthShadow
import hu.zsphone.dialer.ui.glass
import hu.zsphone.dialer.ui.toShape

/** A hívás-/csörgésképernyő aktuális stílusa (InCallActivity és a szerkesztő előnézete adja). */
val LocalCallStyle = staticCompositionLocalOf { CallStyle() }

fun ActionShape.toShape(): Shape = when (this) {
    ActionShape.CIRCLE -> CircleShape
    ActionShape.SQUIRCLE -> IconShape.SQUIRCLE.toShape()
    ActionShape.ROUNDED -> RoundedCornerShape(28)
    ActionShape.PILL -> RoundedCornerShape(50)
}

/**
 * Fogadó- vagy letevőgomb a beállított forma, méret, szín, felirat és stílus szerint.
 * Kattintást nem kezel – azt a hívó teszi rá (koppintás, elhúzás, pöccintés).
 */
@Composable
fun CallActionFace(answer: Boolean, label: String, modifier: Modifier = Modifier) {
    val st = LocalCallStyle.current
    val color = Color(if (answer) st.answerColor else st.endColor)
    val size = st.actionSize.dp
    val pill = st.actionShape == ActionShape.PILL
    val shape = st.actionShape.toShape()
    val w = if (pill) size * 1.9f else size
    val h = if (pill) size * 0.8f else size
    val look = st.actionLook
    val depth = look == ActionLook.DEPTH || (look == ActionLook.SOLID && LocalDepth.current)
    val fg = if (look == ActionLook.OUTLINE) color else Color.White
    val icon = if (answer) Icons.Filled.Call else Icons.Filled.CallEnd
    val showIcon = st.actionLabel != ActionLabel.TEXT
    val showText = st.actionLabel == ActionLabel.TEXT || (pill && st.actionLabel == ActionLabel.ICON_TEXT)
    // közös téma: levél/citrom alakú gomb, illetve neon témáknál fénylő udvar
    val tspec = hu.zsphone.dialer.ui.LocalThemeSpec.current
    val organic = tspec != null && (tspec.keyDeco == hu.zsphone.dialer.ui.KeyDeco.LILY || tspec.keyDeco == hu.zsphone.dialer.ui.KeyDeco.LEMON)
    if (organic) {
        val t = tspec!!.copy(keyFill = color, keyLine = Color.White.copy(alpha = 0.5f))
        Box(modifier.size(size * 1.1f).keyDecoration(t, 0, 0), contentAlignment = Alignment.Center) {
            Icon(icon, label, tint = Color.White, modifier = Modifier.size(size * 0.4f))
        }
        return
    }
    val glow = tspec != null && (tspec.glowText || tspec.keyDeco == hu.zsphone.dialer.ui.KeyDeco.NEON_BOX)
    Row(
        modifier
            .then(if (glow) Modifier.drawBehind {
                for (k in 3 downTo 1) {
                    val g = k * 6.dp.toPx()
                    drawRoundRect(color.copy(alpha = 0.10f), topLeft = androidx.compose.ui.geometry.Offset(-g, -g),
                        size = androidx.compose.ui.geometry.Size(this.size.width + 2 * g, this.size.height + 2 * g),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius((this.size.height / 2) + g))
                }
            } else Modifier)
            .size(w, h)
            .then(if (depth) Modifier.depthShadow(h / 2, blur = 14.dp, offsetY = 6.dp, inset = 4.dp, tint = color) else Modifier)
            .clip(shape)
            .then(
                when (look) {
                    ActionLook.GLASS -> Modifier.glass(shape, blur = false, strength = 1.3f).background(color.copy(alpha = 0.55f))
                    ActionLook.OUTLINE -> Modifier.background(color.copy(alpha = 0.14f)).border(2.dp, color, shape)
                    else -> Modifier.background(color)
                }
            )
            .then(if (depth) Modifier.convexLight(3f) else Modifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) Icon(icon, label, tint = fg, modifier = Modifier.size(h * 0.42f))
        if (showText) {
            if (showIcon) Spacer(Modifier.width(8.dp))
            Text(
                label, color = fg, fontWeight = FontWeight.Medium, maxLines = 1,
                fontSize = if (pill) 15.sp else (size.value * 0.17f).sp,
            )
        }
    }
}

/** Profilkép a beállított forma, méret és keret szerint. */
@Composable
fun CallPhoto(name: String?, key: String, photoUri: String?, look: ScreenLook, maxSize: Dp = 280.dp) {
    val size = minOf(look.photoSize.dp, maxSize).coerceAtLeast(40.dp)
    val shape = look.photoShape.toShape()
    Box(contentAlignment = Alignment.Center) {
        if (look.photoFrame == PhotoFrame.GLOW) {
            Box(
                Modifier
                    .size(size + 40.dp)
                    .drawBehind {
                        val r = this.size.minDimension / 2
                        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.38f), Color.Transparent), center, r), r)
                    }
            )
        }
        Avatar(name, key, size, photoUri, shape)
        if (look.photoFrame == PhotoFrame.THIN) {
            Box(Modifier.size(size).border(2.dp, Color.White.copy(alpha = 0.75f), shape))
        }
    }
}

/** Névjegy megnyitása telefonszám alapján (az alapértelmezett névjegyappban, pl. FlowContacts). */
fun openContactForNumber(context: Context, number: String) {
    runCatching {
        val lookup = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
        val id = context.contentResolver.query(lookup, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getLong(0) else null }
        val intent = if (id != null) {
            Intent(Intent.ACTION_VIEW, Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, id.toString()))
        } else {
            Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                .putExtra(ContactsContract.Intents.Insert.PHONE, number)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}


/** Szövegmező stílusa a hívás-/csörgésképernyőn: szín, méret (szorzóval), vastagság, betűtípus, dőlt, árnyék. */
fun TextSpec.textStyle(defaultColor: Color, scale: Float = 1f): TextStyle {
    val c = if (color == 0L) defaultColor else Color(color)
    val sz = (size * scale).sp
    return TextStyle(
        color = c,
        fontSize = sz,
        lineHeight = sz * 1.15f,
        fontWeight = FontWeight(weight.w),
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        fontFamily = when (font) {
            TextFont.SANS -> FontFamily.Default
            TextFont.SERIF -> FontFamily.Serif
            TextFont.MONO -> FontFamily.Monospace
            TextFont.CURSIVE -> FontFamily.Cursive
        },
        shadow = when (shadow) {
            TextShadow.NONE -> null
            TextShadow.SOFT -> Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 3f), 10f)
            TextShadow.STRONG -> Shadow(Color.Black.copy(alpha = 0.9f), Offset(0f, 3f), 4f)
            TextShadow.GLOW -> Shadow(c.copy(alpha = 0.9f), Offset.Zero, 22f)
        },
    )
}
