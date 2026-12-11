package hu.zsphone.dialer.ui.screens

import hu.zsphone.dialer.ui.themedBackground
import androidx.compose.runtime.collectAsState
import androidx.compose.material.icons.outlined.Shield
import hu.zsphone.dialer.ui.searchField3d
import hu.zsphone.dialer.ui.searchContainer
import hu.zsphone.dialer.ui.convexIfDepth
import hu.zsphone.dialer.ui.raised
import hu.zsphone.dialer.ui.ActionCircle
import android.provider.CallLog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.text.font.FontWeight
import hu.zsphone.dialer.data.CallLogRepository
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.foldText
import hu.zsphone.dialer.data.matchKey
import hu.zsphone.dialer.data.numberKey
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.CallLogEntry
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.ui.Avatar
import hu.zsphone.dialer.ui.LargeTitle
import hu.zsphone.dialer.ui.LocalNavOverlay
import hu.zsphone.dialer.ui.RowDivider
import hu.zsphone.dialer.ui.SectionLabel
import hu.zsphone.dialer.ui.SwipeActions
import hu.zsphone.dialer.ui.groupedCard
import hu.zsphone.dialer.ui.theme.OneUi
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun dayLabel(millis: Long): String {
    val now = Calendar.getInstance()
    val c = Calendar.getInstance().apply { timeInMillis = millis }
    val sameYear = now.get(Calendar.YEAR) == c.get(Calendar.YEAR)
    val diff = now.get(Calendar.DAY_OF_YEAR) - c.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && diff == 0 -> "Ma"
        sameYear && diff == 1 -> "Tegnap"
        sameYear -> SimpleDateFormat("MMMM d., EEEE", Locale("hu")).format(millis)
        else -> SimpleDateFormat("yyyy. MMMM d.", Locale("hu")).format(millis)
    }
}

private val timeFmt = SimpleDateFormat("HH:mm", Locale("hu"))

