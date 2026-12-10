package com.geldburn.app.ui.overview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import com.geldburn.app.ui.Paper
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filter
import androidx.compose.runtime.snapshotFlow
import kotlin.math.roundToInt

/** Keep the sheet composed until its downward exit has finished. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun JoyFormSheet(
    onClosed: () -> Unit,
    canClose: Boolean = true,
    closeRequested: Boolean = false,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) {
    var closing by remember { mutableStateOf(false) }
    var gestureClose by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
        confirmValueChange = { target ->
            if (target == androidx.compose.material3.SheetValue.Hidden && !closing) {
                if (canClose) gestureClose = true
                false
            } else true
        })
    val scope = rememberCoroutineScope()
    val lift = remember { Animatable(12f) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val animationsEnabled = LocalContext.current.contentResolver.let { resolver ->
        android.provider.Settings.Global.getFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    LaunchedEffect(sheetState, animationsEnabled) {
        if (animationsEnabled) {
            snapshotFlow { sheetState.currentValue == androidx.compose.material3.SheetValue.Expanded }
                .filter { it }.first()
            if (!closing) {
                lift.animateTo(-7f, tween(105))
                lift.animateTo(0f, tween(115))
            }
        } else lift.snapTo(0f)
    }
    val close: () -> Unit = {
        if (canClose && !closing) {
            closing = true
            scope.launch {
                if (animationsEnabled && sheetState.isVisible) {
                    lift.animateTo(0f, keyframes {
                        durationMillis = 140
                        0f at 0
                        -9f at 55
                        0f at 140
                    })
                }
                sheetState.hide()
                onClosed()
            }
        }
    }
    LaunchedEffect(closeRequested, gestureClose, canClose) {
        if ((closeRequested || gestureClose) && canClose) close()
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = sheetState,
        modifier = Modifier.offset { IntOffset(0, with(density) { lift.value.dp.toPx() }.roundToInt()) },
        dragHandle = null, containerColor = Paper) {
        content(close)
    }
}
