package hu.zsphone.dialer.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.zsphone.dialer.data.Contact
import hu.zsphone.dialer.data.ContactsRepository
import hu.zsphone.dialer.data.FavoritesView
import hu.zsphone.dialer.data.matchKey
import hu.zsphone.dialer.telecom.CallActions
import hu.zsphone.dialer.ui.Avatar
import hu.zsphone.dialer.ui.LargeTitle
import hu.zsphone.dialer.ui.RowDivider
import hu.zsphone.dialer.ui.SectionLabel
import hu.zsphone.dialer.ui.groupedCard
import hu.zsphone.dialer.ui.theme.OneUi
import java.text.Normalizer

private fun letterOf(name: String): String {
    val ch = name.trim().firstOrNull() ?: return "#"
    if (!ch.isLetter()) return "#"
    // Á -> A, É -> E stb. a csoportosításhoz
    return Normalizer.normalize(ch.uppercase(), Normalizer.Form.NFD).first().toString()
}

@Composable
fun ContactsScreen(
    contacts: List<Contact>,
    showFavorites: Boolean = true,
    favoritesView: FavoritesView = FavoritesView.GRID,
    onFavoritesViewChange: (FavoritesView) -> Unit = {},
    onChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<Long?>(null) }

    val filtered = remember(query, contacts) {
        val q = query.trim()
        if (q.isEmpty()) contacts
        else {
            val digits = matchKey(q)
            contacts.filter { c ->
                c.name.contains(q, ignoreCase = true) ||
                    (digits.length >= 2 && digits.all { it.isDigit() } && c.numbers.any { matchKey(it).contains(digits) })
            }
        }
    }
    val favorites = remember(contacts) { contacts.filter { it.starred } }
    val groups = remember(filtered) { filtered.groupBy { letterOf(it.name) }.toList() }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item { LargeTitle("Névjegyek", "${contacts.size} névjegy") }
        item {
            Row(
                Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Keresés") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = OneUi.CardShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { CallActions.addContact(context, "") }) {
                    Icon(Icons.Outlined.Add, "Új névjegy", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        // ---- Kedvencek ----
        if (showFavorites && query.isBlank() && favorites.isNotEmpty()) {
            item(key = "fav_header") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 16.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Kedvencek", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    val grid = favoritesView == FavoritesView.GRID
                    IconButton(onClick = {
                        onFavoritesViewChange(if (grid) FavoritesView.LIST else FavoritesView.GRID)
                    }) {
                        Icon(
                            if (grid) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            if (grid) "Lista nézet" else "Ikon nézet",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (favoritesView == FavoritesView.GRID) {
                item(key = "fav_grid") { FavoritesGrid(favorites) { CallActions.placeCall(context, it.numbers.first()) } }
            } else {
                itemsIndexed(favorites, key = { _, c -> "fav_${c.id}" }) { i, c ->
                    Column(Modifier.groupedCard(i, favorites.size)) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { CallActions.placeCall(context, c.numbers.first()) }
                                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(c.name, c.id.toString())
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.name, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(c.numbers.first(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { CallActions.sendSms(context, c.numbers.first()) }) {
                                Icon(Icons.AutoMirrored.Outlined.Message, "Üzenet", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { CallActions.placeCall(context, c.numbers.first()) }) {
                                Icon(Icons.Outlined.Call, "Hívás", tint = OneUi.CallGreen)
                            }
                        }
                        if (i < favorites.size - 1) RowDivider()
                    }
                }
            }
        }

        // ---- Összes névjegy ----
        groups.forEach { (letter, list) ->
            item(key = "h_$letter") { SectionLabel(letter) }
            itemsIndexed(list, key = { _, c -> c.id }) { i, c ->
                Column(Modifier.groupedCard(i, list.size)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { expanded = if (expanded == c.id) null else c.id }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(c.name, c.id.toString())
                        Spacer(Modifier.width(14.dp))
                        Text(
                            c.name, fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (c.starred) {
                            Icon(Icons.Filled.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                        }
                    }
                    AnimatedVisibility(expanded == c.id) {
                        Column(Modifier.padding(start = 64.dp, end = 12.dp, bottom = 12.dp)) {
                            c.numbers.forEach { n ->
                                Text(n, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 10.dp, bottom = 6.dp))
                            }
                            val first = c.numbers.first()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                ActionChip(Icons.Outlined.Call, "Hívás", OneUi.CallGreen) { CallActions.placeCall(context, first) }
                                ActionChip(Icons.AutoMirrored.Outlined.Message, "Üzenet", MaterialTheme.colorScheme.primary) { CallActions.sendSms(context, first) }
                                ActionChip(
                                    if (c.starred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    "Kedvenc", Color(0xFFFFB300),
                                ) {
                                    ContactsRepository.setStarred(context, c.id, !c.starred)
                                    onChanged()
                                }
                                ActionChip(Icons.Outlined.AccountCircle, "Adatok", MaterialTheme.colorScheme.onSurfaceVariant) { CallActions.openContact(context, c.id) }
                            }
                        }
                    }
                    if (i < list.size - 1) RowDivider()
                }
            }
        }
    }
}

/** Ikonos kedvenc-nézet: 4 oszlopos rács nagy avatarokkal, koppintásra hív. */
@Composable
private fun FavoritesGrid(favorites: List<Contact>, onClick: (Contact) -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 12.dp)
            .fillMaxWidth()
            .clip(OneUi.CardShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(vertical = 12.dp, horizontal = 4.dp)
    ) {
        favorites.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { c ->
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(OneUi.CardShape)
                            .clickable { onClick(c) }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box {
                            Avatar(c.name, c.id.toString(), 58.dp)
                            Box(
                                Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(OneUi.CallGreen),
                                contentAlignment = Alignment.Center,
                            ) { Icon(Icons.Outlined.Call, null, tint = Color.White, modifier = Modifier.size(12.dp)) }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            c.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