@Composable
fun RecentsScreen(
    entries: List<CallLogEntry>,
    onChanged: () -> Unit,
    initiallyExpanded: Long? = null,
    swipeEnabled: Boolean = true,
    initialFilter: CallFilter = CallFilter.ALL,
    contacts: List<Contact> = emptyList(),
) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val spamLog by hu.zsphone.dialer.data.SpamLog.state.collectAsState()
    val spamMarks by hu.zsphone.dialer.data.SpamCore.marked.collectAsState()
    var spamMenuFor by remember { mutableStateOf<CallLogEntry?>(null) }
    var filter by rememberSaveable { mutableStateOf(initialFilter) }
    var query by rememberSaveable { mutableStateOf("") }
    // A hívásnapló gyorsítótárazott képét/nevét az alapértelmezett tárcsázónak kellene kitöltenie,
    // ezért a névjegyekből pótoljuk telefonszám alapján.
    val resolved = remember(entries, contacts) {
        val byKey = HashMap<String, Contact>()
        contacts.forEach { c -> c.numbers.forEach { n -> numberKey(n).takeIf { it.length >= 7 }?.let { byKey.putIfAbsent(it, c) } } }
        entries.map { e ->
            val c = numberKey(e.number).takeIf { it.length >= 7 }?.let { byKey[it] }
            if (c == null) e else e.copy(name = e.name ?: c.name, photoUri = e.photoUri ?: c.photoThumbUri ?: c.photoUri)
        }
    }
    // Csak a még meg nem nézett (új) nem fogadott hívásokat számoljuk; nullázható
    var clearedLocally by remember(entries) { mutableStateOf(false) }
    val missedCount = remember(resolved, clearedLocally) {
        if (clearedLocally) 0 else resolved.count { it.type == CallLog.Calls.MISSED_TYPE && it.isNew }
    }
    val resetMissed = {
        clearedLocally = true
        CallLogRepository.markMissedRead(context)
        onChanged()
    }
    val filtered = remember(resolved, filter, query) {
        val q = query.trim()
        val digits = matchKey(q)
        val folded = foldText(q)
        resolved.filter { e ->
            filter.matches(e.type) && (
                q.isEmpty() ||
                    (e.name?.let { foldText(it).contains(folded) } == true) ||
                    (digits.length >= 2 && digits.all { it.isDigit() } && matchKey(e.number).contains(digits))
                )
        }
    }
    val groups = remember(filtered) { filtered.groupBy { dayLabel(it.date) }.toList() }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .themedBackground(),
        contentPadding = PaddingValues(bottom = 24.dp + LocalNavOverlay.current),
    ) {
        item { LargeTitle("Előzmények") }
        item {
            TextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Keresés", maxLines = 1) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Outlined.Close, "Törlés") }
                },
                singleLine = true,
                shape = OneUi.CardShape,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = searchContainer(MaterialTheme.colorScheme.surface),
                    unfocusedContainerColor = searchContainer(MaterialTheme.colorScheme.surface),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).searchField3d(),
            )
        }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(CallFilter.entries.size) { i ->
                    val f = CallFilter.entries[i]
                    FilterPill(
                        label = f.label,
                        selected = filter == f,
                        badge = if (f == CallFilter.MISSED && missedCount > 0) missedCount else null,
                        onBadgeClick = resetMissed,
                    ) { filter = f; expanded = null }
                }
                if (missedCount > 0) {
                    item {
                        FilterPill(label = "✓ Mind olvasott", selected = false, onClick = resetMissed)
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    if (entries.isEmpty()) "Nincsenek hívások" else "Nincs a szűrésnek megfelelő hívás",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                )
            }
        }
        groups.forEach { (label, list) ->
            item(key = "h_$label") { Box(Modifier.animateItem()) { SectionLabel(label) } }
            itemsIndexed(list, key = { _, e -> e.id }) { i, e ->
                Column(Modifier.animateItem().groupedCard(i, list.size)) {
                    SwipeActions(
                        enabled = swipeEnabled && e.number.isNotBlank(),
                        onCall = { CallActions.placeCall(context, e.number) },
                        onMessage = { CallActions.sendSms(context, e.number) },
                    ) {
                        RecentRow(
                            e,
                            spamReason = if (e.name != null) null
                                else hu.zsphone.dialer.data.SpamLog.reasonFor(spamLog, e.number, e.type, e.date)
                                    ?: if (hu.zsphone.dialer.data.SpamCore.key(e.number).let { it.length >= 6 && it in spamMarks }) "Spamnek jelölve" else null,
                            expanded = expanded == e.id,
                            onClick = { expanded = if (expanded == e.id) null else e.id },
                        )
                    }
                    AnimatedVisibility(expanded == e.id) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 8.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ActionChip(Icons.Outlined.Call, "Hívás", OneUi.CallGreen) { CallActions.placeCall(context, e.number) }
                            ActionChip(Icons.AutoMirrored.Outlined.Message, "Üzenet", MaterialTheme.colorScheme.primary) { CallActions.sendSms(context, e.number) }
                            if (e.name != null) {
                                ActionChip(Icons.Outlined.AccountCircle, "Névjegy", MaterialTheme.colorScheme.primary) { contactNav.openDetailByNumber(e.number) }
                            }
                            if (e.name == null) {
                                ActionChip(Icons.Outlined.PersonAdd, "Mentés", MaterialTheme.colorScheme.primary) { contactNav.openEditor(null, e.number) }
                            }
                            if (e.number.isNotBlank() && e.name == null) {
                                ActionChip(Icons.Outlined.Shield, "Spam", hu.zsphone.dialer.ui.SpamRed) { spamMenuFor = e }
                            }
                            ActionChip(Icons.Outlined.Delete, "Törlés", MaterialTheme.colorScheme.onSurfaceVariant) {
                                hu.zsphone.dialer.data.CallLogRepository.delete(context, e.id)
                                expanded = null
                                onChanged()
                            }
                        }
                    }
                    if (i < list.size - 1) RowDivider()
                }
            }
        }
    }
    spamMenuFor?.let { e ->
        val marked = hu.zsphone.dialer.data.SpamCore.isMarked(e.number)
        val blocked = remember(e) { hu.zsphone.dialer.data.SpamCore.isBlocked(context, e.number) }
        fun toast(t: String) = android.widget.Toast.makeText(context, t, android.widget.Toast.LENGTH_SHORT).show()
        hu.zsphone.dialer.ui.MenuPopup(
            title = e.number,
            items = listOf(
                if (marked) hu.zsphone.dialer.ui.MenuItem("Nem spam") {
                    hu.zsphone.dialer.data.SpamCore.setMarked(context, e.number, false); toast("A szám már nem spam")
                } else hu.zsphone.dialer.ui.MenuItem("Spamnek jelölés", danger = true) {
                    hu.zsphone.dialer.data.SpamCore.setMarked(context, e.number, true); toast("Spamnek jelölve – a következő hívása szűrve lesz")
                },
                if (blocked) hu.zsphone.dialer.ui.MenuItem("Tiltás feloldása") {
                    if (hu.zsphone.dialer.data.SpamCore.unblock(context, e.number)) toast("Tiltás feloldva")
                } else hu.zsphone.dialer.ui.MenuItem("Szám tiltása", danger = true) {
                    toast(if (hu.zsphone.dialer.data.SpamCore.block(context, e.number)) "Szám tiltva (hívás és SMS)" else "A tiltás nem sikerült")
                },
            ),
            onDismiss = { spamMenuFor = null },
        )
    }
}

