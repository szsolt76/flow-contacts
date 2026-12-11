package hu.flowcontacts.ui.screens

import hu.flowcontacts.ui.themedBackground
import hu.flowcontacts.ui.searchField3d
import hu.flowcontacts.ui.searchContainer
import hu.flowcontacts.ui.raised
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.Contact
import hu.flowcontacts.data.ContactsRepository
import hu.flowcontacts.data.FavoriteTap
import hu.flowcontacts.data.FavoritesView
import hu.flowcontacts.data.foldText
import hu.flowcontacts.data.matchKey
import hu.flowcontacts.data.orderedFavorites
import hu.flowcontacts.telecom.CallActions
import hu.flowcontacts.ui.Avatar
import hu.flowcontacts.ui.LargeTitle
import hu.flowcontacts.ui.LocalNavOverlay
import hu.flowcontacts.ui.RowDivider
import hu.flowcontacts.ui.SectionLabel
import hu.flowcontacts.ui.SwipeActions
import hu.flowcontacts.ui.groupedCard
import hu.flowcontacts.ui.theme.OneUi
import java.text.Normalizer

private val StarYellow = Color(0xFFFFB300)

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
    favoriteTap: FavoriteTap = FavoriteTap.CALL,
    favoritesOrder: List<Long> = emptyList(),
    swipeEnabled: Boolean = true,
    onFavoritesViewChange: (FavoritesView) -> Unit = {},
    onFavoritesOrderChange: (List<Long>) -> Unit = {},
    onChanged: () -> Unit = {},
    /** Névjegyek app: a sor érintése az adatlapot nyitja (nem a műveleteket bontja ki). */
    openDetailOnTap: Boolean = false,
) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<Long?>(null) }

    val filtered = remember(query, contacts) {
        val q = query.trim()
        if (q.isEmpty()) contacts
        else {
            val digits = matchKey(q)
            val folded = foldText(q)
            contacts.filter { c ->
                foldText(c.name).contains(folded) ||
                    c.searchText.contains(folded) ||
                    (digits.length >= 2 && digits.all { it.isDigit() } && c.numbers.any { matchKey(it).contains(digits) })
            }
        }
    }
    val favorites = remember(contacts, favoritesOrder) { contacts.filter { it.numbers.isNotEmpty() }.orderedFavorites(favoritesOrder) }
    val groups = remember(filtered) { filtered.groupBy { letterOf(it.name) }.toList() }

    fun tap(c: Contact) {
        val n = c.numbers.first()
        when (favoriteTap) {
            FavoriteTap.EXPAND -> Unit // a FavoritesSection maga bontja ki
            FavoriteTap.CALL -> CallActions.placeCall(context, n)
            FavoriteTap.MESSAGE -> CallActions.sendSms(context, n)
            FavoriteTap.DETAILS -> contactNav.openDetail(c.id)
        }
    }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .themedBackground(),
        contentPadding = PaddingValues(bottom = 24.dp + LocalNavOverlay.current),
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
                    placeholder = { Text("Keresés", maxLines = 1) },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.Close, "Keresés törlése")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    shape = OneUi.CardShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = searchContainer(MaterialTheme.colorScheme.surface),
                        unfocusedContainerColor = searchContainer(MaterialTheme.colorScheme.surface),
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.weight(1f).searchField3d(),
                )
                IconButton(onClick = { contactNav.openEditor(null, null) }) {
                    Icon(Icons.Outlined.Add, "Új névjegy", tint = MaterialTheme.colorScheme.onBackground)
                }
            }
        }

        // ---- Kedvencek (hosszú nyomás + húzás: átrendezés) ----
        if (showFavorites && query.isBlank() && favorites.isNotEmpty()) {
            item(key = "fav_header") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 8.dp, top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Kedvencek", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Hosszan nyomva húzással átrendezhető", fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                    // nézetváltás körbe: Lista → Ikonok → Keretben → Kártya
                    val next = FavoritesView.entries[(favoritesView.ordinal + 1) % FavoritesView.entries.size]
                    SmallIcon(
                        if (next == FavoritesView.LIST) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                        "Nézet váltása",
                    ) { onFavoritesViewChange(next) }
                }
            }
            item(key = "fav_body_${favoritesView.name}") {
                FavoritesSection(
                    favorites = favorites,
                    view = favoritesView,
                    swipeEnabled = swipeEnabled,
                    expandOnTap = favoriteTap == FavoriteTap.EXPAND,
                    tapAction = favoriteTap,
                    onTap = { tap(it) },
                    onReorder = onFavoritesOrderChange,
                    onChanged = onChanged,
                )
            }
        }

        // ---- Összes névjegy ----
        groups.forEach { (letter, list) ->
            item(key = "h_$letter") { Box(Modifier.animateItem()) { SectionLabel(letter) } }
            itemsIndexed(list, key = { _, c -> c.id }) { i, c ->
                Column(Modifier.animateItem().groupedCard(i, list.size)) {
                    SwipeActions(
                        enabled = swipeEnabled && c.numbers.isNotEmpty(),
                        onCall = { c.numbers.firstOrNull()?.let { CallActions.placeCall(context, it) } },
                        onMessage = { c.numbers.firstOrNull()?.let { CallActions.sendSms(context, it) } },
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (openDetailOnTap || c.numbers.isEmpty()) {
                                        contactNav.openDetail(c.id)
                                    } else {
                                        expanded = if (expanded == c.id) null else c.id
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(c.name, c.id.toString(), photoUri = c.photoThumbUri)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                c.name, fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (c.starred) {
                                Icon(Icons.Filled.Star, null, tint = StarYellow, modifier = Modifier.size(18.dp))
                            }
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
                                    "Kedvenc", StarYellow,
                                ) {
                                    ContactsRepository.setStarred(context, c.id, !c.starred)
                                    onChanged()
                                }
                                ActionChip(Icons.Outlined.AccountCircle, "Adatok", MaterialTheme.colorScheme.onSurfaceVariant) { contactNav.openDetail(c.id) }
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
private fun SmallIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, desc, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
    }
}
