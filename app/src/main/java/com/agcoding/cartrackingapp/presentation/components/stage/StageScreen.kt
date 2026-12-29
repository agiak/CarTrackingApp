package com.agcoding.cartrackingapp.presentation.components.stage

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

/** What the floating navigation covers at the bottom of a tab. */
val StageNavHeight = 64.dp
val StageNavMargin = 16.dp

private val SheetCorner = 28.dp
private val MaxContentWidth = 640.dp

/**
 * How far the header of a [StageScreen] has folded: 0 when open, minus the
 * height of its hero when closed.
 *
 * The header takes the drag before the list does on the way up, and what the
 * list leaves over on the way down. One number moves both, so they travel as one
 * piece with the finger. Reading the fold back from the list's own position does
 * not work: the list stops counting its first item long before the header is done.
 */
@Stable
class StageFold(initial: Float, private val list: LazyListState, private val nav: NavFold? = null) : NestedScrollConnection {
    var offset by mutableFloatStateOf(initial)
        private set

    /** Set while measuring. Only ever read from a gesture or while placing. */
    var range = 0f

    /** Everything is on the screen with the header open: nothing to make room for. */
    val fits: Boolean
        get() {
            val info = list.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull() ?: return true
            if (list.firstVisibleItemIndex > 0 || last.index < info.totalItemsCount - 1) return false
            val end = last.offset + last.size + info.afterContentPadding + info.beforeContentPadding
            return end <= info.viewportSize.height - range
        }

    private fun moveBy(delta: Float): Offset {
        val before = offset
        offset = (offset + delta).coerceIn(-range, 0f)
        nav?.moved(offset - before, atTop = offset == 0f)
        return Offset(0f, offset - before)
    }

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (available.y < 0 && !(offset == 0f && fits)) moveBy(available.y) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        nav?.moved(consumed.y, atTop = false)
        return if (available.y > 0) moveBy(available.y) else Offset.Zero
    }

    suspend fun open() {
        nav?.open()
        animate(offset, 0f) { value, _ -> offset = value }
    }
}

@Composable
private fun rememberStageFold(list: LazyListState): StageFold {
    val nav = LocalNavFold.current
    return rememberSaveable(list, nav, saver = Saver(save = { it.offset }, restore = { StageFold(it, list, nav) })) {
        StageFold(0f, list, nav)
    }
}

/**
 * A tab: a coloured stage on top, a sheet of content that comes up over it.
 *
 * [topBar] and [filters] stay put while the page scrolls; [hero] slides up
 * under the bar and fades. The sheet keeps its round top corners all the way,
 * so folding changes one thing only: how much of the stage is left.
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
    val fold = rememberStageFold(listState)

    // A filter can leave two rows where there were two hundred.
    LaunchedEffect(fold) {
        snapshotFlow { fold.offset < 0f && fold.fits }.collectLatest { if (it) fold.open() }
    }

    // A swipe that starts on the header scrolls the page like any other.
    val drag = Modifier.scrollable(listState, Orientation.Vertical, reverseDirection = true)

    BoxWithConstraints(modifier.fillMaxSize().background(scheme.stage).nestedScroll(fold)) {
        val margin = ((maxWidth - MaxContentWidth) / 2).coerceAtLeast(16.dp)
        Layout(
            contents = listOf<@Composable () -> Unit>(
                { Box(Modifier.fillMaxWidth().background(scheme.stage).then(drag).statusBarsPadding()) { topBar() } },
                { Box(Modifier.fillMaxWidth().then(drag)) { hero() } },
                { Box(Modifier.fillMaxWidth().then(drag)) { filters() } },
                {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner))
                            .background(scheme.backgroundPrimary),
                        contentPadding = PaddingValues(
                            top = 16.dp,
                            bottom = navInset + StageNavHeight + StageNavMargin * 2,
                        ),
                    ) { content(margin) }
                },
            ),
        ) { (bars, heroes, filterRows, lists), constraints ->
            val loose = constraints.copy(minHeight = 0)
            val bar = bars.first().measure(loose)
            val heroPart = heroes.first().measure(loose)
            val filterRow = filterRows.first().measure(loose)
            fold.range = heroPart.height.toFloat()
            // As tall as it will be once the header has folded, so that folding
            // only moves it. The part below the edge is reached by folding first.
            val room = (constraints.maxHeight - bar.height - filterRow.height).coerceAtLeast(0)
            val list = lists.first().measure(Constraints.fixed(constraints.maxWidth, room))

            layout(constraints.maxWidth, constraints.maxHeight) {
                val shift = fold.offset.coerceIn(-fold.range, 0f).roundToInt()
                val gone = if (heroPart.height == 0) 0f else -shift.toFloat() / heroPart.height
                val below = bar.height + heroPart.height + shift
                heroPart.placeWithLayer(0, bar.height + shift) { alpha = (1f - gone * 1.4f).coerceIn(0f, 1f) }
                filterRow.placeWithLayer(0, below)
                list.placeWithLayer(0, below + filterRow.height)
                // Last, over the hero that goes up behind it.
                bar.place(0, 0)
            }
        }
    }
}
