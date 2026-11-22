package hu.zsphone.dialer.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.Call
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.ActionLabel
import hu.zsphone.dialer.data.ActionLook
import hu.zsphone.dialer.data.ActionShape
import hu.zsphone.dialer.data.AnswerStyle
import hu.zsphone.dialer.data.CallButton
import hu.zsphone.dialer.data.CallStyle
import hu.zsphone.dialer.data.CallThemes
import hu.zsphone.dialer.data.PhotoFrame
import hu.zsphone.dialer.data.PhotoPlace
import hu.zsphone.dialer.data.ScreenLook
import hu.zsphone.dialer.telecom.CallUi
import hu.zsphone.dialer.ui.BgKind
import hu.zsphone.dialer.ui.BgSpec
import hu.zsphone.dialer.ui.BackgroundThumb
import hu.zsphone.dialer.ui.BuiltinBackgrounds
import hu.zsphone.dialer.ui.IconShape
import hu.zsphone.dialer.ui.surfaceCard
import hu.zsphone.dialer.ui.toShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// ======================================================================
// Előnézet
// ======================================================================

/** A valódi hívás-/csörgésképernyő kicsinyítve, minta-adatokkal. */
@Composable
fun CallPreview(style: CallStyle, ring: Boolean, answerStyle: AnswerStyle, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val photo by produceState<String?>(null) { value = withContext(Dispatchers.IO) { samplePhoto(context) } }
    val fake = CallUi(
        state = if (ring) Call.STATE_RINGING else Call.STATE_ACTIVE,
        number = "+36 30 123 4567",
        name = "Minta Péter",
        connectTimeMillis = System.currentTimeMillis() - 83_000,
        canHold = true,
        callCount = 1,
        photoUri = photo,
    )
    Box(
        modifier
            .size(200.dp, 412.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .requiredSize(360.dp, 740.dp)
                .graphicsLayer { scaleX = 200f / 360f; scaleY = 412f / 740f },
        ) {
            CompositionLocalProvider(LocalCallStyle provides style) {
                InCallScreen(
                    ui = fake, ended = false, audio = null,
                    onAnswer = {}, onReject = {}, onHangup = {}, onMute = {}, onSpeaker = {},
                    onBluetooth = {}, onHold = {}, onDtmf = {}, onAddCall = {},
                    answerStyle = answerStyle,
                )
            }
        }
    }
}

/** Az első névjegykép a telefonról (hogy az előnézet a fél/teljes képernyős képet is mutassa). */
private fun samplePhoto(context: Context): String? = runCatching {
    context.contentResolver.query(
        ContactsContract.Contacts.CONTENT_URI,
        arrayOf(ContactsContract.Contacts.PHOTO_URI),
        "${ContactsContract.Contacts.PHOTO_URI} IS NOT NULL", null, null,
    )?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
}.getOrNull()

// ======================================================================
// Témák
// ======================================================================

@Composable
fun CallThemesContent(style: CallStyle, answerStyle: AnswerStyle, onChange: (CallStyle) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        Text(
            "Egy téma egyszerre állítja be a hátteret, a gombokat és a profilképet. Utána minden tovább szerkeszthető.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            CallPreview(style, ring = true, answerStyle = answerStyle)
        }
        Spacer(Modifier.height(16.dp))
        CallThemes.all.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { t ->
                    val preview = t.apply(style)
                    val sel = style.themeId == t.id
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onChange(t.apply(style)) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                                    else Modifier
                                ),
                        ) {
                            BackgroundThumb(preview.ring.bg, null, Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 30.dp)
                                    .size(36.dp)
                                    .clip(preview.ring.photoShape.toShape())
                                    .background(Color(0xFFE5884E))
                            )
                            Row(
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                listOf(preview.endColor, preview.answerColor).forEach { c ->
                                    val pill = preview.actionShape == ActionShape.PILL
                                    Box(
                                        Modifier
                                            .size(if (pill) 34.dp else 22.dp, if (pill) 16.dp else 22.dp)
                                            .clip(preview.actionShape.toShape())
                                            .background(Color(c))
                                    )
                                }
                            }
                            if (t.hasImage) {
                                Box(
                                    Modifier.align(Alignment.TopStart).padding(6.dp).clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.55f)).padding(horizontal = 5.dp, vertical = 2.dp)
                                ) { Text("kép", fontSize = 9.sp, color = Color.White) }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            t.name, fontSize = 13.sp, textAlign = TextAlign.Center,
                            fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ======================================================================
// Szerkesztő
// ======================================================================

