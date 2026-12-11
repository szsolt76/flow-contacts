@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package hu.flowcontacts.ui.screens

import hu.flowcontacts.ui.meshPanel
import hu.flowcontacts.ui.keyDecoration
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import coil.compose.AsyncImage
import hu.flowcontacts.ui.LocalDepth
import hu.flowcontacts.ui.LocalIconShape
import hu.flowcontacts.ui.convexLight
import hu.flowcontacts.ui.depthShadow
import hu.flowcontacts.ui.raisedField
import hu.flowcontacts.ui.toShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.ui.graphics.RectangleShape
import hu.flowcontacts.data.ContactsRepository
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import hu.flowcontacts.data.Contact
import kotlinx.coroutines.launch
import hu.flowcontacts.data.FavoriteTap
import hu.flowcontacts.data.FavoritesView
import hu.flowcontacts.telecom.CallActions
import hu.flowcontacts.ui.Avatar
import hu.flowcontacts.ui.RowDivider
import hu.flowcontacts.ui.SwipeActions
import hu.flowcontacts.ui.theme.OneUi

private val GRID_CELL_HEIGHT = 104.dp
private val LIST_ROW_HEIGHT = 68.dp
private const val GRID_COLUMNS = 4
private val PANEL_HEIGHT = 128.dp
private const val TILE_COLUMNS = 3
private val FRAME_CELL_HEIGHT = 132.dp
private val CARD_CELL_HEIGHT = 146.dp
private val TILE_SHAPE = RoundedCornerShape(22.dp)

/**
 * Kedvencek rács- vagy listanézetben, hosszú nyomás után húzással átrendezhetők.
 * A húzás közben a többi elem helyet csinál; elengedéskor [onReorder] kapja az új sorrendet.
 */
