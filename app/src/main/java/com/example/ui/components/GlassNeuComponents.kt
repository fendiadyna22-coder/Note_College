package com.example.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.ui.theme.GlassDarkEnd
import com.example.ui.theme.GlassDarkMid
import com.example.ui.theme.GlassDarkStart
import com.example.ui.theme.GlassDockEnd
import com.example.ui.theme.GlassDockMid
import com.example.ui.theme.GlassDockStart
import com.example.ui.theme.GlassHeroEnd
import com.example.ui.theme.GlassHeroMid
import com.example.ui.theme.GlassHeroStart
import com.example.ui.theme.GlassLightEnd
import com.example.ui.theme.GlassLightMid
import com.example.ui.theme.GlassLightStart
import com.example.ui.theme.LightPrimary
import com.example.ui.theme.LightSecondary
import com.example.ui.theme.LightSecondaryContainer
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LightSurfaceInset
import com.example.ui.theme.NeuHighlightLight
import com.example.ui.theme.NeuShadowDark
import com.example.ui.theme.NeuShadowDeep

const val MOTION_DURATION_MS = 40
const val PAGE_MOTION_DURATION_MS = 280

/**
 * Dual-direction soft neumorphic outer shadow matching Stitch `.neu-raised` / `.neu-raised-sm` / `.neu-dark`.
 */
fun Modifier.neuShadow(
    cornerRadius: Dp = 24.dp,
    elevation: Dp = 7.dp,
    blur: Dp = 14.dp,
    darkColor: Color = NeuShadowDark,
    lightColor: Color = NeuHighlightLight,
): Modifier = this.drawWithCache {
    val radiusPx = cornerRadius.toPx()
    val offsetPx = elevation.toPx()
    val blurPx = blur.toPx().coerceAtLeast(1f)
    val maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
    val darkFramework = Paint().apply {
        color = darkColor
    }.asFrameworkPaint().apply {
        isAntiAlias = true
        this.maskFilter = maskFilter
    }
    val lightFramework = Paint().apply {
        color = lightColor.copy(alpha = 0.92f)
    }.asFrameworkPaint().apply {
        isAntiAlias = true
        this.maskFilter = maskFilter
    }

    onDrawBehind {
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawRoundRect(
                offsetPx,
                offsetPx,
                size.width + offsetPx,
                size.height + offsetPx,
                radiusPx,
                radiusPx,
                darkFramework,
            )
            canvas.nativeCanvas.drawRoundRect(
                -offsetPx * 0.85f,
                -offsetPx * 0.85f,
                size.width - offsetPx * 0.85f,
                size.height - offsetPx * 0.85f,
                radiusPx,
                radiusPx,
                lightFramework,
            )
        }
    }
}

fun Modifier.neuRaised(cornerRadius: Dp = 24.dp): Modifier =
    this
        .neuShadow(cornerRadius = cornerRadius, elevation = 6.dp, blur = 12.dp, darkColor = NeuShadowDark)
        .clip(RoundedCornerShape(cornerRadius))
        .background(LightSurface)

fun Modifier.neuRaisedSm(cornerRadius: Dp = 16.dp): Modifier =
    this
        .neuShadow(cornerRadius = cornerRadius, elevation = 4.dp, blur = 8.dp, darkColor = NeuShadowDark)
        .clip(RoundedCornerShape(cornerRadius))
        .background(LightSurface)

fun Modifier.neuDark(
    cornerRadius: Dp = 24.dp,
    fillColor: Color = LightPrimary,
): Modifier =
    this
        .neuShadow(cornerRadius = cornerRadius, elevation = 6.dp, blur = 12.dp, darkColor = NeuShadowDeep)
        .clip(RoundedCornerShape(cornerRadius))
        .background(fillColor)

/**
 * Recessed neumorphic surface matching Stitch `.neu-inset`.
 */
