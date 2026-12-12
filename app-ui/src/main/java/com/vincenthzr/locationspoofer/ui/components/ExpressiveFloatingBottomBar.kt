package com.vincenthzr.locationspoofer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.vincenthzr.locationspoofer.data.model.BottomBarStyle
import com.vincenthzr.locationspoofer.ui.liquid.LiquidGlassBottomBarSkin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign

data class ExpressiveNavTab(
    val icon: ImageVector,
    val label: String
)

/**
 * 悬浮底栏唯一尺寸规范（MD3 Expressive 与液态玻璃完全共用，确保像素级等大）。
 */
object FloatingBottomBarMetrics {
    val BarHeight: Dp = 64.dp
    val InnerPadding: Dp = 4.dp
    val IndicatorHeight: Dp = BarHeight - InnerPadding * 2 // 56.dp
    val SlotWidth: Dp = 76.dp
    val OuterHorizontalMargin: Dp = 16.dp
    val IconSize: Dp = 22.dp
    val IconLabelSpacing: Dp = 1.dp
    val OverdragLimit: Dp = 18.dp
    val StretchReferenceWidth: Dp = 420.dp
    val PillShape = CircleShape

    fun dockWidth(tabsCount: Int): Dp = SlotWidth * tabsCount + InnerPadding * 2
}

/**
 * 纯数学与物理辅助函数（独立于外观，供共享控制器与单元测试复用）。
 */
internal object FloatingBottomBarMath {
    const val BAR_SWELL_FACTOR = 0.026f
    const val OVERDRAG_TRANSLATION_RATIO = 0.35f
    const val OVERDRAG_STRETCH_FACTOR = 0.06f
    const val INDICATOR_PRESS_SCALE = 0.12f
    const val JELLY_VERTICAL_RATIO = 0.55f
    const val FLING_LEAD_SECONDS = 0.10f
    const val ARRIVAL_THRESHOLD = 0.08f

    fun rubberBand(overshoot: Float, limit: Float): Float {
        if (overshoot == 0f || limit <= 0f) return 0f
        val pull = 1f - 1f / (abs(overshoot) * 0.55f / limit + 1f)
        return limit * pull * sign(overshoot)
    }

    fun saturate(value: Float): Float = 1f - 2f / (exp(2f * value) + 1f)

    fun toLogicalX(physicalX: Float, innerWidthPx: Float, isLtr: Boolean): Float =
        if (isLtr) physicalX else (innerWidthPx - physicalX)

    fun toLogicalVelocity(physicalVelocityX: Float, isLtr: Boolean): Float =
        if (isLtr) physicalVelocityX else -physicalVelocityX

    fun indexForLogicalX(logicalX: Float, slotWidthPx: Float, tabsCount: Int): Int {
        if (tabsCount <= 1 || slotWidthPx <= 0f) return 0
        return (logicalX / slotWidthPx).toInt().coerceIn(0, tabsCount - 1)
    }

    fun lensPositionForLogicalX(logicalX: Float, slotWidthPx: Float, tabsCount: Int): Float {
        if (tabsCount <= 1 || slotWidthPx <= 0f) return 0f
        val lastIndex = (tabsCount - 1).toFloat()
        val raw = (logicalX / slotWidthPx) - 0.5f
        return when {
            raw < 0f -> rubberBand(raw, 0.35f)
            raw > lastIndex -> lastIndex + rubberBand(raw - lastIndex, 0.35f)
            else -> raw
        }
    }

    fun projectFlingIndex(
        currentLensPos: Float,
        logicalVelocityX: Float,
        slotWidthPx: Float,
        anchorIndex: Int,
        tabsCount: Int
    ): Int {
        if (tabsCount <= 1 || slotWidthPx <= 0f) return 0
        val lastIndex = tabsCount - 1
        val lead = (logicalVelocityX / slotWidthPx) * FLING_LEAD_SECONDS
        return (currentLensPos + lead)
            .roundToInt()
            .coerceIn((anchorIndex - 1).coerceAtLeast(0), (anchorIndex + 1).coerceAtMost(lastIndex))
            .coerceIn(0, lastIndex)
    }

    fun computeIndicatorScaleX(pressProgress: Float, jelly: Float): Float =
        (1f + INDICATOR_PRESS_SCALE * pressProgress.coerceIn(0f, 1f)) * (1f + jelly)

