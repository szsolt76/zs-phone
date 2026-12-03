package hu.zsphone.dialer.data

import hu.zsphone.dialer.ui.BgKind
import hu.zsphone.dialer.ui.BgSpec
import hu.zsphone.dialer.ui.IconShape
import org.json.JSONArray
import org.json.JSONObject

/** A hívásképernyő szerkeszthető gombjai. */
enum class CallButton(val label: String) {
    SPEAKER("Hangszóró"),
    MUTE("Némítás"),
    KEYPAD("Billentyűzet"),
    HOLD("Tartás"),
    BLUETOOTH("Bluetooth"),
    ADD_CALL("Hívás hozzáad."),
    MESSAGE("Üzenet"),
    CONTACT("Névjegy"),
}

/** A profilkép helye a hívás-/csörgésképernyőn. */
enum class PhotoPlace(val label: String) {
    TOP("Felül"),
    CENTER("Középen"),
    TOP_LEFT("Bal felül"),
    HALF("Fél képernyő"),
    FULL("Teljes"),
}

enum class PhotoFrame(val label: String) { NONE("Nincs"), THIN("Vékony"), GLOW("Ragyogó") }

/** A fogadó- és a letevőgomb formája. */
enum class ActionShape(val label: String) { CIRCLE("Kör"), SQUIRCLE("Squircle"), ROUNDED("Lekerekített"), PILL("Széles") }

enum class ActionLabel(val label: String) { ICON("Kagyló"), ICON_TEXT("Kagyló + szöveg"), TEXT("Csak szöveg") }

enum class ActionLook(val label: String) { SOLID("Tömör"), DEPTH("3D"), GLASS("Üveg"), OUTLINE("Körvonal") }

enum class TextWeight(val label: String, val w: Int) {
    THIN("Vékony", 200), LIGHT("Könnyed", 300), NORMAL("Normál", 400), MEDIUM("Közepes", 500), BOLD("Félkövér", 700),
}

enum class TextFont(val label: String) { SANS("Alap (talpatlan)"), SERIF("Talpas"), MONO("Írógép"), CURSIVE("Kézírásos") }

enum class TextShadow(val label: String) { NONE("Nincs"), SOFT("Lágy"), STRONG("Erős"), GLOW("Ragyogás") }

/** Egy szövegmező (név, szám, állapot) megjelenése. [color] 0 = alapértelmezett (fehér). */
data class TextSpec(
    val color: Long = 0,
    val size: Int = 16,
    val weight: TextWeight = TextWeight.NORMAL,
    val font: TextFont = TextFont.SANS,
    val italic: Boolean = false,
    val shadow: TextShadow = TextShadow.NONE,
) {
    fun toJson(): JSONObject = JSONObject().put("color", color).put("size", size).put("weight", weight.name)
        .put("font", font.name).put("italic", italic).put("shadow", shadow.name)

    companion object {
        fun fromJson(o: JSONObject?, def: TextSpec): TextSpec {
            if (o == null) return def
            return TextSpec(
                color = o.optLong("color", def.color),
                size = o.optInt("size", def.size).coerceIn(10, 56),
                weight = enumOr(o.optString("weight"), def.weight),
                font = enumOr(o.optString("font"), def.font),
                italic = o.optBoolean("italic", def.italic),
                shadow = enumOr(o.optString("shadow"), def.shadow),
            )
        }
        val NAME = TextSpec(size = 34, weight = TextWeight.LIGHT)
        val NUMBER = TextSpec(size = 16)
        val STATUS = TextSpec(size = 16)
    }
}

/** Egy képernyő (hívás vagy csörgés) megjelenése: háttér, profilkép, megjelenő mezők és szövegstílusok. */
data class ScreenLook(
    val bg: BgSpec = BgSpec(),
    val photoPlace: PhotoPlace = PhotoPlace.CENTER,
    val photoShape: IconShape = IconShape.CIRCLE,
    val photoSize: Int = 120,
    val photoFrame: PhotoFrame = PhotoFrame.NONE,
    val showStatus: Boolean = true,
    val showNumber: Boolean = true,
    val showPhoto: Boolean = true,
    val nameStyle: TextSpec = TextSpec.NAME,
    val numberStyle: TextSpec = TextSpec.NUMBER,
    val statusStyle: TextSpec = TextSpec.STATUS,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("bg", bg.toJson()).put("place", photoPlace.name).put("shape", photoShape.name)
        .put("size", photoSize).put("frame", photoFrame.name)
        .put("showStatus", showStatus).put("showNumber", showNumber).put("showPhoto", showPhoto)
        .put("nameStyle", nameStyle.toJson()).put("numberStyle", numberStyle.toJson()).put("statusStyle", statusStyle.toJson())

    companion object {
        fun fromJson(o: JSONObject?): ScreenLook {
            if (o == null) return ScreenLook()
            return ScreenLook(
                bg = BgSpec.fromJson(o.optJSONObject("bg")),
                photoPlace = enumOr(o.optString("place"), PhotoPlace.CENTER),
                photoShape = enumOr(o.optString("shape"), IconShape.CIRCLE),
                photoSize = o.optInt("size", 120).coerceIn(56, 280),
                photoFrame = enumOr(o.optString("frame"), PhotoFrame.NONE),
                showStatus = o.optBoolean("showStatus", true),
                showNumber = o.optBoolean("showNumber", true),
                showPhoto = o.optBoolean("showPhoto", true),
                nameStyle = TextSpec.fromJson(o.optJSONObject("nameStyle"), TextSpec.NAME),
                numberStyle = TextSpec.fromJson(o.optJSONObject("numberStyle"), TextSpec.NUMBER),
                statusStyle = TextSpec.fromJson(o.optJSONObject("statusStyle"), TextSpec.STATUS),
            )
        }
    }
}