fun Modifier.neuInset(
    cornerRadius: Dp = 20.dp,
    baseColor: Color = LightSurfaceInset,
): Modifier =
    this
        .clip(RoundedCornerShape(cornerRadius))
        .background(baseColor)
        .drawBehind {
            val stroke = 3.dp.toPx()
            val radiusPx = cornerRadius.toPx()
            // Top-left recessed shadow
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(NeuShadowDark.copy(alpha = 0.72f), Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(size.width * 0.45f, size.height * 0.65f),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = stroke),
            )
            // Bottom-right soft highlight
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, NeuHighlightLight.copy(alpha = 0.85f)),
                    start = Offset(size.width * 0.55f, size.height * 0.35f),
                    end = Offset(size.width, size.height),
                ),
                cornerRadius = CornerRadius(radiusPx, radiusPx),
                style = Stroke(width = stroke),
            )
        }
        .border(
            width = 0.75.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    NeuShadowDark.copy(alpha = 0.55f),
                    Color.Transparent,
                    NeuHighlightLight.copy(alpha = 0.9f),
                ),
            ),
            shape = RoundedCornerShape(cornerRadius),
        )

/**
 * Frosted reflective glass card matching Stitch `.glass-light`.
 */
fun Modifier.glassLight(cornerRadius: Dp = 24.dp): Modifier =
    this
        .neuShadow(
            cornerRadius = cornerRadius,
            elevation = 5.dp,
            blur = 14.dp,
            darkColor = Color(0x282B2F3A),
            lightColor = Color(0xCCFFFFFF),
        )
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.linearGradient(
                colors = listOf(GlassLightStart, GlassLightMid, GlassLightEnd),
            ),
        )
        .border(
            width = 1.dp,
            color = Color(0xD1FFFFFF),
            shape = RoundedCornerShape(cornerRadius),
        )

/**
 * Smoked reflective glass card matching Stitch `.glass-dark`.
 */
fun Modifier.glassDark(cornerRadius: Dp = 30.dp): Modifier =
    this
        .neuShadow(
            cornerRadius = cornerRadius,
            elevation = 6.dp,
            blur = 16.dp,
            darkColor = Color(0x361F232C),
            lightColor = Color(0x88FFFFFF),
        )
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.linearGradient(
                colors = listOf(GlassDarkStart, GlassDarkMid, GlassDarkEnd),
            ),
        )
        .drawBehind {
            // Subtle specular sheen diagonally across card
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x26FFFFFF),
                        Color(0x06FFFFFF),
                        Color.Transparent,
                        Color(0x18DDE5F4),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                ),
            )
        }
        .border(
            width = 1.dp,
            color = Color(0x3DFFFFFF),
            shape = RoundedCornerShape(cornerRadius),
        )

/**
 * Small frosted pill matching Stitch `.glass-pill`.
 */
fun Modifier.glassPill(cornerRadius: Dp = 14.dp): Modifier =
    this
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.linearGradient(
                colors = listOf(Color(0xA6FFFFFF), Color(0x7ADDE5F4)),
            ),
        )
        .border(
            width = 1.dp,
            color = Color(0xD9FFFFFF),
            shape = RoundedCornerShape(cornerRadius),
        )

/**
 * Liquid glass dark-blue focal gradient used for FAB, sliding dock pill, and active chips.
 */
fun Modifier.glassFabBlue(cornerRadius: Dp = 50.dp): Modifier =
    this
        .neuShadow(
            cornerRadius = cornerRadius,
            elevation = 6.dp,
            blur = 16.dp,
            darkColor = Color(0x471F232C),
            lightColor = Color(0x55FFFFFF),
        )
        .clip(RoundedCornerShape(cornerRadius))
        .background(
            Brush.linearGradient(
                colors = listOf(GlassDarkStart, GlassDarkMid, Color(0xE63B5998)),
            ),
        )
        .drawBehind {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x38FFFFFF), Color.Transparent, Color(0x280F1218)),
                ),
            )
        }
        .border(
            width = 1.dp,
            color = Color(0x6BFFFFFF),
            shape = RoundedCornerShape(cornerRadius),
        )

/**
 * Smoked reflective glass hero banner with concentric radial rings matching Stitch `.hero-rings.glass-hero`.
 */
