package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen animated Note College logo entrance played each time the user enters the app.
 */
@Composable
fun AppLaunchLogoOverlay(
    launchTrigger: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val logoScale = remember(launchTrigger) { Animatable(0.48f) }
    val logoAlpha = remember(launchTrigger) { Animatable(0f) }
    val logoRotation = remember(launchTrigger) { Animatable(-10f) }
    val logoRise = remember(launchTrigger) { Animatable(1f) }
    val ringExpand = remember(launchTrigger) { Animatable(0f) }
    val textAlpha = remember(launchTrigger) { Animatable(0f) }
    val textRise = remember(launchTrigger) { Animatable(1f) }
    val overlayAlpha = remember(launchTrigger) { Animatable(1f) }
    val overlayScale = remember(launchTrigger) { Animatable(1f) }

    LaunchedEffect(launchTrigger) {
        val smoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            logoRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        launch {
            logoRise.animateTo(0f, tween(durationMillis = 320, easing = smoothEase))
        }
        launch {
            ringExpand.animateTo(1f, tween(durationMillis = 520, easing = smoothEase))
        }
        launch {
            delay(130)
            launch {
                textAlpha.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
            }
            launch {
                textRise.animateTo(0f, tween(durationMillis = 260, easing = smoothEase))
            }
        }

        delay(560)
        val exitDone = launch {
            launch {
                overlayAlpha.animateTo(0f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            }
            launch {
                overlayScale.animateTo(1.05f, tween(durationMillis = 180, easing = FastOutSlowInEasing))
            }
        }
        exitDone.join()
        onFinished()
    }

    val logoOffsetYPx = with(density) { 26.dp.toPx() }
    val textOffsetYPx = with(density) { 14.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.value
                scaleX = overlayScale.value
                scaleY = overlayScale.value
            }
            .testTag("launch_logo_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        AmbientRefractionBackground {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                // Expanding concentric glass refraction rings behind the logo
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val progress = ringExpand.value
                    val baseR = 64.dp.toPx()
                    val r1 = lerp(baseR * 0.7f, baseR * 1.65f, progress)
                    val r2 = lerp(baseR * 0.9f, baseR * 2.25f, progress)
                    val ringAlpha = (1f - progress * 0.65f).coerceIn(0f, 1f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x443B82F6),
                                Color(0x183B82F6),
                                Color.Transparent,
                            ),
                            radius = baseR * 1.9f,
                        ),
                        radius = baseR * 1.9f,
                    )
                    drawCircle(
                        color = Color(0x3D2563EB).copy(alpha = 0.28f * ringAlpha),
                        radius = r1,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0x283B82F6).copy(alpha = 0.20f * ringAlpha),
                        radius = r2,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .graphicsLayer {
                                alpha = logoAlpha.value
                                scaleX = logoScale.value
                                scaleY = logoScale.value
                                rotationZ = logoRotation.value
                                translationY = logoRise.value * logoOffsetYPx
                            }
                            .glassLight(cornerRadius = 38.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_notecollege_logo),
                            contentDescription = "Logo Note College",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(96.dp)
                                .testTag("launch_logo_image"),
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.graphicsLayer {
                            alpha = textAlpha.value
                            translationY = textRise.value * textOffsetYPx
                        },
                    ) {
                        Text(
                            text = "Note College",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Jadwal & Tugas Kuliah",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
