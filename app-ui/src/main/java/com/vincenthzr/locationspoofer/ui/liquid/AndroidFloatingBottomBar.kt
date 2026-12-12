// Adapted from ILoveWork & AndroidLiquidGlass — Apache 2.0.

package com.vincenthzr.locationspoofer.ui.liquid

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.lerp
import com.vincenthzr.locationspoofer.ui.components.FloatingBottomBarMetrics
import com.vincenthzr.locationspoofer.ui.components.FloatingBottomBarState
import com.vincenthzr.locationspoofer.ui.components.FloatingBottomBarTransforms
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.highlight.BloomStroke
import top.yukonga.miuix.kmp.blur.highlight.Highlight
import top.yukonga.miuix.kmp.blur.highlight.LightPosition
import top.yukonga.miuix.kmp.blur.highlight.LightSource
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.sensor.rememberDeviceTilt
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private val iosIndicatorSpecular: Highlight = Highlight(
    width = 1.dp,
    alpha = 1f,
    style = BloomStroke(
        color = Color.White.copy(alpha = 0.12f),
        innerBlurRadius = 2.0.dp,
        primaryLight = LightSource(
            position = LightPosition(0.5f, -0.3f, -0.05f),
            color = Color.White,
            intensity = 1f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.5f, 0.8f, -0.5f),
            color = Color.White,
            intensity = 0.4f,
        ),
        dualPeak = true,
    ),
)

private const val LIGHT_REF_X = 0.5f
private const val LIGHT_REF_Y = 0.7f
private const val GRAVITY_DIR_THRESHOLD_SQ = 0.01f

@Composable
private fun rememberGravityRotatedHighlight(
    base: Highlight,
    extraDegrees: Float = 0f,
): Highlight {
    val baseStyle = base.style as BloomStroke
    val tilt by rememberDeviceTilt()
    val rotatedPrimary = remember(tilt, baseStyle.primaryLight, extraDegrees) {
        val basePrimary = baseStyle.primaryLight
        val gx = tilt.gravityX
        val gy = tilt.gravityY
        val gMagSq = gx * gx + gy * gy
        val (lx0, ly0) = if (gMagSq > GRAVITY_DIR_THRESHOLD_SQ) {
            val invMag = 1f / sqrt(gMagSq)
            (gx * invMag) to (gy * invMag)
        } else {
            0f to -1f
        }
        val rad = extraDegrees * PI / 180.0
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val lx = c * lx0 - s * ly0
        val ly = s * lx0 + c * ly0
        basePrimary.copy(
            position = LightPosition(
                x = LIGHT_REF_X + lx,
                y = LIGHT_REF_Y + ly,
                z = basePrimary.position.z,
            ),
        )
    }
    return remember(base, rotatedPrimary) {
        base.copy(style = baseStyle.copy(primaryLight = rotatedPrimary))
    }
}

private fun Modifier.drawPressRadialHighlight(
    pressProgress: () -> Float,
    centerX: (Size) -> Float
): Modifier = drawWithContent {
    val progress = pressProgress().coerceIn(0f, 1f)
    if (progress > 0f) {
        drawRect(
            color = Color.White.copy(alpha = 0.06f * progress),
            blendMode = BlendMode.Plus
        )
        val cx = centerX(size).fastCoerceIn(0f, size.width)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.12f * progress),
                    Color.White.copy(alpha = 0.045f * progress),
                    Color.Transparent
                ),
                center = Offset(cx, size.height / 2f),
                radius = size.minDimension * 1.2f
            ),
            blendMode = BlendMode.Plus
        )
    }
    drawContent()
}

/**
 * 液态玻璃外观层：
 * 仅负责背景模糊、折射透镜、重力高光与内阴影等视觉材质渲染；
 * 全部尺寸规范、手势、物理状态与 Tab 排版均由 [com.vincenthzr.locationspoofer.ui.components.UnifiedFloatingBottomBar] 统一驱动。
 */