@Composable
fun HeroGlassRingsBackground(
    modifier: Modifier = Modifier,
    bottomRadius: Dp = 40.dp,
) {
    val shape = RoundedCornerShape(bottomStart = bottomRadius, bottomEnd = bottomRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(GlassHeroStart, GlassHeroMid, GlassHeroEnd),
                ),
            )
            .drawWithCache {
                val sheenBrush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x29FFFFFF),
                        Color(0x08FFFFFF),
                        Color.Transparent,
                        Color(0x1ADDE5F4),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val center = Offset(size.width * 0.88f, size.height * 0.16f)
                val maxR = size.width * 1.15f
                val step = 16.dp.toPx()
                val stroke = Stroke(width = 1.1.dp.toPx())
                val ringColor = Color(0x11FFFFFF)
                val startR = 18.dp.toPx()

                onDrawBehind {
                    drawRect(brush = sheenBrush)
                    var r = startR
                    while (r < maxR) {
                        drawCircle(
                            color = ringColor,
                            radius = r,
                            center = center,
                            style = stroke,
                        )
                        r += step
                    }
                }
            },
    )
}

/**
 * Ambient light refraction blobs behind glass surfaces.
 */
@Composable
fun AmbientRefractionBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LightSurface)
            .drawWithCache {
                val c1 = Offset(size.width * 0.08f, size.height * 0.34f)
                val r1 = size.width * 0.48f
                val b1 = Brush.radialGradient(
                    colors = listOf(LightSecondaryContainer.copy(alpha = 0.85f), Color.Transparent),
                    center = c1,
                    radius = r1,
                )
                val c2 = Offset(size.width * 0.92f, size.height * 0.56f)
                val r2 = size.width * 0.44f
                val b2 = Brush.radialGradient(
                    colors = listOf(LightSecondary.copy(alpha = 0.16f), Color.Transparent),
                    center = c2,
                    radius = r2,
                )
                val c3 = Offset(size.width * 0.38f, size.height * 0.88f)
                val r3 = size.width * 0.52f
                val b3 = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                    center = c3,
                    radius = r3,
                )
                onDrawBehind {
                    drawCircle(brush = b1, center = c1, radius = r1)
                    drawCircle(brush = b2, center = c2, radius = r2)
                    drawCircle(brush = b3, center = c3, radius = r3)
                }
            },
    ) {
        content()
    }
}

/**
 * Floating glassmorphism bottom navigation dock with smooth draggable + spring-animated sliding pill indicator.
 */
