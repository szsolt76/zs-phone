package hu.zsphone.dialer.ui.screens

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Block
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
) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val groups = remember(entries) { entries.groupBy { dayLabel(it.date) }.toList() }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp + LocalNavOverlay.current),
    ) {
        item { LargeTitle("Előzmények") }
        if (entries.isEmpty()) {
            item {
                Text(
                    "Nincsenek hívások",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(40.dp),
                )
            }
        }
        groups.forEach { (label, list) ->
            item(key = "h_$label") { SectionLabel(label) }
            itemsIndexed(list, key = { _, e -> e.id }) { i, e ->
                Column(Modifier.groupedCard(i, list.size)) {
                    SwipeActions(
                        enabled = swipeEnabled && e.number.isNotBlank(),
                        onCall = { CallActions.placeCall(context, e.number) },
                        onMessage = { CallActions.sendSms(context, e.number) },
                    ) {
                        RecentRow(
                            e,
                            expanded = expanded == e.id,
                            onClick = { expanded = if (expanded == e.id) null else e.id },
                        )
                    }
                    AnimatedVisibility(expanded == e.id) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 64.dp, end = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ActionChip(Icons.Outlined.Call, "Hívás", OneUi.CallGreen) { CallActions.placeCall(context, e.number) }
                            ActionChip(Icons.AutoMirrored.Outlined.Message, "Üzenet", MaterialTheme.colorScheme.primary) { CallActions.sendSms(context, e.number) }
                            if (e.name == null) {
                                ActionChip(Icons.Outlined.PersonAdd, "Mentés", MaterialTheme.colorScheme.primary) { CallActions.addContact(context, e.number) }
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
}

@Composable
private fun RecentRow(e: CallLogEntry, expanded: Boolean, onClick: () -> Unit) {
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
        Avatar(e.name, e.name ?: e.number, photoUri = e.photoUri)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                e.name ?: e.number.ifEmpty { "Ismeretlen" },
                fontSize = 17.sp,
                color = if (missed) OneUi.Missed else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (e.name != null) e.number else "",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, label, tint = tint, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