/** A hívás- és a csörgésképernyő teljes, testreszabott stílusa. */
data class CallStyle(
    val call: ScreenLook = ScreenLook(),
    val ring: ScreenLook = ScreenLook(),
    val buttons: List<CallButton> = DEFAULT_BUTTONS,
    val columns: Int = 3,
    val actionShape: ActionShape = ActionShape.CIRCLE,
    val actionSize: Int = 72,
    val answerColor: Long = 0xFF21B45B,
    val endColor: Long = 0xFFE53935,
    val actionLabel: ActionLabel = ActionLabel.ICON,
    val actionLook: ActionLook = ActionLook.SOLID,
    val quickMessage: Boolean = true,
    val quickReminder: Boolean = true,
    val themeId: String? = null,
) {
    fun toJson(): String = JSONObject()
        .put("call", call.toJson()).put("ring", ring.toJson())
        .put("buttons", JSONArray(buttons.map { it.name })).put("cols", columns)
        .put("aShape", actionShape.name).put("aSize", actionSize)
        .put("aColor", answerColor).put("eColor", endColor)
        .put("aLabel", actionLabel.name).put("aLook", actionLook.name)
        .put("qMsg", quickMessage).put("qRem", quickReminder).put("theme", themeId ?: "")
        .toString()

    companion object {
        val DEFAULT_BUTTONS = listOf(
            CallButton.SPEAKER, CallButton.MUTE, CallButton.KEYPAD,
            CallButton.HOLD, CallButton.BLUETOOTH, CallButton.ADD_CALL,
        )

        fun fromJson(raw: String?): CallStyle? {
            if (raw.isNullOrBlank()) return null
            return runCatching {
                val o = JSONObject(raw)
                val arr = o.optJSONArray("buttons")
                val buttons = if (arr == null) DEFAULT_BUTTONS
                else (0 until arr.length()).mapNotNull { i -> runCatching { CallButton.valueOf(arr.getString(i)) }.getOrNull() }
                CallStyle(
                    call = ScreenLook.fromJson(o.optJSONObject("call")),
                    ring = ScreenLook.fromJson(o.optJSONObject("ring")),
                    buttons = buttons.distinct(),
                    columns = o.optInt("cols", 3).coerceIn(3, 4),
                    actionShape = enumOr(o.optString("aShape"), ActionShape.CIRCLE),
                    actionSize = o.optInt("aSize", 72).coerceIn(52, 96),
                    answerColor = o.optLong("aColor", 0xFF21B45B),
                    endColor = o.optLong("eColor", 0xFFE53935),
                    actionLabel = enumOr(o.optString("aLabel"), ActionLabel.ICON),
                    actionLook = enumOr(o.optString("aLook"), ActionLook.SOLID),
                    quickMessage = o.optBoolean("qMsg", true),
                    quickReminder = o.optBoolean("qRem", true),
                    themeId = o.optString("theme").ifBlank { null },
                )
            }.getOrNull()
        }

        /** Első indításkor a korábbi „Hívásképernyő kép” beállításból. */
        fun fromLegacy(photo: InCallPhoto, glass: Boolean): CallStyle {
            val look = when (photo) {
                InCallPhoto.ICON -> ScreenLook(photoSize = 96)
                InCallPhoto.SMALL -> ScreenLook()
                InCallPhoto.LARGE -> ScreenLook(photoShape = IconShape.ROUNDED, photoSize = 240)
                InCallPhoto.FULLSCREEN -> ScreenLook(photoPlace = PhotoPlace.FULL)
                InCallPhoto.HALF -> ScreenLook(photoPlace = PhotoPlace.HALF)
            }
            val bg = if (glass) BgSpec(kind = BgKind.BLURRED_PHOTO, blur = 90, dim = 35) else BgSpec()
            return CallStyle(
                call = look.copy(bg = bg), ring = look.copy(bg = bg),
                actionLook = if (glass) ActionLook.GLASS else ActionLook.SOLID,
            )
        }
    }
}