@Composable
fun LiquidGlassBottomBarSkin(
    backdrop: Backdrop?,
    state: FloatingBottomBarState,
    transforms: FloatingBottomBarTransforms,
    slotWidth: Dp,
    slotWidthPx: Float,
    innerPaddingPx: Float,
    isLtr: Boolean,
    isBlurEnabled: Boolean = true,
    tabsRow: @Composable (overrideScale: (() -> Float)?, hiddenLayer: Boolean) -> Unit
) {
    val isInDark = isSystemInDarkTheme()
    val pillShape = FloatingBottomBarMetrics.PillShape
    val accentColor = MaterialTheme.colorScheme.primary
    val surfaceContainer = MaterialTheme.colorScheme.surfaceContainerHigh

    val hasBackdrop = isBlurEnabled && backdrop != null
    val containerColor = if (hasBackdrop) {
        if (isInDark) Color(0xFF151515).copy(alpha = 0.52f) else Color.White.copy(alpha = 0.58f)
    } else {
        if (isInDark) Color(0xFF1E1E1E) else surfaceContainer
    }

    val tabsBackdrop = rememberLayerBackdrop()
    val combinedBackdrop = if (backdrop != null) {
        rememberCombinedBackdrop(backdrop, tabsBackdrop)
    } else {
        null
    }

    val baseHighlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = -45f)
    val pillHighlight = rememberGravityRotatedHighlight(iosIndicatorSpecular, extraDegrees = 90f)

    val radialCenterX: (Size) -> Float = { size ->
        val rawCenter = (state.lensPos.value + 0.5f) * slotWidthPx + innerPaddingPx
        if (isLtr) {
            rawCenter + transforms.barTranslationX
        } else {
            size.width - rawCenter + transforms.barTranslationX
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 底层毛玻璃底座 + 常规 Tab 内容行
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = transforms.barTranslationX
                    if (!hasBackdrop) {
                        scaleX = transforms.barScaleX
                        scaleY = transforms.barScaleY
                    }
                }
                .shadow(
                    elevation = 14.dp,
                    shape = pillShape,
                    spotColor = if (isInDark) {
                        Color.Black.copy(alpha = 0.5f)
                    } else {
                        Color.Black.copy(alpha = 0.16f)
                    }
                )
                .then(
                    if (hasBackdrop && backdrop != null) {
                        Modifier.drawBackdrop(
                            backdrop = backdrop,
                            shape = { pillShape },
                            effects = {
                                vibrancy()
                                blur(6.dp.toPx(), 6.dp.toPx())
                                lens(
                                    refractionHeight = 24.dp.toPx(),
                                    refractionAmount = 24.dp.toPx(),
                                )
                            },
                            highlight = { baseHighlight.copy(alpha = 0.75f) },
                            layerBlock = {
                                scaleX = transforms.barScaleX
                                scaleY = transforms.barScaleY
                            },
                            onDrawSurface = { drawRect(containerColor) },
                        )
                    } else {
                        Modifier.background(containerColor, pillShape)
                    }
                )
                .then(
                    if (hasBackdrop) {
                        Modifier.drawPressRadialHighlight(
                            pressProgress = { transforms.pressProgress },
                            centerX = radialCenterX
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(FloatingBottomBarMetrics.InnerPadding)
        ) {
            tabsRow(null, false)
        }

        // 2. 隐藏的强调色折射源层（供透镜胶囊放大折射）
        if (hasBackdrop && backdrop != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer {
                        translationX = transforms.barTranslationX
                    }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { pillShape },
                        effects = {
                            vibrancy()
                            blur(6.dp.toPx(), 6.dp.toPx())
                            lens(
                                refractionHeight = 24.dp.toPx(),
                                refractionAmount = 24.dp.toPx(),
                            )
                        },
                        layerBlock = {
                            scaleX = transforms.barScaleX
                            scaleY = transforms.barScaleY
                        },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .drawPressRadialHighlight(
                        pressProgress = { transforms.pressProgress },
                        centerX = radialCenterX
                    )
                    .padding(FloatingBottomBarMetrics.InnerPadding)
                    .graphicsLayer(colorFilter = ColorFilter.tint(accentColor))
            ) {
                tabsRow(
                    { lerp(1f, 1.15f, transforms.pressProgress) },
                    true
                )
            }
        }

        // 3. 液态玻璃折射透镜胶囊（与 MD3 胶囊共用完全一致的尺寸、位移与弹性形变）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(FloatingBottomBarMetrics.InnerPadding),
            contentAlignment = Alignment.CenterStart
        ) {
            if (hasBackdrop && combinedBackdrop != null) {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = transforms.indicatorTranslationX
                        }
                        .drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { pillShape },
                            effects = {
                                val progress = transforms.pressProgress
                                lens(
                                    refractionHeight = 10.dp.toPx() * progress,
                                    refractionAmount = 14.dp.toPx() * progress,
                                    depthEffect = true,
                                    chromaticAberration = 0.5f,
                                )
                            },
                            highlight = { pillHighlight.copy(alpha = transforms.pressProgress) },
                            layerBlock = {
                                scaleX = transforms.indicatorScaleX
                                scaleY = transforms.indicatorScaleY
                            },
                            onDrawSurface = {
                                val progress = transforms.pressProgress
                                drawRect(
                                    color = if (!isInDark) {
                                        Color.Black.copy(alpha = 0.08f)
                                    } else {
                                        Color.White.copy(alpha = 0.12f)
                                    },
                                    alpha = 1f - progress,
                                )
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            },
                        )
                        .innerShadow(shape = pillShape) {
                            val progress = transforms.pressProgress
                            InnerShadow(
                                radius = 8.dp * progress,
                                color = Color.Black.copy(alpha = 0.15f),
                                alpha = progress,
                            )
                        }
                        .height(FloatingBottomBarMetrics.IndicatorHeight)
                        .width(slotWidth)
                )
            } else {
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = transforms.indicatorTranslationX
                            scaleX = transforms.indicatorScaleX
                            scaleY = transforms.indicatorScaleY
                        }
                        .height(FloatingBottomBarMetrics.IndicatorHeight)
                        .width(slotWidth)
                        .clip(pillShape)
                        .background(
                            accentColor.copy(alpha = if (isInDark) 0.25f else 0.16f),
                            pillShape
                        )
                )
            }
        }
    }
}