@Composable
private fun RecentRow(e: CallLogEntry, spamReason: String?, expanded: Boolean, onClick: () -> Unit) {
    val missed = e.type == CallLog.Calls.MISSED_TYPE || e.type == CallLog.Calls.REJECTED_TYPE
    val (icon, tint) = when (e.type) {
        CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Filled.CallMade to OneUi.Outgoing
        CallLog.Calls.MISSED_TYPE, CallLog.Calls.REJECTED_TYPE -> Icons.AutoMirrored.Filled.CallMissed to OneUi.Missed
        CallLog.Calls.BLOCKED_TYPE -> Icons.Filled.Block to OneUi.Missed
        else -> Icons.AutoMirrored.Filled.CallReceived to OneUi.Incoming
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (spamReason != null) hu.zsphone.dialer.ui.SpamAvatar() else Avatar(e.name, e.name ?: e.number, photoUri = e.photoUri)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                e.name ?: e.number.ifEmpty { "Ismeretlen" },
                fontSize = 17.sp,
                color = if (missed || spamReason != null) OneUi.Missed else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (spamReason != null) "Spam – ${spamReason.lowercase()}" else if (e.name != null) e.number else "",
                    fontSize = 13.sp,
                    color = if (spamReason != null) OneUi.Missed else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
        Text(timeFmt.format(e.date), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ActionChip(icon: ImageVector, label: String, tint: Color, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(OneUi.CardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ActionCircle(icon, label, tint, 40.dp, 22.dp)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

enum class CallFilter(val label: String) {
    ALL("Összes"), MISSED("Nem fogadott"), INCOMING("Bejövő"), OUTGOING("Kimenő"), REJECTED("Elutasított");

    fun matches(type: Int): Boolean = when (this) {
        ALL -> true
        MISSED -> type == CallLog.Calls.MISSED_TYPE
        INCOMING -> type == CallLog.Calls.INCOMING_TYPE
        OUTGOING -> type == CallLog.Calls.OUTGOING_TYPE
        REJECTED -> type == CallLog.Calls.REJECTED_TYPE || type == CallLog.Calls.BLOCKED_TYPE
    }
}

/** One UI-szerű szűrő „pirula”, opcionális darabszám-jelvénnyel. */
@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    badge: Int? = null,
    onBadgeClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val bg = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface
    Row(
        Modifier
            .raised(20.dp, if (selected) bg else null, blur = 8.dp, offsetY = 3.dp)
            .clip(CircleShape)
            .background(bg)
            .convexIfDepth(if (selected) 2f else 1f)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Normal else FontWeight.Light)
        if (badge != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(OneUi.Missed)
                    .then(if (onBadgeClick != null) Modifier.clickable(onClick = onBadgeClick) else Modifier)
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) { Text(badge.toString(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Normal) }
        }
    }
}
