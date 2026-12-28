package com.agcoding.cartrackingapp.presentation.onboarding

import com.agcoding.cartrackingapp.presentation.navigation.StatusBarIcons
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.presentation.components.PrimaryButton
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.statistics.trend.label
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.DeviceUtils
import kotlin.math.max
import kotlinx.coroutines.launch

/**
 * The guide: four pages, in the order the person will actually do them.
 *
 * It is deliberately not a feature tour. Two things here give wrong answers if
 * nobody explains them, the starting odometer and resetting the trip at every
 * refill, so each gets a page of its own and everything else shares the rest.
 */
private enum class GuidePage(val titleRes: Int, val bodyRes: Int) {
    CAR(R.string.guide_car_title, R.string.guide_car_body),
    REFILL(R.string.guide_refill_title, R.string.guide_refill_body),
    COSTS(R.string.guide_costs_title, R.string.guide_costs_body),
    RESULT(R.string.guide_result_title, R.string.guide_result_body),
}

@Composable
fun OnboardingGuideScreen(onSkip: () -> Unit, onComplete: () -> Unit, initialPage: Int = 0) {
    val scheme = LocalAppColorScheme.current
    val pages = GuidePage.entries
    val pager = rememberPagerState(initialPage) { pages.size }
    val scope = rememberCoroutineScope()
    val wide = DeviceUtils.isLandscape()
    val last = pager.currentPage == pages.lastIndex
    fun go(page: Int) {
        scope.launch { pager.animateScrollToPage(page) }
    }
    BackHandler(enabled = pager.currentPage > 0) { go(pager.currentPage - 1) }

    // The stage runs under the clock here too, except beside it in landscape.
    StatusBarIcons(over = scheme.stage)

    val stage = @Composable { modifier: Modifier ->
        val radius = LocalAppDimens.current.radius.hero
        Box(
            modifier
                .clip(if (wide) RectangleShape else RoundedCornerShape(bottomStart = radius, bottomEnd = radius))
                .background(scheme.stage)
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        if (wide) WindowInsetsSides.Vertical + WindowInsetsSides.Start
                        else WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    )
                ),
        ) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                Box(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.widthIn(max = 420.dp)) { GuidePicture(page, moving = page == pager.currentPage) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                if (pager.currentPage > 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) {
                            go(pager.currentPage - 1)
                        },
                    ) {
                        Icon(AppIcons.ArrowLeft, stringResource(R.string.previous), tint = scheme.onStage)
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.heightIn(min = 48.dp).clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onSkip).padding(horizontal = 12.dp),
                ) {
                    Text(stringResource(R.string.skip), style = MaterialTheme.typography.labelLarge, color = scheme.onStage)
                }
            }
        }
    }
    val words = @Composable { modifier: Modifier ->
        Column(
            modifier.windowInsetsPadding(
                WindowInsets.systemBars.only(
                    if (wide) WindowInsetsSides.Vertical + WindowInsetsSides.End
                    else WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                )
            ).padding(horizontal = 20.dp),
        ) {
            AnimatedContent(
                pager.currentPage,
                transitionSpec = { fadeIn(tween(220, 60)) togetherWith fadeOut(tween(90)) },
                label = "words",
                modifier = Modifier.weight(1f),
            ) { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 28.dp)) {
                    Text(
                        stringResource(pages[page].titleRes),
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.contentPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(pages[page].bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = scheme.contentSecondary,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 16.dp)) {
                Dots(pager.currentPage, pages.size, Modifier.weight(1f))
                PrimaryButton(
                    stringResource(if (last) R.string.guide_start else R.string.next),
                    { if (last) onComplete() else go(pager.currentPage + 1) },
                    Modifier.width(152.dp),
                )
            }
        }
    }
    if (wide) {
        Row(Modifier.fillMaxSize().background(scheme.backgroundPrimary)) {
            stage(Modifier.weight(1f).fillMaxHeight())
            words(Modifier.weight(1f).fillMaxHeight())
        }
    } else {
        Column(Modifier.fillMaxSize().background(scheme.backgroundPrimary)) {
            stage(Modifier.weight(1.1f).fillMaxWidth())
            words(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

@Composable
private fun Dots(current: Int, count: Int, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    val said = stringResource(R.string.guide_page, current + 1, count)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.clearAndSetSemantics { contentDescription = said },
    ) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 24.dp else 8.dp, label = "dot")
            Box(
                Modifier.size(width, 8.dp).clip(CircleShape)
                    .background(if (index == current) scheme.actionPrimary else scheme.surfaceTrack)
            )
        }
    }
}