@Composable
fun FloatingGlassDock(
    activeTab: Int,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pagerPosition: Float? = null,
) {
    val tabs = listOf(
        Triple("Beranda", Icons.Filled.Home, Icons.Outlined.Home),
        Triple("Tugas", Icons.Filled.Description, Icons.Outlined.Description),
        Triple("Jadwal", Icons.Filled.CalendarToday, Icons.Outlined.CalendarToday),
    )
    val density = LocalDensity.current

    var isDragging by remember { mutableStateOf(false) }
    var dragPillXPx by remember { mutableFloatStateOf(0f) }

    val dockScale by animateFloatAsState(
        targetValue = if (isDragging) 1.02f else 1f,
        animationSpec = spring(
            dampingRatio = 0.75f,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "dock_float_scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .graphicsLayer {
                    scaleX = dockScale
                    scaleY = dockScale
                }
                .neuShadow(
                    cornerRadius = 36.dp,
                    elevation = 8.dp,
                    blur = 18.dp,
                    darkColor = Color(0x2B1F232C),
                    lightColor = Color(0xCCFFFFFF),
                )
                .clip(RoundedCornerShape(36.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(GlassDockStart, GlassDockMid, GlassDockEnd),
                    ),
                )
                .border(
                    width = 1.dp,
                    color = Color(0xE0FFFFFF),
                    shape = RoundedCornerShape(36.dp),
                )
                .padding(6.dp),
        ) {
            val slotWidth = maxWidth / tabs.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val maxPillXPx = (slotWidthPx * (tabs.size - 1)).coerceAtLeast(0f)
            val baseTargetXPx = (slotWidthPx * activeTab).coerceIn(0f, maxPillXPx)
            val targetPillXPx = if (!isDragging && pagerPosition != null) {
                (slotWidthPx * pagerPosition).coerceIn(0f, maxPillXPx)
            } else {
                baseTargetXPx
            }

            val pillXPx by animateFloatAsState(
                targetValue = if (isDragging) dragPillXPx else targetPillXPx,
                animationSpec = if (isDragging || pagerPosition != null) {
                    snap()
                } else {
                    spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMedium,
                    )
                },
                label = "dock_pill_offset",
            )
            val pillScale by animateFloatAsState(
                targetValue = if (isDragging) 1.05f else 1f,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "dock_pill_scale",
            )
            val dockShiftXPx by animateFloatAsState(
                targetValue = if (isDragging) {
                    ((dragPillXPx - baseTargetXPx) * 0.06f).coerceIn(-14f, 14f)
                } else {
                    0f
                },
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMedium,
                ),
                label = "dock_elastic_shift",
            )

            val highlightedTab = when {
                isDragging && slotWidthPx > 0f -> (pillXPx / slotWidthPx).roundToInt().coerceIn(0, tabs.lastIndex)
                pagerPosition != null -> pagerPosition.roundToInt().coerceIn(0, tabs.lastIndex)
                else -> activeTab
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer {
                        translationX = dockShiftXPx
                    }
                    .pointerInput(tabs.size, slotWidthPx, activeTab) {
                        if (slotWidthPx <= 0f) return@pointerInput
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                dragPillXPx = pillXPx.coerceIn(0f, maxPillXPx)
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragPillXPx = (dragPillXPx + dragAmount).coerceIn(0f, maxPillXPx)
                            },
                            onDragEnd = {
                                val snappedTab = (dragPillXPx / slotWidthPx)
                                    .roundToInt()
                                    .coerceIn(0, tabs.lastIndex)
                                isDragging = false
                                if (snappedTab != activeTab) {
                                    onSelectTab(snappedTab)
                                }
                            },
                            onDragCancel = {
                                isDragging = false
                            },
                        )
                    },
            ) {
                // Sliding liquid glass pill
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pillXPx.roundToInt(), 0) }
                        .width(slotWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .glassFabBlue(cornerRadius = 28.dp),
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { index, (label, filledIcon, outlinedIcon) ->
                        val isSelected = index == highlightedTab
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(
                                durationMillis = 140,
                                easing = FastOutSlowInEasing,
                            ),
                            label = "dock_tab_color_$index",
                        )
                        val interactionSource = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = ripple(bounded = true),
                                    role = Role.Tab,
                                    onClick = { onSelectTab(index) },
                                )
                                .testTag("nav_tab_$index"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) filledIcon else outlinedIcon,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = contentColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Liquid glass circular floating action button.
 */
@Composable
fun LiquidGlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(56.dp)
            .glassFabBlue(cornerRadius = 28.dp)
            .clickable(
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "Tambah Pengingat Tugas" }
            .testTag("fab_add"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
    }
}

/**
 * Student avatar badge ("MA") with 48dp minimum touch target.
 */