private inline fun <reified E : Enum<E>> enumOr(name: String?, def: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: def

/** Előre elkészített hívás-/csörgésképernyő témák (háttérképesek is). */
object CallThemes {
    data class Theme(val id: String, val name: String, val hasImage: Boolean, val apply: (CallStyle) -> CallStyle)

    private fun img(id: String, blur: Int = 12, dim: Int = 25) = BgSpec(kind = BgKind.BUILTIN, builtin = id, blur = blur, dim = dim)

    val all: List<Theme> = listOf(
        Theme("SUNSET", "Naplemente", true) { s ->
            val look = ScreenLook(img("SUNSET"), PhotoPlace.CENTER, IconShape.CIRCLE, 132, PhotoFrame.GLOW)
            s.copy(call = look, ring = look, actionShape = ActionShape.PILL, actionLabel = ActionLabel.ICON_TEXT,
                actionLook = ActionLook.DEPTH, answerColor = 0xFF21B45B, endColor = 0xFFE53935, themeId = "SUNSET")
        },
        Theme("OCEAN", "Óceán", true) { s ->
            val look = ScreenLook(img("OCEAN", 6, 20), PhotoPlace.CENTER, IconShape.CIRCLE, 128, PhotoFrame.THIN)
            s.copy(call = look, ring = look, actionShape = ActionShape.CIRCLE, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.GLASS, answerColor = 0xFF00A6B4, endColor = 0xFFE53935, themeId = "OCEAN")
        },
        Theme("FOREST", "Erdő", true) { s ->
            val look = ScreenLook(img("FOREST", 8, 30), PhotoPlace.TOP_LEFT, IconShape.SQUIRCLE, 96, PhotoFrame.NONE)
            s.copy(call = look, ring = look.copy(photoPlace = PhotoPlace.CENTER, photoSize = 140),
                actionShape = ActionShape.SQUIRCLE, actionLabel = ActionLabel.ICON, actionLook = ActionLook.DEPTH,
                answerColor = 0xFF2E8C5A, endColor = 0xFFD84A3A, themeId = "FOREST")
        },
        Theme("AURORA", "Sarki fény", true) { s ->
            val look = ScreenLook(img("AURORA", 4, 10), PhotoPlace.CENTER, IconShape.CIRCLE, 128, PhotoFrame.GLOW)
            s.copy(call = look, ring = look, actionShape = ActionShape.CIRCLE, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.GLASS, answerColor = 0xFF3CC8A0, endColor = 0xFFE5486A, themeId = "AURORA")
        },
        Theme("CITY", "Városi éj", true) { s ->
            val look = ScreenLook(img("CITY", 6, 20), PhotoPlace.TOP, IconShape.ROUNDED, 120, PhotoFrame.THIN)
            s.copy(call = look, ring = look, actionShape = ActionShape.ROUNDED, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.DEPTH, answerColor = 0xFF7C5CFF, endColor = 0xFFE53935, themeId = "CITY")
        },
        Theme("BOKEH", "Bokeh", true) { s ->
            val look = ScreenLook(img("BOKEH", 0, 10), PhotoPlace.HALF, IconShape.CIRCLE, 120, PhotoFrame.NONE)
            s.copy(call = look, ring = look, actionShape = ActionShape.PILL, actionLabel = ActionLabel.ICON_TEXT,
                actionLook = ActionLook.SOLID, answerColor = 0xFFEC6EA0, endColor = 0xFF8E3A59, themeId = "BOKEH")
        },
        Theme("GLASSY", "Liquid Glass", true) { s ->
            val look = ScreenLook(img("GLASSY", 0, 15), PhotoPlace.CENTER, IconShape.SQUIRCLE, 132, PhotoFrame.THIN)
            s.copy(call = look, ring = look, actionShape = ActionShape.CIRCLE, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.GLASS, answerColor = 0xFF3E91FF, endColor = 0xFFE53935, themeId = "GLASSY")
        },
        Theme("MIDNIGHT", "Éjfél", false) { s ->
            val bg = BgSpec(kind = BgKind.GRADIENT, color1 = 0xFF1E2030, color2 = 0xFF08080C, dim = 0)
            val look = ScreenLook(bg, PhotoPlace.CENTER, IconShape.CIRCLE, 120, PhotoFrame.NONE)
            s.copy(call = look, ring = look, actionShape = ActionShape.CIRCLE, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.DEPTH, answerColor = 0xFF21B45B, endColor = 0xFFE53935, themeId = "MIDNIGHT")
        },
        Theme("PHOTO", "Elmosott kép", false) { s ->
            val look = ScreenLook(BgSpec(kind = BgKind.BLURRED_PHOTO, blur = 90, dim = 35), PhotoPlace.CENTER, IconShape.CIRCLE, 128, PhotoFrame.THIN)
            s.copy(call = look, ring = look, actionShape = ActionShape.CIRCLE, actionLabel = ActionLabel.ICON,
                actionLook = ActionLook.GLASS, themeId = "PHOTO")
        },
        Theme("CLASSIC", "Klasszikus", false) { s ->
            CallStyle(buttons = s.buttons, columns = s.columns, quickMessage = s.quickMessage, quickReminder = s.quickReminder, themeId = "CLASSIC")
        },
    )
}
