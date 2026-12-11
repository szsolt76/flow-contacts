package hu.flowcontacts.ui.screens

import hu.flowcontacts.ui.themedBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.data.Contact
import hu.flowcontacts.data.FavoriteTap
import hu.flowcontacts.data.FavoritesView
import hu.flowcontacts.data.orderedFavorites
import hu.flowcontacts.telecom.CallActions
import hu.flowcontacts.ui.LargeTitle
import hu.flowcontacts.ui.LocalNavOverlay

/** Kedvencek lap: a csillagozott névjegyek rács vagy lista nézetben, átrendezhetően. */
@Composable
fun FavoritesTabScreen(
    contacts: List<Contact>,
    favoritesView: FavoritesView,
    favoriteTap: FavoriteTap,
    favoritesOrder: List<Long>,
    swipeEnabled: Boolean,
    onFavoritesViewChange: (FavoritesView) -> Unit,
    onFavoritesOrderChange: (List<Long>) -> Unit,
    onChanged: () -> Unit,
) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    val favorites = remember(contacts, favoritesOrder) {
        contacts.filter { it.numbers.isNotEmpty() }.orderedFavorites(favoritesOrder)
    }

    fun tap(c: Contact) {
        val n = c.numbers.first()
        when (favoriteTap) {
            FavoriteTap.EXPAND -> Unit
            FavoriteTap.CALL -> CallActions.placeCall(context, n)
            FavoriteTap.MESSAGE -> CallActions.sendSms(context, n)
            FavoriteTap.DETAILS -> contactNav.openDetail(c.id)
        }
    }

    LazyColumn(
        Modifier.fillMaxSize().themedBackground(),
        contentPadding = PaddingValues(bottom = 24.dp + LocalNavOverlay.current),
    ) {
        item { LargeTitle("Kedvencek", if (favorites.isEmpty()) null else "${favorites.size} kedvenc") }
        if (favorites.isEmpty()) {
            item {
                Text(
                    "Még nincs kedvenc.\nNyiss meg egy névjegyet, és jelöld meg csillaggal.",
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
                )
            }
        } else {
            item {
                Row(
                    Modifier.fillMaxWidth().padding(start = 28.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Hosszan nyomva húzással átrendezhető", fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val next = FavoritesView.entries[(favoritesView.ordinal + 1) % FavoritesView.entries.size]
                    IconButton(onClick = { onFavoritesViewChange(next) }) {
                        Icon(
                            if (next == FavoritesView.LIST) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            "Nézet váltása",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            item(key = "fav_${favoritesView.name}") {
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
    }
}