private val SWATCHES = listOf(
    0xFF21B45B, 0xFF00A6B4, 0xFF3E91FF, 0xFF7C5CFF, 0xFFEC6EA0, 0xFFE53935, 0xFFE86F00, 0xFF4A5568, 0xFFF2F2F2,
)
private val GRADIENTS = listOf(
    0xFF22344A to 0xFF0E1620, 0xFF3C2870 to 0xFF0F0C1E, 0xFF14647A to 0xFF080C1A,
    0xFF6E2A4A to 0xFF140814, 0xFF2E5A3A to 0xFF0A140E, 0xFF1E2030 to 0xFF08080C,
)
private val TINTS = listOf(0L, 0xFF3E91FF, 0xFF7C5CFF, 0xFFE86F00, 0xFF21B45B, 0xFF000000)

@Composable
fun CallScreenEditor(style: CallStyle, ring: Boolean, answerStyle: AnswerStyle, onChange: (CallStyle) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val look = if (ring) style.ring else style.call
    fun setLook(l: ScreenLook) = onChange(if (ring) style.copy(ring = l, themeId = null) else style.copy(call = l, themeId = null))
    fun setBg(b: BgSpec) = setLook(look.copy(bg = b))

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { copyBackground(context, uri, if (ring) "ring" else "call") }
            if (path != null) setBg(look.bg.copy(kind = BgKind.CUSTOM, customPath = path))
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            CallPreview(style, ring, answerStyle)
        }

        // ---------- Háttér ----------
        EditorSection("Háttér") {
            ChipRow(BgKind.entries.map { it.label }, look.bg.kind.ordinal) { i ->
                val k = BgKind.entries[i]
                if (k == BgKind.CUSTOM && look.bg.customPath == null) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } else setBg(look.bg.copy(kind = k))
            }
            when (look.bg.kind) {
                BgKind.BUILTIN -> {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        BuiltinBackgrounds.all.forEach { (id, label) ->
                            val sel = look.bg.builtin == id
                            Column(
                                Modifier.padding(end = 10.dp).clickable { setBg(look.bg.copy(builtin = id)) },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                BackgroundThumb(
                                    BgSpec(kind = BgKind.BUILTIN, builtin = id, blur = 0, dim = 0), null,
                                    Modifier.size(64.dp, 96.dp).clip(RoundedCornerShape(12.dp)).then(
                                        if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier
                                    ),
                                )
                                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                BgKind.GRADIENT -> {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
                        GRADIENTS.forEach { (a, b) ->
                            val sel = look.bg.color1 == a && look.bg.color2 == b
                            Box(
                                Modifier
                                    .padding(end = 10.dp)
                                    .size(44.dp, 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.verticalGradient(listOf(Color(a), Color(b))))
                                    .then(if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp)) else Modifier)
                                    .clickable { setBg(look.bg.copy(color1 = a, color2 = b)) }
                            )
                        }
                    }
                }
                BgKind.SOLID -> Swatches(GRADIENTS.map { it.first } + SWATCHES, look.bg.color1) { setBg(look.bg.copy(color1 = it)) }
                BgKind.CUSTOM -> {
                    Row(
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).clip(RoundedCornerShape(14.dp))
                            .clickable { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Másik kép választása", color = MaterialTheme.colorScheme.primary, fontSize = 15.sp)
                    }
                }
                else -> Unit
            }
            if (look.bg.kind in listOf(BgKind.BLURRED_PHOTO, BgKind.BUILTIN, BgKind.CUSTOM)) {
                PercentSlider("Homályosítás", look.bg.blur) { setBg(look.bg.copy(blur = it)) }
                PercentSlider("Átlátszóság", look.bg.opacity) { setBg(look.bg.copy(opacity = it)) }
            }
            if (look.bg.kind != BgKind.DEFAULT) {
                PercentSlider("Sötétítés", look.bg.dim) { setBg(look.bg.copy(dim = it)) }
                Label("Színezés")
                Swatches(TINTS, look.bg.tint, allowNone = true) { setBg(look.bg.copy(tint = it)) }
            }
        }

        // ---------- Profilkép ----------
        EditorSection("Profilkép") {
            Label("Hely")
            ChipRow(PhotoPlace.entries.map { it.label }, look.photoPlace.ordinal) { setLook(look.copy(photoPlace = PhotoPlace.entries[it])) }
            Label("Forma")
            ChipRow(IconShape.entries.map { it.label }, look.photoShape.ordinal) { setLook(look.copy(photoShape = IconShape.entries[it])) }
            ValueSlider("Méret", look.photoSize, 56, 280, "${look.photoSize} dp") { setLook(look.copy(photoSize = it)) }
            Label("Keret")
            ChipRow(PhotoFrame.entries.map { it.label }, look.photoFrame.ordinal) { setLook(look.copy(photoFrame = PhotoFrame.entries[it])) }
        }

        // ---------- Fogadó- és letevőgomb (közös a két képernyőn) ----------
        EditorSection(if (ring) "Fogadó- és elutasító gomb" else "Bontás gomb") {
            Label("Forma")
            ChipRow(ActionShape.entries.map { it.label }, style.actionShape.ordinal) { onChange(style.copy(actionShape = ActionShape.entries[it], themeId = null)) }
            ValueSlider("Méret", style.actionSize, 52, 96, "${style.actionSize} dp") { onChange(style.copy(actionSize = it, themeId = null)) }
            Label("Fogadás színe")
            Swatches(SWATCHES, style.answerColor) { onChange(style.copy(answerColor = it, themeId = null)) }
            Label("Elutasítás / bontás színe")
            Swatches(SWATCHES, style.endColor) { onChange(style.copy(endColor = it, themeId = null)) }
            Label("Ikon és felirat")
            ChipRow(ActionLabel.entries.map { it.label }, style.actionLabel.ordinal) { onChange(style.copy(actionLabel = ActionLabel.entries[it], themeId = null)) }
            Label("Stílus")
            ChipRow(ActionLook.entries.map { it.label }, style.actionLook.ordinal) { onChange(style.copy(actionLook = ActionLook.entries[it], themeId = null)) }
        }

        if (ring) {
            EditorSection("Gyors gombok") {
                SwitchLine("Üzenet küldése", "Elutasítja a hívást és üzenetet ír a hívónak", style.quickMessage) {
                    onChange(style.copy(quickMessage = it))
                }
                SwitchLine("Emlékeztető", "Elutasítja a hívást és visszahívási emlékeztetőt tesz az értesítések közé", style.quickReminder) {
                    onChange(style.copy(quickReminder = it))
                }
            }
        } else {
            EditorSection("Gombok") {
                Label("Oszlopok")
                ChipRow(listOf("3 oszlop", "4 oszlop"), if (style.columns == 4) 1 else 0) { onChange(style.copy(columns = 3 + it)) }
                style.buttons.forEachIndexed { i, b ->
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b.label, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons.moved(i, -1))) }, enabled = i > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Fel")
                        }
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons.moved(i, 1))) }, enabled = i < style.buttons.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, "Le")
                        }
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons - b)) }, enabled = style.buttons.size > 1) {
                            Icon(Icons.Filled.Close, "Eltávolítás", tint = Color(0xFFE53935))
                        }
                    }
                }
                val missing = CallButton.entries.filter { it !in style.buttons }
                if (missing.isNotEmpty()) {
                    Label("Hozzáadás")
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) {
                        missing.forEach { b ->
                            Row(
                                Modifier
                                    .padding(end = 8.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                    .clickable { onChange(style.copy(buttons = style.buttons + b)) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(b.label, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }

        // a két képernyő összehangolása
        Text(
            if (ring) "Háttér és profilkép másolása a hívásképernyőre" else "Háttér és profilkép másolása a csörgésképernyőre",
            color = MaterialTheme.colorScheme.primary, fontSize = 15.sp,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onChange(if (ring) style.copy(call = style.ring) else style.copy(ring = style.call)) }
                .padding(8.dp),
        )
        Spacer(Modifier.height(24.dp))
    }
}

private fun <T> List<T>.moved(i: Int, d: Int): List<T> {
    val j = i + d
    if (j !in indices) return this
    return toMutableList().apply { add(j, removeAt(i)) }
}

/** Kiválasztott kép bemásolása (lekicsinyítve) az app saját tárhelyére. */
private fun copyBackground(context: Context, uri: Uri, tag: String): String? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 3200) sample *= 2
    val bmp = context.contentResolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
    } ?: return null
    context.filesDir.listFiles { f -> f.name.startsWith("bg_${tag}_") }?.forEach { it.delete() }
    val f = File(context.filesDir, "bg_${tag}_${System.currentTimeMillis()}.jpg")
    f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
    bmp.recycle()
    f.absolutePath
}.getOrNull()

