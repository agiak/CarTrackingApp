package com.agcoding.cartrackingapp.presentation.components.stage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme

/** What the floating navigation covers at the bottom of a tab. */
val StageNavHeight = 64.dp
val StageNavMargin = 16.dp

private val SheetCorner = 28.dp
private val MaxContentWidth = 640.dp

/**
 * A tab: a coloured stage on top, a sheet of content that scrolls over it.
 *
 * [topBar] and [filters] stay put while the page scrolls; [hero] slides up
 * under the bar and fades. The bar keeps the stage colour when collapsed, and
 * its bottom corners round off, so it still reads as the same surface.
 *
 * The header is an overlay rather than the first list item because the filters
 * have to stop under the bar while the amount above them keeps going. It never
 * takes the drag, so a swipe that starts on the amount scrolls the page.
 */
@Composable
fun StageScreen(
    topBar: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    hero: @Composable () -> Unit = {},
    filters: @Composable () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    content: LazyListScope.(margin: Dp) -> Unit,
) {
    val scheme = LocalAppColorScheme.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    SubcomposeLayout(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.backgroundPrimary)
    ) { constraints ->
        val loose = Constraints(maxWidth = constraints.maxWidth)
        fun measure(slot: String, block: @Composable () -> Unit) =
            subcompose(slot, block).first().measure(loose)

        val bar = measure("bar") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(scheme.stage)
                    .pointerInput(Unit) {}
                    .statusBarsPadding()
            ) { topBar() }
        }
        val heroPlaceable = measure("hero") { Box(Modifier.fillMaxWidth()) { hero() } }
        val filterPlaceable = measure("filters") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {}
            ) { filters() }
        }

        val collapsible = heroPlaceable.height
        val expanded = bar.height + collapsible + filterPlaceable.height
        val collapsed = expanded - collapsible

        fun scrolled(): Int =
            if (listState.firstVisibleItemIndex > 0) Int.MAX_VALUE else listState.firstVisibleItemScrollOffset

        val corner = SheetCorner.toPx()
        // Behind the page: the colour the sheet's rounded top corners cut into.
        val backdrop = subcompose("backdrop") {
            Box(Modifier.fillMaxSize().drawBehind {
                val bottom = expanded + corner - scrolled().coerceAtMost(expanded + corner.toInt())
                if (bottom > 0f) drawRect(scheme.stage, size = Size(size.width, bottom))
            })
        }.first().measure(constraints)

        val list = subcompose("list") {
            val margin = ((constraints.maxWidth.toDp() - MaxContentWidth) / 2).coerceAtLeast(16.dp)
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = expanded.toDp(),
                    bottom = navInset + StageNavHeight + StageNavMargin * 2,
                ),
            ) {
                item(key = "stage-sheet", contentType = "sheet") {
                    // Shorter than its corners on purpose: the curve runs on
                    // behind the first card, so the gap above it stays small.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .drawBehind {
                                val r = CornerRadius(corner)
                                val sheet = Path().apply {
                                    addRoundRect(
                                        RoundRect(
                                            left = 0f, top = 0f, right = size.width, bottom = corner,
                                            topLeftCornerRadius = r, topRightCornerRadius = r,
                                        )
                                    )
                                }
                                drawPath(sheet, scheme.backgroundPrimary)
                            }
                    )
                }
                content(margin)
            }
        }.first().measure(constraints)

        val front = subcompose("front") {
            Box(Modifier.fillMaxSize().drawBehind {
                val gone = scrolled().coerceIn(0, collapsible)
                // Rounds off only once the sheet has slid past, never while the
                // two are still one shape.
                val past = ((scrolled() - collapsible).coerceIn(0, corner.toInt())) / corner
                val r = CornerRadius(corner * past.coerceIn(0f, 1f))
                val path = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f, top = 0f, right = size.width, bottom = (expanded - gone).toFloat(),
                            bottomLeftCornerRadius = r, bottomRightCornerRadius = r,
                        )
                    )
                }
                drawPath(path, scheme.stage)
            })
        }.first().measure(constraints)

        layout(constraints.maxWidth, constraints.maxHeight) {
            val gone = scrolled().coerceIn(0, collapsible)
            val fraction = if (collapsible == 0) 0f else gone.toFloat() / collapsible
            backdrop.place(0, 0)
            list.place(0, 0)
            front.place(0, 0)
            if (fraction < 1f) {
                heroPlaceable.placeWithLayer(0, bar.height - gone) {
                    alpha = (1f - fraction * 1.4f).coerceIn(0f, 1f)
                    // Never over the filters, which move up beneath it.
                    clip = true
                }
            }
            bar.place(0, 0)
            filterPlaceable.place(0, collapsed - filterPlaceable.height + collapsible - gone)
        }
    }
}