    fun computeIndicatorScaleY(pressProgress: Float, jelly: Float): Float =
        (1f + INDICATOR_PRESS_SCALE * pressProgress.coerceIn(0f, 1f)) *
            (1f - jelly * JELLY_VERTICAL_RATIO)
}

/**
 * 共享悬浮底栏的即时几何变换快照（MD3 与液态玻璃皮肤完全复用同一套变换值）。
 */
data class FloatingBottomBarTransforms(
    val barScaleX: Float,
    val barScaleY: Float,
    val barTranslationX: Float,
    val indicatorTranslationX: Float,
    val indicatorScaleX: Float,
    val indicatorScaleY: Float,
    val pressProgress: Float
)

/**
 * 悬浮底栏共享交互与物理状态机：
 * 统一管理手势拖拽、点击切换、弹簧滑动、果冻形变、越界橡皮筋、轻扫预测、触觉反馈与外部选中同步。
 */
@Stable
class FloatingBottomBarState(
    initialIndex: Int,
    private val scope: CoroutineScope
) {
    internal val travelSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 360f)
    internal val followSpring = spring<Float>(dampingRatio = 0.90f, stiffness = 1024f)
    internal val pressSpring = spring<Float>(dampingRatio = 0.593f, stiffness = 311f)
    internal val liftSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 480f)
    internal val jellySpring = spring<Float>(dampingRatio = 0.45f, stiffness = 140f)

    val lensPos = Animatable(initialIndex.toFloat())
    val pressProgress = Animatable(0f)
    val swell = Animatable(0f)
    val overdragPx = Animatable(0f)
    val jelly = Animatable(0f)

    var isPointerActive by mutableStateOf(false)
        internal set

    var highlightedIndex by mutableIntStateOf(initialIndex)
        internal set

    private var releaseJob: Job? = null

    internal fun cancelPendingRelease() {
        releaseJob?.cancel()
        releaseJob = null
    }

    internal fun onPointerDown(pressedIndex: Int) {
        cancelPendingRelease()
        isPointerActive = true
        highlightedIndex = pressedIndex
        scope.launch { swell.animateTo(1f, pressSpring) }
        scope.launch { pressProgress.animateTo(1f, liftSpring) }
        scope.launch { lensPos.animateTo(pressedIndex.toFloat(), travelSpring) }
    }

    internal fun onPointerDrag(
        targetLensPos: Float,
        rubberBandPx: Float,
        targetJelly: Float
    ) {
        scope.launch { overdragPx.snapTo(rubberBandPx) }
        scope.launch { lensPos.animateTo(targetLensPos, followSpring) }
        scope.launch { jelly.animateTo(targetJelly, jellySpring) }
    }

    internal fun onPointerFinish(finalIndex: Int) {
        isPointerActive = false
        highlightedIndex = finalIndex
        val target = finalIndex.toFloat()

        scope.launch { overdragPx.animateTo(0f, pressSpring) }
        scope.launch { jelly.animateTo(0f, jellySpring) }
        scope.launch { lensPos.animateTo(target, travelSpring) }

        cancelPendingRelease()
        releaseJob = scope.launch {
            if (abs(lensPos.value - target) > FloatingBottomBarMath.ARRIVAL_THRESHOLD) {
                snapshotFlow { lensPos.value }
                    .filter { abs(it - target) <= FloatingBottomBarMath.ARRIVAL_THRESHOLD }
                    .first()
            }
            if (!isPointerActive) {
                launch { swell.animateTo(0f, pressSpring) }
                launch { pressProgress.animateTo(0f, liftSpring) }
            }
        }
    }

    internal suspend fun syncExternalSelection(safeSelected: Int) {
        if (isPointerActive) return
        highlightedIndex = safeSelected
        val target = safeSelected.toFloat()
        val delta = target - lensPos.value
        if (abs(delta) <= 0.01f) {
            lensPos.snapTo(target)
            return
        }
        cancelPendingRelease()
        scope.launch {
            jelly.animateTo(
                targetValue = 0.14f * FloatingBottomBarMath.saturate(abs(delta)),
                animationSpec = jellySpring
            )
            jelly.animateTo(0f, animationSpec = jellySpring)
        }
        scope.launch { pressProgress.animateTo(1f, liftSpring) }
        scope.launch { swell.animateTo(1f, pressSpring) }
        lensPos.animateTo(target, animationSpec = travelSpring)
        if (!isPointerActive) {
            scope.launch { pressProgress.animateTo(0f, liftSpring) }
            scope.launch { swell.animateTo(0f, pressSpring) }
        }
    }

    fun computeTransforms(
        slotWidthPx: Float,
        stretchReferencePx: Float,
        isLtr: Boolean
    ): FloatingBottomBarTransforms {
        val swellVal = swell.value.coerceIn(0f, 1.2f)
        val pressVal = pressProgress.value.coerceIn(0f, 1f)
        val overdrag = overdragPx.value
        val jellyVal = jelly.value

        val barBaseScale = 1f + FloatingBottomBarMath.BAR_SWELL_FACTOR * swellVal
        val stretchX = 1f + (abs(overdrag) / stretchReferencePx.coerceAtLeast(1f)) *
            FloatingBottomBarMath.OVERDRAG_STRETCH_FACTOR
        val stretchY = 1f / stretchX

        val barTx = overdrag * FloatingBottomBarMath.OVERDRAG_TRANSLATION_RATIO
        val rawIndicatorOffset = lensPos.value * slotWidthPx
        val indicatorTx = (if (isLtr) rawIndicatorOffset else -rawIndicatorOffset) + barTx

        return FloatingBottomBarTransforms(
            barScaleX = barBaseScale * stretchX,
            barScaleY = barBaseScale * stretchY,
            barTranslationX = barTx,
            indicatorTranslationX = indicatorTx,
            indicatorScaleX = FloatingBottomBarMath.computeIndicatorScaleX(pressVal, jellyVal),
            indicatorScaleY = FloatingBottomBarMath.computeIndicatorScaleY(pressVal, jellyVal),
            pressProgress = pressVal
        )
    }
}