// ---------- apró építőelemek ----------

@Composable
private fun EditorSection(title: String, content: @Composable () -> Unit) {
    Text(
        title, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 28.dp, top = 18.dp, bottom = 8.dp),
    )
    Column(
        Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .surfaceCard(26.dp)
            .padding(vertical = 8.dp)
    ) { content() }
}

@Composable
private fun Label(text: String) {
    Text(
        text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun ChipRow(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Text(
                o, fontSize = 14.sp,
                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (sel) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun Swatches(colors: List<Long>, selected: Long, allowNone: Boolean = false, onSelect: (Long) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        colors.forEach { c ->
            val sel = c == selected
            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .then(if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(if (c == 0L && allowNone) MaterialTheme.colorScheme.surfaceVariant else Color(c))
                    .border(0.7.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .clickable { onSelect(c) },
                contentAlignment = Alignment.Center,
            ) {
                if (c == 0L && allowNone) Icon(Icons.Filled.Close, "Nincs", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PercentSlider(label: String, value: Int, onValue: (Int) -> Unit) =
    ValueSlider(label, value, 0, 100, "$value%", onValue)

@Composable
private fun ValueSlider(label: String, value: Int, min: Int, max: Int, valueText: String, onValue: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(valueText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValue(it.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )
    }
}

@Composable
private fun SwitchLine(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