@Composable
fun FavoritesSection(
    favorites: List<Contact>,
    view: FavoritesView,
    swipeEnabled: Boolean,
    onTap: (Contact) -> Unit,
    onReorder: (List<Long>) -> Unit,
    expandOnTap: Boolean = true,
    tapAction: FavoriteTap = FavoriteTap.EXPAND,
    onChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val depth = LocalDepth.current
    // közös téma: a kedvencek és a gyorsmenü is a téma stílusát veszi fel
    val themeSpec = hu.flowcontacts.ui.LocalThemeSpec.current?.takeIf { !it.dynamic }
    val grid = view == FavoritesView.GRID
    // Csempés nézetek: Ikonok (4 oszlop), Keretben / Kártya (3 oszlop, One UI 9)
    val tiles = view == FavoritesView.FRAME || view == FavoritesView.CARD
    val columns = when (view) {
        FavoritesView.LIST -> 1
        FavoritesView.GRID -> GRID_COLUMNS
        else -> TILE_COLUMNS
    }
    val cellHeightPx = with(density) {
        when (view) {
            FavoritesView.LIST -> LIST_ROW_HEIGHT
            FavoritesView.GRID -> GRID_CELL_HEIGHT
            FavoritesView.FRAME -> FRAME_CELL_HEIGHT
            FavoritesView.CARD -> CARD_CELL_HEIGHT
        }.toPx()
    }

    // Helyi sorrend: húzás közben ez változik, elengedéskor mentjük
    // FIGYELEM: nem kulcsoljuk a favorites-re – különben minden mentés után új State jönne létre,
    // és a futó húzáskezelő a régit írná (ezért nem működött a második átrendezés).
    var order by remember { mutableStateOf(favorites) }
    var draggingId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(favorites) { if (draggingId == null) order = favorites }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var widthPx by remember { mutableIntStateOf(1) }
    val latestOrder by rememberUpdatedState(order)
    val latestOnReorder by rememberUpdatedState(onReorder)

    val cellWidthPx = widthPx.toFloat() / columns

    // Lenyíló műveletpanel (Hívás / Üzenet / Kedvenc / Adatok) – a sor alatt nyílik,
    // az alatta lévő elemek lejjebb csúsznak, mint a rendes névjegyeknél.
    // expandedId = amit a felhasználó kért; shownId = akihez a panel épp tartozik (animáció közben is)
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var shownId by remember { mutableStateOf<Long?>(null) }
    val panelAnim = remember { Animatable(0f) }
    val panelScope = rememberCoroutineScope()
    // Az app elhagyásakor (pl. hívás indításakor) a panel azonnal bezárul, visszatéréskor nem marad nyitva
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        expandedId = null; shownId = null
        panelScope.launch { panelAnim.snapTo(0f) }
    }
    // Másik kedvencre koppintva: előbb animálva becsukódik, majd az új névjegy alatt animálva lenyílik
    // a lenyíló gyorshívó panelt a lista automatikusan a képernyőre görgeti, hogy azonnal használható legyen
    val bringReq = remember { BringIntoViewRequester() }
    // a panel alatt hagyott hely: a gombok ne a képernyő legalján legyenek (lebegő navigációs sáv fölött is)
    val bottomRoom = 64.dp
    // lenyitáskor a billentyűzet eltűnik (és a keresőmező fókusza megszűnik), így több hely marad a panelnek
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(expandedId) {
        val target = expandedId
        if (target != null) {
            keyboard?.hide()
            focusManager.clearFocus()
        }
        if (shownId != null && shownId != target && panelAnim.value > 0f) {
            panelAnim.animateTo(0f, tween(200, easing = FastOutLinearInEasing))
        }
        if (target != null) {
            shownId = target
            panelAnim.animateTo(1f, tween(260, easing = LinearOutSlowInEasing))
            val idx = order.indexOfFirst { it.id == target }
            if (idx >= 0) {
                val row = idx / columns
                val fullPanel = with(density) { (if (depth) PANEL_HEIGHT + 18.dp else PANEL_HEIGHT).toPx() }
                val margin = with(density) { bottomRoom.toPx() }
                runCatching {
                    bringReq.bringIntoView(Rect(0f, row * cellHeightPx, 1f, (row + 1) * cellHeightPx + fullPanel + margin))
                }
            }
        } else {
            panelAnim.animateTo(0f, tween(220, easing = FastOutLinearInEasing))
            shownId = null
        }
    }
    // 3D-ben a panel önálló, lebegő mező (több hely kell az árnyéknak)
    val panelHeight = if (depth) PANEL_HEIGHT + 18.dp else PANEL_HEIGHT
    val panelFullPx = with(density) { panelHeight.toPx() }
    val shownIndex = order.indexOfFirst { it.id == shownId }
    val panelPx = if (shownIndex >= 0) panelAnim.value * panelFullPx else 0f
    val last = remember { PanelMemo() }
    if (shownIndex >= 0) {
        last.row = shownIndex / columns
        last.col = shownIndex % columns
        last.contact = order[shownIndex]
    }
    val panelRow = last.row
    val panelContact = if (shownIndex >= 0) last.contact else null
    fun handleTap(c: Contact) {
        if (expandOnTap) expandedId = if (expandedId == c.id) null else c.id else onTap(c)
    }

    fun indexAt(p: Offset): Int {
        val col = (p.x / cellWidthPx).toInt().coerceIn(0, columns - 1)
        val row = (p.y / cellHeightPx).toInt().coerceAtLeast(0)
        return (row * columns + col).coerceIn(0, latestOrder.size - 1)
    }

    fun cellOrigin(index: Int): Offset {
        val row = index / columns
        val shift = if (row > panelRow) panelPx else 0f
        return Offset((index % columns) * cellWidthPx, row * cellHeightPx + shift)
    }

    Column(
        if (tiles) {
            // a csempék maguk a kártyák – nincs közös háttér
            Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth()
        } else {
            Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .then(
                    if (themeSpec != null) Modifier.clip(OneUi.CardShape).then(
                        if (themeSpec.meshPad) Modifier.meshPanel(themeSpec)
                        else Modifier.background(themeSpec.surface.copy(alpha = themeSpec.surface.alpha * 0.6f))
                    )
                    else if (depth) Modifier.raisedField(OneUi.CardRadius)
                    else Modifier.clip(OneUi.CardShape).background(MaterialTheme.colorScheme.surface)
                )
                .padding(vertical = if (grid) 8.dp else 0.dp, horizontal = if (grid) 4.dp else 0.dp)
        }
    ) {
        val rows = (order.size + columns - 1) / columns
        Box(
            Modifier
                .fillMaxWidth()
                .height(with(density) { (cellHeightPx * rows + panelPx).toDp() })
                .bringIntoViewRequester(bringReq)
                .onSizeChanged { widthPx = it.width }
                .pointerInput(columns, widthPx) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { start ->
                            expandedId = null
                            val i = indexAt(start)
                            draggingId = latestOrder[i].id
                            dragPos = start
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragPos += amount
                            val id = draggingId ?: return@detectDragGesturesAfterLongPress
                            val from = latestOrder.indexOfFirst { it.id == id }
                            val to = indexAt(dragPos)
                            if (from >= 0 && to != from) {
                                order = latestOrder.toMutableList().apply { add(to, removeAt(from)) }
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            if (draggingId != null) latestOnReorder(latestOrder.map { it.id })
                            draggingId = null
                        },
                        onDragCancel = { draggingId = null },
                    )
                }
        ) {
            // lenyíló panel: a kiválasztott kedvenccel EGY összefüggő mezőt alkot,
            // közös háttérrel és vékony, kicsit világosabb kerettel
            val pc = panelContact
            if (pc != null && panelPx > 0.5f) {
                val tint = if (tiles) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.10f)
                val frame = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                val fieldAlpha = panelPx / panelFullPx
                Canvas(Modifier.matchParentSize()) {
                    if (depth) return@Canvas
                    val r = 20.dp.toPx()
                    val inset = 3.dp.toPx()
                    val cellTop = panelRow * cellHeightPx + inset
                    val cellLeft = last.col * cellWidthPx + inset
                    val cellRight = (last.col + 1) * cellWidthPx - inset
                    val panelTop = (panelRow + 1) * cellHeightPx
                    val panelBottom = panelTop + panelPx - inset
                    // A cellának csak a felső sarkai kerekek, az alja egyenesen fut bele a panelbe.
                    // Ha a cella a szélső oszlopban van, a panel azon az oldalon szögletes felső sarkot kap,
                    // így a mező oldalvonala végig egyenes, függőleges (nem követi az ikon körüli formát).
                    val atLeft = last.col == 0
                    val atRight = last.col == columns - 1
                    val zero = CornerRadius.Zero
                    val round = CornerRadius(r)
                    val cell = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = cellLeft, top = cellTop, right = cellRight, bottom = panelTop + 1f,
                                topLeftCornerRadius = round, topRightCornerRadius = round,
                                bottomRightCornerRadius = zero, bottomLeftCornerRadius = zero,
                            )
                        )
                    }
                    val panel = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = inset, top = panelTop + (if (tiles) 2 * inset else 0f), right = size.width - inset, bottom = panelBottom,
                                topLeftCornerRadius = if (atLeft && !tiles) zero else round,
                                topRightCornerRadius = if (atRight && !tiles) zero else round,
                                bottomRightCornerRadius = round, bottomLeftCornerRadius = round,
                            )
                        )
                    }
                    // csempés nézetben a kiválasztott csempe saját kiemelt keretet kap, a panel külön mező
                    val field = if (tiles) panel else Path.combine(PathOperation.Union, cell, panel)
                    drawPath(field, tint.copy(alpha = tint.alpha * fieldAlpha))
                    drawPath(field, frame.copy(alpha = frame.alpha * fieldAlpha), style = Stroke(width = 1.dp.toPx()))
                }
                Box(
                    Modifier
                        .graphicsLayer { translationY = (panelRow + 1) * cellHeightPx }
                        .fillMaxWidth()
                        .height(with(density) { panelPx.toDp() })
                        .clip(RectangleShape)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .height(panelHeight)
                            .graphicsLayer { alpha = panelPx / panelFullPx }
                            .then(
                                if (themeSpec != null) Modifier
                                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 14.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .then(if (themeSpec.meshPad) Modifier.meshPanel(themeSpec) else Modifier.background(themeSpec.surface))
                                    .then(
                                        if (themeSpec.glowText || themeSpec.keyDeco == hu.flowcontacts.ui.KeyDeco.NEON_BOX)
                                            Modifier.border(1.4.dp, themeSpec.keyLine, RoundedCornerShape(22.dp))
                                        else if (themeSpec.keyDeco == hu.flowcontacts.ui.KeyDeco.STITCH) Modifier.padding(3.dp).border(1.dp, themeSpec.keyLine.copy(alpha = 0.7f), RoundedCornerShape(19.dp))
                                        else Modifier
                                    )
                                else if (depth) Modifier
                                    .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 14.dp)
                                    .raisedField(22.dp)
                                else Modifier
                            ),
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                                .padding(top = 6.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            val n = pc.numbers.first()
                            Text(
                                "${pc.name} · $n", fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                ActionChip(Icons.Outlined.Call, "Hívás", themeSpec?.answer ?: OneUi.CallGreen) {
                                    expandedId = null; CallActions.placeCall(context, n)
                                }
                                ActionChip(Icons.AutoMirrored.Outlined.Message, "Üzenet", MaterialTheme.colorScheme.primary) {
                                    expandedId = null; CallActions.sendSms(context, n)
                                }
                                ActionChip(Icons.Filled.Star, "Kedvenc", Color(0xFFFFB300)) {
                                    ContactsRepository.setStarred(context, pc.id, false)
                                    expandedId = null
                                    onChanged()
                                }
                                ActionChip(Icons.Outlined.AccountCircle, "Adatok", MaterialTheme.colorScheme.onSurfaceVariant) {
                                    expandedId = null; contactNav.openDetail(pc.id)
                                }
                            }
                        }
                    }
                }
            }
            order.forEachIndexed { index, c ->
                val origin = cellOrigin(index)
                val dragging = c.id == draggingId
                val cellW = with(density) { cellWidthPx.toDp() }
                val cellH = with(density) { cellHeightPx.toDp() }
                Box(
                    Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            if (dragging) {
                                // a húzott elem az ujjat követi
                                translationX = dragPos.x - cellWidthPx / 2
                                translationY = dragPos.y - cellHeightPx / 2
                                scaleX = 1.06f; scaleY = 1.06f
                            } else {
                                translationX = origin.x
                                translationY = origin.y
                            }
                        }
                        .size(cellW, cellH)
                        .then(
                            if (dragging) Modifier
                                .shadow(10.dp, OneUi.CardShape)
                                .background(MaterialTheme.colorScheme.surface, OneUi.CardShape)
                            else Modifier
                        )
                ) {
                    val open = c.id == shownId && panelPx > 0.5f
                    if (view == FavoritesView.FRAME) {
                        FrameCell(c, highlighted = open, cell = (index / columns) to (index % columns)) { handleTap(c) }
                    } else if (view == FavoritesView.CARD) {
                        CardCell(c, highlighted = open) { handleTap(c) }
                    } else if (grid) {
                        GridCell(c, tapAction, highlighted = open, cell = (index / columns) to (index % columns)) { handleTap(c) }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            SwipeActions(
                                enabled = swipeEnabled && draggingId == null,
                                onCall = { CallActions.placeCall(context, c.numbers.first()) },
                                onMessage = { CallActions.sendSms(context, c.numbers.first()) },
                            ) { ListRow(c) { handleTap(c) } }
                            if (!dragging && index < order.size - 1) RowDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GridCell(c: Contact, tapAction: FavoriteTap, highlighted: Boolean = false, cell: Pair<Int, Int> = 0 to 0, onClick: () -> Unit) {
    val themeSpec = hu.flowcontacts.ui.LocalThemeSpec.current?.takeIf { !it.dynamic }
    // A jelvény azt a műveletet mutatja, amit az érintés végez
    val (badgeIcon, badgeColor) = when (tapAction) {
        FavoriteTap.EXPAND -> Icons.Filled.KeyboardArrowDown to Color(0xFF8C8C8C)
        FavoriteTap.CALL -> Icons.Outlined.Call to OneUi.CallGreen
        FavoriteTap.MESSAGE -> Icons.AutoMirrored.Outlined.Message to Color(0xFF2C8CF4)
        FavoriteTap.DETAILS -> Icons.Outlined.AccountCircle to Color(0xFF8C8C8C)
    }
    Column(
        Modifier
            .fillMaxSize()
            // téma: a cella díszítése (neonkeret, varrás, króm, rácsvonal, levél, citrom…)
            .then(if (themeSpec != null) Modifier.padding(2.dp).keyDecoration(themeSpec, cell.first, cell.second) else Modifier)
            .clip(OneUi.CardShape)
            .then(
                if (highlighted && themeSpec != null) Modifier.background(themeSpec.accent.copy(alpha = 0.16f))
                // 3D: a kinyitott kedvenc cellája halványan kiemelve (a panel külön mező)
                else if (highlighted && LocalDepth.current) Modifier.background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Avatar(c.name, c.id.toString(), 58.dp, c.photoThumbUri, shape = LocalIconShape.current.toShape())
            // kinyitott állapotban nincs jelvény: a keretes mező jelzi, hogy nyitva van
            if (!highlighted) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) { Icon(badgeIcon, null, tint = Color.White, modifier = Modifier.size(14.dp)) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            c.name, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, color = themeSpec?.text ?: MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/** One UI 9: négyzetes, lebegő keret, benne a kép (a választott formában) és a név. */
@Composable
private fun FrameCell(c: Contact, highlighted: Boolean, cell: Pair<Int, Int> = 0 to 0, onClick: () -> Unit) {
    val themeSpec = hu.flowcontacts.ui.LocalThemeSpec.current?.takeIf { !it.dynamic }
    val depth = LocalDepth.current
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize().padding(5.dp)) {
        Column(
            Modifier
                .fillMaxSize()
                .then(
                    if (depth) Modifier.depthShadow(22.dp, blur = 16.dp, offsetY = 7.dp, inset = 6.dp,
                        tint = if (highlighted) primary else null)
                    else Modifier
                )
                .then(if (themeSpec != null) Modifier.keyDecoration(themeSpec, cell.first, cell.second) else Modifier)
                .clip(TILE_SHAPE)
                .background(themeSpec?.surface?.let { it.copy(alpha = it.alpha * 0.6f) } ?: MaterialTheme.colorScheme.surface)
                .then(if (depth) Modifier.convexLight() else Modifier)
                .border(
                    if (highlighted) 1.6.dp else 0.7.dp,
                    if (highlighted) primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f),
                    TILE_SHAPE,
                )
                .clickable(onClick = onClick)
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Avatar(c.name, c.id.toString(), 60.dp, c.photoThumbUri, shape = LocalIconShape.current.toShape())
            Spacer(Modifier.weight(1f))
            Text(
                c.name, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
        }
    }
}

/** Kártya: a névjegykép kitölti a csempét, a név alul, sötét átmeneten. */
@Composable
private fun CardCell(c: Contact, highlighted: Boolean, onClick: () -> Unit) {
    val depth = LocalDepth.current
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxSize().padding(5.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (depth) Modifier.depthShadow(22.dp, blur = 16.dp, offsetY = 8.dp, inset = 6.dp,
                        tint = if (highlighted) primary else null)
                    else Modifier
                )
                .clip(TILE_SHAPE)
                .background(OneUi.avatarColor(c.id.toString()))
                .clickable(onClick = onClick),
        ) {
            if (c.photoThumbUri != null) {
                AsyncImage(
                    model = c.photoUri ?: c.photoThumbUri,
                    contentDescription = c.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            } else {
                val initial = c.name.trim().firstOrNull { it.isLetter() }?.uppercaseChar()?.toString() ?: "#"
                Text(
                    initial, fontSize = 44.sp, fontWeight = FontWeight.Light, color = Color.White,
                    modifier = Modifier.align(Alignment.Center).padding(bottom = 18.dp),
                )
            }
            // alul sötét átmenet a névhez, 3D-ben felül fény
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = if (depth) 0.22f else 0f),
                            0.3f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.62f),
                        )
                    )
            )
            Text(
                c.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp, vertical = 9.dp),
            )
            if (highlighted) Box(Modifier.matchParentSize().border(2.dp, primary, TILE_SHAPE))
        }
    }
}

@Composable
private fun ListRow(c: Contact, onClick: () -> Unit) {
    val context = LocalContext.current
    val contactNav = LocalContactNav.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(LIST_ROW_HEIGHT - 1.dp)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(c.name, c.id.toString(), photoUri = c.photoThumbUri, shape = LocalIconShape.current.toShape())
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(c.name, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(c.numbers.first(), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        IconButton(onClick = { CallActions.sendSms(context, c.numbers.first()) }) {
            Icon(Icons.AutoMirrored.Outlined.Message, "Üzenet", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = { CallActions.placeCall(context, c.numbers.first()) }) {
            Icon(Icons.Outlined.Call, "Hívás", tint = OneUi.CallGreen)
        }
    }
}

/** Az utoljára kinyitott panel helye (összecsukó animációhoz); szándékosan nem State. */
private class PanelMemo {
    var row: Int = 0
    var col: Int = 0
    var contact: Contact? = null
}