/**
 * 统一悬浮底栏入口：
 * - MD3 Expressive 与液态玻璃完全共用尺寸规范（64.dp 高、4.dp 内边距、76.dp 槽宽、22.dp 图标）、
 *   Tab 内容排版与全套交互物理逻辑（点击、跨项拖拽、弹性形变、越界橡皮筋、轻扫预测、触觉反馈）；
 * - 仅外观渲染层按 [style] 切换。
 */
@Composable
fun UnifiedFloatingBottomBar(
    tabs: List<ExpressiveNavTab>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    style: BottomBarStyle,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    onDragProgress: ((Float) -> Unit)? = null
) {
    if (tabs.isEmpty()) return
    val count = tabs.size
    val safeSelected = selectedIndex.coerceIn(0, count - 1)

    val currentSelected by rememberUpdatedState(safeSelected)
    val currentOnSelected by rememberUpdatedState(onSelected)
    val currentOnDragProgress by rememberUpdatedState(onDragProgress)

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr

    val state = remember(scope) {
        FloatingBottomBarState(initialIndex = safeSelected, scope = scope)
    }

    LaunchedEffect(safeSelected) {
        state.syncExternalSelection(safeSelected)
    }

    LaunchedEffect(state) {
        snapshotFlow { state.lensPos.value }.collect { value ->
            currentOnDragProgress?.invoke(value)
        }
    }

    val maxDockWidth = FloatingBottomBarMetrics.dockWidth(count)
    val overdragLimitPx = with(density) { FloatingBottomBarMetrics.OverdragLimit.toPx() }
    val stretchReferencePx = with(density) { FloatingBottomBarMetrics.StretchReferenceWidth.toPx() }
    val innerPaddingPx = with(density) { FloatingBottomBarMetrics.InnerPadding.toPx() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = FloatingBottomBarMetrics.OuterHorizontalMargin),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = maxDockWidth)
                .fillMaxWidth()
                .height(FloatingBottomBarMetrics.BarHeight)
        ) {
            val innerWidthDp = (maxWidth - FloatingBottomBarMetrics.InnerPadding * 2).coerceAtLeast(1.dp)
            val slotWidth = innerWidthDp / count
            val innerWidthPx = with(density) { innerWidthDp.toPx() }.coerceAtLeast(1f)
            val slotWidthPx = innerWidthPx / count

            val gestureModifier = Modifier.pointerInput(count, innerWidthPx, isLtr) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()

                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    val startInnerX = down.position.x - innerPaddingPx
                    val startLogicalX = FloatingBottomBarMath.toLogicalX(startInnerX, innerWidthPx, isLtr)
                    var activeIdx = FloatingBottomBarMath.indexForLogicalX(startLogicalX, slotWidthPx, count)
                    var dragging = false
                    var lastLogicalX = startLogicalX
                    var lastTimeMs = down.uptimeMillis

                    state.onPointerDown(activeIdx)

                    var committed = false
                    var endPhysicalVelocityX = 0f

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            endPhysicalVelocityX = velocityTracker.calculateVelocity().x
                            committed = true
                            break
                        }

                        val physicalInnerX = change.position.x - innerPaddingPx
                        val logicalX = FloatingBottomBarMath.toLogicalX(physicalInnerX, innerWidthPx, isLtr)
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (!dragging && abs(logicalX - startLogicalX) >= touchSlop) {
                            dragging = true
                        }

                        if (dragging) {
                            change.consume()
                            val overshoot = physicalInnerX - physicalInnerX.coerceIn(0f, innerWidthPx)
                            val rb = FloatingBottomBarMath.rubberBand(overshoot, overdragLimitPx)
                            val targetPos = FloatingBottomBarMath.lensPositionForLogicalX(
                                logicalX = logicalX,
                                slotWidthPx = slotWidthPx,
                                tabsCount = count
                            )
                            val dtMs = (change.uptimeMillis - lastTimeMs).coerceAtLeast(1L)
                            val instVel = abs((logicalX - lastLogicalX) / slotWidthPx) / (dtMs / 1000f)
                            val targetJelly = 0.16f * FloatingBottomBarMath.saturate(instVel / 3.5f)

                            state.onPointerDrag(
                                targetLensPos = targetPos,
                                rubberBandPx = rb,
                                targetJelly = targetJelly
                            )

                            val hoveredIdx = FloatingBottomBarMath.indexForLogicalX(logicalX, slotWidthPx, count)
                            if (hoveredIdx != activeIdx) {
                                activeIdx = hoveredIdx
                                state.highlightedIndex = hoveredIdx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }

                        lastLogicalX = logicalX
                        lastTimeMs = change.uptimeMillis
                    }

                    var finalIndex = if (committed) activeIdx else currentSelected
                    if (committed && dragging) {
                        val logicalVelocityX = FloatingBottomBarMath.toLogicalVelocity(endPhysicalVelocityX, isLtr)
                        val projected = FloatingBottomBarMath.projectFlingIndex(
                            currentLensPos = state.lensPos.value,
                            logicalVelocityX = logicalVelocityX,
                            slotWidthPx = slotWidthPx,
                            anchorIndex = activeIdx,
                            tabsCount = count
                        )
                        if (projected != finalIndex) {
                            finalIndex = projected
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }

                    state.onPointerFinish(finalIndex)

                    if (committed && finalIndex != currentSelected) {
                        currentOnSelected(finalIndex)
                    }
                }
            }

            val transforms = state.computeTransforms(
                slotWidthPx = slotWidthPx,
                stretchReferencePx = stretchReferencePx,
                isLtr = isLtr
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(gestureModifier)
            ) {
                val tabsRow: @Composable (overrideScale: (() -> Float)?, hiddenLayer: Boolean) -> Unit =
                    { overrideScale, hiddenLayer ->
                        FloatingBottomBarTabsRow(
                            tabs = tabs,
                            safeSelected = safeSelected,
                            state = state,
                            slotWidth = slotWidth,
                            overrideScale = overrideScale,
                            isHiddenLayer = hiddenLayer,
                            onAccessibilitySelect = { idx ->
                                if (idx != currentSelected) {
                                    currentOnSelected(idx)
                                }
                            }
                        )
                    }

                when (style) {
                    BottomBarStyle.LIQUID_GLASS -> {
                        LiquidGlassBottomBarSkin(
                            backdrop = backdrop,
                            state = state,
                            transforms = transforms,
                            slotWidth = slotWidth,
                            slotWidthPx = slotWidthPx,
                            innerPaddingPx = innerPaddingPx,
                            isLtr = isLtr,
                            tabsRow = tabsRow
                        )
                    }

                    BottomBarStyle.MATERIAL_EXPRESSIVE -> {
                        MaterialExpressiveBottomBarSkin(
                            transforms = transforms,
                            slotWidth = slotWidth,
                            tabsRow = { tabsRow(null, false) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 共享 Tab 内容行（图标尺寸、间距、文字排版与语义完全一致）。
 */
@Composable
internal fun FloatingBottomBarTabsRow(
    tabs: List<ExpressiveNavTab>,
    safeSelected: Int,
    state: FloatingBottomBarState,
    slotWidth: Dp,
    overrideScale: (() -> Float)? = null,
    isHiddenLayer: Boolean = false,
    onAccessibilitySelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val pressVal = state.pressProgress.value.coerceIn(0f, 1f)
    val lensPosVal = state.lensPos.value

    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { index, tab ->
            val isActive = index == state.highlightedIndex
            val lensCoverage = (1f - abs(lensPosVal - index)).coerceIn(0f, 1f)
            val isHighlighted = isActive || lensCoverage > 0.5f

            val itemTint by animateColorAsState(
                targetValue = if (isHighlighted) {
                    scheme.primary
                } else {
                    scheme.onSurfaceVariant
                },
                animationSpec = spring(stiffness = 550f),
                label = "dock_tab_tint_$index"
            )

            val scaleProvider = overrideScale ?: { 1f + 0.09f * pressVal * lensCoverage }

            Column(
                modifier = Modifier
                    .width(slotWidth)
                    .fillMaxHeight()
                    .then(
                        if (isHiddenLayer) {
                            Modifier
                        } else {
                            Modifier.semantics {
                                selected = index == safeSelected
                                role = Role.Tab
                                onClick(label = tab.label) {
                                    onAccessibilitySelect(index)
                                    true
                                }
                            }
                        }
                    )
                    .graphicsLayer {
                        val s = scaleProvider()
                        scaleX = s
                        scaleY = s
                    },
                verticalArrangement = Arrangement.spacedBy(
                    FloatingBottomBarMetrics.IconLabelSpacing,
                    Alignment.CenterVertically
                ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = if (isHiddenLayer) null else tab.label,
                    tint = itemTint,
                    modifier = Modifier.size(FloatingBottomBarMetrics.IconSize)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isHighlighted) FontWeight.SemiBold else FontWeight.Medium,
                    color = itemTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Material Design 3 Expressive 外观层（仅负责 MD3 视觉材质，与液态玻璃共享全部尺寸与逻辑）。
 */
@Composable
private fun MaterialExpressiveBottomBarSkin(
    transforms: FloatingBottomBarTransforms,
    slotWidth: Dp,
    tabsRow: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val pillShape = FloatingBottomBarMetrics.PillShape
    val barBg = scheme.surfaceContainerHigh
    val lensBaseBg = scheme.primary.copy(alpha = 0.14f).compositeOver(scheme.surfaceContainerHighest)
    val lensColor = scheme.onSurface
        .copy(alpha = 0.08f * transforms.pressProgress)
        .compositeOver(lensBaseBg)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. MD3 悬浮胶囊底座
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = transforms.barTranslationX
                    scaleX = transforms.barScaleX
                    scaleY = transforms.barScaleY
                }
                .shadow(
                    elevation = 12.dp,
                    shape = pillShape,
                    ambientColor = Color.Black.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.32f)
                )
                .background(barBg, pillShape)
                .border(
                    width = 0.75.dp,
                    color = scheme.outlineVariant.copy(alpha = 0.32f),
                    shape = pillShape
                )
        )

        // 2. MD3 色调弹性胶囊指示器（与液态玻璃共用 indicatorTranslationX / Scale）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(FloatingBottomBarMetrics.InnerPadding),
            contentAlignment = Alignment.CenterStart
        ) {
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
                    .background(lensColor, pillShape)
            )
        }

        // 3. 共享 Tab 内容行
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = transforms.barTranslationX
                    scaleX = transforms.barScaleX
                    scaleY = transforms.barScaleY
                }
                .padding(FloatingBottomBarMetrics.InnerPadding)
        ) {
            tabsRow()
        }
    }
}

/**
 * 兼容入口：直接以 MD3 Expressive 外观渲染统一悬浮底栏。
 */
@Composable
fun ExpressiveFloatingBottomBar(
    tabs: List<ExpressiveNavTab>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    UnifiedFloatingBottomBar(
        tabs = tabs,
        selectedIndex = selectedIndex,
        onSelected = onSelected,
        style = BottomBarStyle.MATERIAL_EXPRESSIVE,
        backdrop = null,
        modifier = modifier
    )
}