@Composable
fun AvatarBadge(
    initials: String = "MA",
    isGlassStyle: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "Buka Akun dan Google Drive" }
            .testTag("avatar_button"),
        contentAlignment = Alignment.Center,
    ) {
        val innerModifier = if (isGlassStyle) {
            Modifier
                .size(40.dp)
                .glassPill(cornerRadius = 20.dp)
        } else {
            Modifier
                .size(40.dp)
                .neuRaisedSm(cornerRadius = 20.dp)
        }
        Box(
            modifier = innerModifier,
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}

/**
 * Circular back button with 48dp minimum touch target.
 */
@Composable
fun BackPillButton(
    onClick: () -> Unit,
    isGlassStyle: Boolean = false,
    contentDescriptionText: String = "Kembali",
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = contentDescriptionText }
            .testTag("back_button"),
        contentAlignment = Alignment.Center,
    ) {
        val innerModifier = if (isGlassStyle) {
            Modifier
                .size(34.dp)
                .glassPill(cornerRadius = 17.dp)
        } else {
            Modifier
                .size(34.dp)
                .neuRaisedSm(cornerRadius = 17.dp)
        }
        Box(
            modifier = innerModifier,
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Neumorphic toggle switch with 48dp vertical touch target matching Stitch `.setting-toggle`.
 */
@Composable
fun NeumorphicSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    labelDescription: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = tween(
            durationMillis = MOTION_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "neu_switch_thumb",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        animationSpec = tween(
            durationMillis = MOTION_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "neu_switch_color",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 26.dp),
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .semantics { contentDescription = labelDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(50.dp)
                .height(28.dp)
                .neuInset(cornerRadius = 14.dp)
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

/**
 * Tactile neumorphic task checkbox visual (24dp box inside parent clickable row).
 */
@Composable
fun NeumorphicCheckboxVisual(
    checked: Boolean,
    modifier: Modifier = Modifier,
) {
    val fillColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(
            durationMillis = MOTION_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "neu_checkbox_fill",
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(
            durationMillis = MOTION_DURATION_MS,
            easing = FastOutSlowInEasing,
        ),
        label = "neu_checkbox_border",
    )

    Box(
        modifier = modifier
            .size(24.dp)
            .then(
                if (checked) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(fillColor)
                        .border(1.5.dp, borderColor, RoundedCornerShape(8.dp))
                } else {
                    Modifier
                        .neuInset(cornerRadius = 8.dp)
                        .background(fillColor)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = checked,
            enter = fadeIn(tween(MOTION_DURATION_MS, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.7f, animationSpec = tween(MOTION_DURATION_MS, easing = FastOutSlowInEasing)),
            exit = fadeOut(tween(MOTION_DURATION_MS, easing = FastOutSlowInEasing)) +
                scaleOut(targetScale = 0.7f, animationSpec = tween(MOTION_DURATION_MS, easing = FastOutSlowInEasing)),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

/**
 * Reusable dashed/solid timeline helper used for decorative status indicators.
 */
@Composable
fun VerticalTimelineDot(
    color: Color,
    isFilled: Boolean = true,
    size: Dp = 12.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (isFilled) color else MaterialTheme.colorScheme.surface)
            .border(2.dp, if (isFilled) MaterialTheme.colorScheme.surface else color, CircleShape),
    )
}

/**
 * Animated circular progress ring with percentage label inside.
 */
@Composable
fun CircularTaskProgressRing(
    doneCount: Int,
    totalCount: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 54.dp,
    strokeWidth: Dp = 6.dp,
    progressColor: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    val targetFraction = if (totalCount <= 0) 0f else (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "circular_task_progress",
    )
    val percent = if (totalCount <= 0) 0 else ((doneCount * 100f) / totalCount).roundToInt().coerceIn(0, 100)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedFraction > 0.005f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            maxLines = 1,
        )
    }
}

/**
 * Neumorphic summary card with circular progress ring for Harian, Mingguan, Bulanan, and Tahunan lists.
 */
@Composable
fun PeriodProgressCard(
    title: String,
    doneCount: Int,
    totalCount: Int,
    emptySubtitle: String,
    testTag: String,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val activeCount = (totalCount - doneCount).coerceAtLeast(0)
    val subtitle = when {
        totalCount == 0 -> emptySubtitle
        doneCount == totalCount -> "Semua $totalCount tugas selesai!"
        else -> "$doneCount dari $totalCount selesai · $activeCount belum selesai"
    }
    val statusText = when {
        totalCount == 0 -> "Kosong"
        doneCount == totalCount -> "100%"
        else -> "$doneCount/$totalCount"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .neuRaisedSm(cornerRadius = 22.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularTaskProgressRing(
            doneCount = doneCount,
            totalCount = totalCount,
            ringSize = 52.dp,
            strokeWidth = 6.dp,
            progressColor = if (totalCount > 0 && doneCount == totalCount) Color(0xFF15803D) else accentColor,
            trackColor = LightSurfaceInset,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .neuInset(cornerRadius = 50.dp)
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (totalCount > 0 && doneCount == totalCount) Color(0xFF15803D) else accentColor,
            )
        }
    }
}

