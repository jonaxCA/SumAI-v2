package com.stan.sumai.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Create
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.stan.sumai.R
import com.stan.sumai.ui.components.BrandIllustration
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class OnboardingPage(@param:StringRes val title: Int, @param:StringRes val description: Int)

private val pages = listOf(
    OnboardingPage(R.string.onboarding_title_1, R.string.onboarding_desc_1),
    OnboardingPage(R.string.onboarding_title_2, R.string.onboarding_desc_2),
    OnboardingPage(R.string.onboarding_title_3, R.string.onboarding_desc_3),
)

@Composable
private fun pagePainter(index: Int): Painter = when (index) {
    0 -> rememberVectorPainter(Icons.Filled.Create)
    1 -> painterResource(R.drawable.ic_sparkle)
    else -> rememberVectorPainter(Icons.Filled.Check)
}

/**
 * Bienvenida de 3 pasos. Se muestra una sola vez; [onFinish] guarda la
 * preferencia y navega a la lista.
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val isLast = pagerState.currentPage == pages.lastIndex

    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            // "Saltar" se desvanece en la última página
            val skipAlpha by androidx.compose.animation.core.animateFloatAsState(if (isLast) 0f else 1f, label = "skip")
            TextButton(
                onClick = onFinish,
                enabled = !isLast,
                modifier = Modifier.align(Alignment.End).alpha(skipAlpha)
            ) { Text(stringResource(R.string.onboarding_skip)) }

            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { index ->
                // Paralaje sutil: la página se encoge y se aclara al deslizar.
                // El desplazamiento se lee dentro de graphicsLayer (fase de dibujo)
                // para no recomponer la página en cada cuadro del gesto.
                Column(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val offset = (pagerState.currentPage - index + pagerState.currentPageOffsetFraction).absoluteValue
                            val scale = 1f - 0.12f * offset.coerceIn(0f, 1f)
                            scaleX = scale; scaleY = scale
                            alpha = 1f - 0.6f * offset.coerceIn(0f, 1f)
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BrandIllustration(pagePainter(index), size = 168.dp)
                    Spacer(Modifier.height(48.dp))
                    Text(
                        stringResource(pages[index].title),
                        style = MaterialTheme.typography.headlineLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(pages[index].description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }

            PageIndicator(count = pages.size, current = pagerState.currentPage, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(28.dp))

            Button(
                onClick = {
                    if (isLast) onFinish()
                    else scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                AnimatedContent(
                    targetState = isLast,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "cta"
                ) { last ->
                    Text(stringResource(if (last) R.string.onboarding_start else R.string.onboarding_next))
                }
            }
        }
    }
}

/** Puntos de página: el activo se estira en píldora con un resorte. */
@Composable
private fun PageIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { i ->
            val selected = i == current
            val width by animateDpAsState(if (selected) 28.dp else 8.dp, spring(dampingRatio = 0.6f), label = "dotW")
            val color by animateColorAsState(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                label = "dotC"
            )
            Box(Modifier.height(8.dp).size(width = width, height = 8.dp).clip(CircleShape).background(color))
        }
    }
}
