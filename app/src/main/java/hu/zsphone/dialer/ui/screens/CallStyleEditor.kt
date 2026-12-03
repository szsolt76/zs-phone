package hu.zsphone.dialer.ui.screens

import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import hu.zsphone.dialer.data.TextFont
import hu.zsphone.dialer.data.TextShadow
import hu.zsphone.dialer.data.TextSpec
import hu.zsphone.dialer.data.TextWeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import hu.zsphone.dialer.ui.SettingsActionRow
import hu.zsphone.dialer.ui.SettingsColorPicker
import hu.zsphone.dialer.ui.SettingsDivider
import hu.zsphone.dialer.ui.SettingsRadioList
import hu.zsphone.dialer.ui.SettingsSection
import hu.zsphone.dialer.ui.SettingsSliderRow
import hu.zsphone.dialer.ui.SettingsSwitchRow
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
import androidx.compose.material.icons.outlined.PlayCircle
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

/** Az előnézetben megjelenő hívó (névjegyenkénti szerkesztésnél a valódi névjegy). */
data class PreviewCaller(val name: String, val number: String, val photoUri: String?)
val LocalPreviewCaller = androidx.compose.runtime.staticCompositionLocalOf<PreviewCaller?> { null }

/** A valódi hívás-/csörgésképernyő kicsinyítve, minta-adatokkal. */
@Composable
fun CallPreview(style: CallStyle, ring: Boolean, answerStyle: AnswerStyle, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val caller = LocalPreviewCaller.current
    val photo by produceState<String?>(caller?.photoUri, caller) {
        value = caller?.photoUri ?: withContext(Dispatchers.IO) { samplePhoto(context) }
    }
    val fake = CallUi(
        state = if (ring) Call.STATE_RINGING else Call.STATE_ACTIVE,
        number = caller?.number ?: "+36 30 123 4567",
        name = caller?.name ?: "Minta Péter",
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

private val ACTION_COLORS = listOf(
    0xFF21B45B to "Zöld", 0xFF00A6B4 to "Türkiz", 0xFF3E91FF to "Kék", 0xFF7C5CFF to "Lila",
    0xFFEC6EA0 to "Rózsa", 0xFFE53935 to "Piros", 0xFFE86F00 to "Narancs", 0xFF4A5568 to "Grafit",
)
private val GRADIENTS = listOf(
    Triple(0xFF22344A, 0xFF0E1620, "Alap"), Triple(0xFF3C2870, 0xFF0F0C1E, "Lila"), Triple(0xFF14647A, 0xFF080C1A, "Tenger"),
    Triple(0xFF6E2A4A, 0xFF140814, "Bor"), Triple(0xFF2E5A3A, 0xFF0A140E, "Erdő"), Triple(0xFF1E2030, 0xFF08080C, "Éjfél"),
)
private val SOLIDS = listOf(
    0xFF0E1620 to "Éjkék", 0xFF101014 to "Fekete", 0xFF1E2A40 to "Tengerész", 0xFF2A1E40 to "Szilva",
    0xFF1E3A2E to "Fenyő", 0xFF3A1E26 to "Bordó", 0xFF3A3A40 to "Grafit", 0xFF5A4630 to "Mokka",
)
private val TINTS = listOf(
    0L to "Nincs", 0xFF3E91FF to "Kék", 0xFF7C5CFF to "Lila", 0xFFE86F00 to "Narancs",
    0xFF21B45B to "Zöld", 0xFFEC6EA0 to "Rózsa", 0xFF000000 to "Fekete",
)

@Composable
fun CallScreenEditor(
    style: CallStyle,
    ring: Boolean,
    answerStyle: AnswerStyle,
    imageTag: String? = null,
    onChange: (CallStyle) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val look = if (ring) style.ring else style.call
    fun setLook(l: ScreenLook) = onChange(if (ring) style.copy(ring = l, themeId = null) else style.copy(call = l, themeId = null))
    fun setBg(b: BgSpec) = setLook(look.copy(bg = b))

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val path = withContext(Dispatchers.IO) { copyBackground(context, uri, (imageTag?.let { "${it}_" } ?: "") + if (ring) "ring" else "call") }
            if (path != null) setBg(look.bg.copy(kind = BgKind.CUSTOM, customPath = path))
        }
    }
    fun pickImage() = picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            CallPreview(style, ring, answerStyle)
        }

        // ---------- Háttér ----------
        SettingsSection("Háttér") {
            SettingsRadioList(BgKind.entries.map { it.label }, look.bg.kind.ordinal) { i ->
                val k = BgKind.entries[i]
                if (k == BgKind.CUSTOM && look.bg.customPath == null) pickImage() else setBg(look.bg.copy(kind = k))
            }
        }
        when (look.bg.kind) {
            BgKind.BUILTIN -> SettingsSection("Háttérkép") {
                BuiltinPicker(look.bg.builtin) { setBg(look.bg.copy(builtin = it)) }
            }
            BgKind.GRADIENT -> SettingsSection("Színátmenet") {
                GradientPicker(look.bg.color1, look.bg.color2) { a, b -> setBg(look.bg.copy(color1 = a, color2 = b)) }
            }
            BgKind.SOLID -> SettingsSection("Szín") {
                SettingsColorPicker(SOLIDS, look.bg.color1) { setBg(look.bg.copy(color1 = it)) }
            }
            BgKind.CUSTOM -> SettingsSection("Saját kép") {
                SettingsActionRow(Icons.Outlined.AddPhotoAlternate, "Másik kép választása") { pickImage() }
            }
            else -> Unit
        }
        if (look.bg.kind != BgKind.DEFAULT) {
            SettingsSection("Háttér hatásai") {
                if (look.bg.kind in listOf(BgKind.BLURRED_PHOTO, BgKind.BUILTIN, BgKind.CUSTOM)) {
                    SettingsSliderRow("Homályosítás", look.bg.blur, 0, 100, { "$it%" }, "Éles", "Homályos") { setBg(look.bg.copy(blur = it)) }
                    SettingsDivider()
                    SettingsSliderRow("Átlátszóság", look.bg.opacity, 0, 100, { "$it%" }, "Áttetsző", "Teljesen látszik") { setBg(look.bg.copy(opacity = it)) }
                    SettingsDivider()
                }
                SettingsSliderRow("Sötétítés", look.bg.dim, 0, 100, { "$it%" }, "Nincs", "Sötét") { setBg(look.bg.copy(dim = it)) }
            }
            SettingsSection("Színezés") {
                SettingsColorPicker(TINTS, look.bg.tint) { setBg(look.bg.copy(tint = it)) }
            }
        }

        // ---------- Profilkép ----------
        // ---------- Megjelenő információk és szövegstílusok ----------
        SettingsSection("Megjelenő információk") {
            SettingsSwitchRow("Profilkép", null, look.showPhoto) { setLook(look.copy(showPhoto = it)) }
            SettingsDivider()
            SettingsSwitchRow(if (ring) "Állapot („Bejövő hívás”)" else "Állapot és hívásidő", null, look.showStatus) { setLook(look.copy(showStatus = it)) }
            SettingsDivider()
            SettingsSwitchRow("Telefonszám", "Ha a hívó a névjegyek között van", look.showNumber) { setLook(look.copy(showNumber = it)) }
        }
        TextSpecEditor("Név szövege", look.nameStyle, 18..52, "Minta Péter", Color.White) { setLook(look.copy(nameStyle = it)) }
        if (look.showNumber) {
            TextSpecEditor("Telefonszám szövege", look.numberStyle, 10..30, "+36 30 123 4567", Color.White.copy(alpha = 0.7f)) {
                setLook(look.copy(numberStyle = it))
            }
        }
        if (look.showStatus) {
            TextSpecEditor("Állapot szövege", look.statusStyle, 10..30, if (ring) "Bejövő hívás" else "01:23", Color.White.copy(alpha = 0.75f)) {
                setLook(look.copy(statusStyle = it))
            }
        }

        SettingsSection("Profilkép helye") {
            SettingsRadioList(PhotoPlace.entries.map { it.label }, look.photoPlace.ordinal) { setLook(look.copy(photoPlace = PhotoPlace.entries[it])) }
        }
        SettingsSection("Profilkép formája") {
            SettingsRadioList(IconShape.entries.map { it.label }, look.photoShape.ordinal) { setLook(look.copy(photoShape = IconShape.entries[it])) }
        }
        SettingsSection("Profilkép mérete és kerete") {
            SettingsSliderRow("Méret", look.photoSize, 56, 280, { "$it dp" }, "Kicsi", "Nagy") { setLook(look.copy(photoSize = it)) }
            SettingsDivider()
            SettingsRadioList(PhotoFrame.entries.map { "Keret: " + it.label.lowercase() }, look.photoFrame.ordinal) {
                setLook(look.copy(photoFrame = PhotoFrame.entries[it]))
            }
        }

        // ---------- Fogadó- és letevőgomb (közös a két képernyőn) ----------
        val btnTitle = if (ring) "Fogadó- és elutasító gomb" else "Bontás gomb"
        SettingsSection("$btnTitle – forma") {
            SettingsRadioList(ActionShape.entries.map { it.label }, style.actionShape.ordinal) {
                onChange(style.copy(actionShape = ActionShape.entries[it], themeId = null))
            }
        }
        SettingsSection("$btnTitle – méret és stílus") {
            SettingsSliderRow("Méret", style.actionSize, 52, 96, { "$it dp" }, "Kicsi", "Nagy") { onChange(style.copy(actionSize = it, themeId = null)) }
            SettingsDivider()
            SettingsRadioList(ActionLook.entries.map { it.label }, style.actionLook.ordinal) {
                onChange(style.copy(actionLook = ActionLook.entries[it], themeId = null))
            }
        }
        SettingsSection("Ikon és felirat") {
            SettingsRadioList(ActionLabel.entries.map { it.label }, style.actionLabel.ordinal) {
                onChange(style.copy(actionLabel = ActionLabel.entries[it], themeId = null))
            }
        }
        if (ring) {
            SettingsSection("Fogadás színe") {
                SettingsColorPicker(ACTION_COLORS, style.answerColor) { onChange(style.copy(answerColor = it, themeId = null)) }
            }
        }
        SettingsSection(if (ring) "Elutasítás színe" else "Bontás színe") {
            SettingsColorPicker(ACTION_COLORS, style.endColor) { onChange(style.copy(endColor = it, themeId = null)) }
        }

        if (ring) {
            SettingsSection("Gyors gombok") {
                SettingsSwitchRow("Üzenet küldése", "Elutasítja a hívást és üzenetet ír a hívónak", style.quickMessage) {
                    onChange(style.copy(quickMessage = it))
                }
            }
        } else {
            SettingsSection("Oszlopok") {
                SettingsRadioList(listOf("3 oszlop", "4 oszlop"), if (style.columns == 4) 1 else 0) { onChange(style.copy(columns = 3 + it)) }
            }
            SettingsSection("Gombok sorrendje") {
                style.buttons.forEachIndexed { i, b ->
                    if (i > 0) SettingsDivider()
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 4.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(b.label, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons.moved(i, -1))) }, enabled = i > 0) {
                            Icon(Icons.Filled.KeyboardArrowUp, "Fel")
                        }
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons.moved(i, 1))) }, enabled = i < style.buttons.lastIndex) {
                            Icon(Icons.Filled.KeyboardArrowDown, "Le")
                        }
                        IconButton(onClick = { onChange(style.copy(buttons = style.buttons - b)) }, enabled = style.buttons.size > 1) {
                            Icon(Icons.Outlined.RemoveCircleOutline, "Eltávolítás", tint = Color(0xFFE53935))
                        }
                    }
                }
            }
            val missing = CallButton.entries.filter { it !in style.buttons }
            if (missing.isNotEmpty()) {
                SettingsSection("Gomb hozzáadása") {
                    missing.forEachIndexed { i, b ->
                        if (i > 0) SettingsDivider()
                        SettingsActionRow(Icons.Filled.Add, b.label) { onChange(style.copy(buttons = style.buttons + b)) }
                    }
                }
            }
        }

        // a két képernyő összehangolása
        SettingsSection("Összehangolás") {
            SettingsActionRow(
                Icons.Outlined.ContentCopy,
                if (ring) "Háttér és profilkép másolása a hívásképernyőre" else "Háttér és profilkép másolása a csörgésképernyőre",
            ) { onChange(if (ring) style.copy(call = style.ring) else style.copy(ring = style.call)) }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Beépített háttérképek választója (rács, a kiválasztott kiemelt kerettel és pipával). */
@Composable
private fun BuiltinPicker(selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.padding(8.dp)) {
        BuiltinBackgrounds.all.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (id, label) ->
                    val sel = selected == id
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onSelect(id) }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BackgroundThumb(
                                BgSpec(kind = BgKind.BUILTIN, builtin = id, blur = 0, dim = 0), null,
                                Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(14.dp)).then(
                                    if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier
                                ),
                            )
                            if (sel) Box(
                                Modifier.size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            label, fontSize = 12.sp, maxLines = 1,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun GradientPicker(c1: Long, c2: Long, onSelect: (Long, Long) -> Unit) {
    Column(Modifier.padding(8.dp)) {
        GRADIENTS.chunked(3).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { (a, b, label) ->
                    val sel = c1 == a && c2 == b
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { onSelect(a, b) }.padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(Color(a), Color(b))))
                                .then(if (sel) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (sel) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            label, fontSize = 12.sp,
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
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

private val TEXT_COLORS = listOf(
    0L to "Alap", 0xFFFFFFFF to "Fehér", 0xFFFFD54F to "Arany", 0xFF8EC5FF to "Égkék",
    0xFF7EE0A6 to "Menta", 0xFFFF9EB5 to "Rózsa", 0xFFFFB074 to "Barack", 0xFFB9A6FF to "Levendula",
)

/** Egy szövegmező stílusa: élő minta (koppintásra lenyílik), szín, méret, vastagság, betűtípus, dőlt, árnyék. */
@Composable
private fun TextSpecEditor(
    title: String,
    spec: TextSpec,
    sizes: IntRange,
    sample: String,
    defaultColor: Color,
    onChange: (TextSpec) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    SettingsSection(title) {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF22344A), Color(0xFF0E1620))))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(sample, style = spec.textStyle(defaultColor, scale = minOf(1f, 30f / spec.size)), maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                if (open) "Bezárás" else "Szerkesztés",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        if (open) {
            SettingsDivider()
            SettingsColorPicker(TEXT_COLORS, spec.color) { onChange(spec.copy(color = it)) }
            SettingsDivider()
            SettingsSliderRow("Méret", spec.size, sizes.first, sizes.last, { "$it sp" }, "Kisebb", "Nagyobb") { onChange(spec.copy(size = it)) }
            SettingsDivider()
            SettingsRadioList(TextWeight.entries.map { "Betűvastagság: " + it.label.lowercase() }, spec.weight.ordinal) {
                onChange(spec.copy(weight = TextWeight.entries[it]))
            }
            SettingsDivider()
            SettingsRadioList(TextFont.entries.map { "Betűtípus: " + it.label.lowercase() }, spec.font.ordinal) {
                onChange(spec.copy(font = TextFont.entries[it]))
            }
            SettingsDivider()
            SettingsSwitchRow("Dőlt betű", null, spec.italic) { onChange(spec.copy(italic = it)) }
            SettingsDivider()
            SettingsRadioList(TextShadow.entries.map { "Árnyék: " + it.label.lowercase() }, spec.shadow.ordinal) {
                onChange(spec.copy(shadow = TextShadow.entries[it]))
            }
        }
    }
}

