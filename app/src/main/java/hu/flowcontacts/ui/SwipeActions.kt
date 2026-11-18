package hu.flowcontacts.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.flowcontacts.ui.theme.OneUi
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val MessageBlue = Color(0xFF2C8CF4)

/**
 * Samsung-szerű elhúzás egy listasoron:
 * jobbra húzva → hívás (zöld), balra húzva → üzenet (kék).
 */
@Composable
fun SwipeActions(
    enabled: Boolean,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        content(); return
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    var armed by remember { mutableStateOf(false) }
    val threshold = width * 0.28f

    Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width }) {
        val dx = offset.value
        if (dx != 0f) {
            val right = dx > 0
            Row(
                Modifier
                    .matchParentSize()
                    .background(if (right) OneUi.CallGreen else MessageBlue)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = if (right) Arrangement.Start else Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val icon = if (right) Icons.Filled.Call else Icons.AutoMirrored.Filled.Message
                val label = if (right) "Hívás" else "Üzenet"
                if (right) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(label, color = Color.White, fontSize = 15.sp)
                } else {
                    Text(label, color = Color.White, fontSize = 15.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
            }
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.surface)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            val v = offset.value + delta
                            offset.snapTo(v)
                            val nowArmed = abs(v) >= threshold
                            if (nowArmed != armed) {
                                armed = nowArmed
                                if (nowArmed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        }
                    },
                    onDragStopped = {
                        val v = offset.value
                        if (v >= threshold) onCall() else if (v <= -threshold) onMessage()
                        armed = false
                        offset.animateTo(0f, spring())
                    },
                )
        ) { content() }
    }
}
