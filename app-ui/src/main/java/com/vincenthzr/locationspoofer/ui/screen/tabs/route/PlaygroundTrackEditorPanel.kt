package com.vincenthzr.locationspoofer.ui.screen.tabs.route

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Stadium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenthzr.locationspoofer.ui.R
import com.vincenthzr.locationspoofer.utils.PlaygroundTrackGeometry
import com.vincenthzr.locationspoofer.utils.PlaygroundTrackSpec
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 操场跑道预设地图精调面板（纯 MD3 Expressive 无阴影色调卡片）：
 * - 支持地图手势平移（「拖动地图移位」开关）与 1m 方向步进微调两者结合
 * - 支持 400m / 300m / 200m 标准预设一键切换，以及直道长度、弯道半径、旋转角度、起跑点自由精调
 * - 支持折叠精调面板以完整查看卫星图操场，支持一键收藏与确认使用
 */
@Composable
fun PlaygroundTrackEditorPanel(
    spec: PlaygroundTrackSpec,
    followMapPan: Boolean,
    onToggleFollowMapPan: (Boolean) -> Unit,
    onMoveToMapCenter: () -> Unit,
    onSelectPreset: (PlaygroundTrackSpec) -> Unit,
    onNudgeMeters: (eastM: Double, northM: Double) -> Unit,
    onRotationChange: (Double) -> Unit,
    onStraightLengthChange: (Double) -> Unit,
    onCurveRadiusChange: (Double) -> Unit,
    onStartFractionChange: (Double) -> Unit,
    onSaveRoute: () -> Unit,
    onApply: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val lapStr = PlaygroundTrackGeometry.formatMeters(spec.lapDistanceM)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = RoundedCornerShape(28.dp),
        color = scheme.surfaceContainerHigh.copy(alpha = 0.97f),
        contentColor = scheme.onSurface,
        shadowElevation = 0.dp,
        tonalElevation = 3.dp,
        border = BorderStroke(
            width = 0.75.dp,
            color = scheme.outlineVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 顶部标题与实时跑道周长胶囊 + 折叠开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(scheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Stadium,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.playground_preset_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.playground_preset_lap_summary,
                            lapStr,
                            spec.totalLengthM.roundToInt(),
                            spec.totalWidthM.roundToInt()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cancel),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // 手势模式切换（调跑道：点击放起点+拖动/双指缩转 vs 移地图：自由拖动缩放地图）+ 移到中心
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = followMapPan,
                    onClick = { onToggleFollowMapPan(true) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.OpenWith,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.playground_mode_edit_track),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.onPrimaryContainer,
                        selectedLeadingIconColor = scheme.onPrimaryContainer
                    )
                )

                FilterChip(
                    selected = !followMapPan,
                    onClick = { onToggleFollowMapPan(false) },
                    modifier = Modifier.weight(1f),
                    shape = CircleShape,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Map,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.playground_mode_move_map),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = scheme.primaryContainer,
                        selectedLabelColor = scheme.onPrimaryContainer,
                        selectedLeadingIconColor = scheme.onPrimaryContainer
                    )
                )

                FilledTonalButton(
                    onClick = onMoveToMapCenter,
                    modifier = Modifier.height(34.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.playground_move_to_center),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            }

            // 常见标准操场规格一键切换（常驻外露，选完即可直接点击屏幕放置起点）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    Triple(
                        stringResource(R.string.playground_spec_400m),
                        PlaygroundTrackSpec.STANDARD_400M_STRAIGHT_M,
                        PlaygroundTrackSpec.STANDARD_400M_RADIUS_M
                    ),
                    Triple(
                        stringResource(R.string.playground_spec_300m),
                        PlaygroundTrackSpec.STANDARD_300M_STRAIGHT_M,
                        PlaygroundTrackSpec.STANDARD_300M_RADIUS_M
                    ),
                    Triple(
                        stringResource(R.string.playground_spec_200m),
                        PlaygroundTrackSpec.STANDARD_200M_STRAIGHT_M,
                        PlaygroundTrackSpec.STANDARD_200M_RADIUS_M
                    )
                )
                presets.forEach { (label, straight, radius) ->
                    val isSelected = abs(spec.straightLengthM - straight) < 0.6 &&
                        abs(spec.curveRadiusM - radius) < 0.6
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest,
                        contentColor = if (isSelected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable {
                                onSelectPreset(
                                    spec.copy(
                                        straightLengthM = straight,
                                        curveRadiusM = radius
                                    )
                                )
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            // 可折叠精调区：1m 微调 + 旋转/直道/弯道/起跑点
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 228.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    // 2. 位置 1m 精调方向键
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.playground_nudge_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(
                            Triple("←", -1.0, 0.0),
                            Triple("↑", 0.0, 1.0),
                            Triple("↓", 0.0, -1.0),
                            Triple("→", 1.0, 0.0)
                        ).forEach { (arrow, dx, dy) ->
                            Surface(
                                shape = CircleShape,
                                color = scheme.surfaceContainerHighest,
                                contentColor = scheme.onSurface,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 30.dp)
                                    .clip(CircleShape)
                                    .clickable { onNudgeMeters(dx, dy) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = arrow,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // 3. 旋转角度（0° ~ 180°）
                    TrackFineSliderRow(
                        label = stringResource(R.string.playground_rotation_label),
                        valueText = "${String.format(Locale.US, "%.0f", spec.rotationDeg % 180.0)}°",
                        value = (spec.rotationDeg % 180.0).toFloat(),
                        valueRange = 0f..180f,
                        onValueChange = { onRotationChange(it.toDouble()) },
                        onDecrement = { onRotationChange((spec.rotationDeg - 1.0 + 180.0) % 180.0) },
                        onIncrement = { onRotationChange((spec.rotationDeg + 1.0) % 180.0) }
                    )

                    // 4. 直道长度
                    TrackFineSliderRow(
                        label = stringResource(R.string.playground_straight_label),
                        valueText = "${String.format(Locale.US, "%.1f", spec.straightLengthM)}m",
                        value = spec.straightLengthM.toFloat(),
                        valueRange = PlaygroundTrackSpec.MIN_STRAIGHT_M.toFloat()..PlaygroundTrackSpec.MAX_STRAIGHT_M.toFloat(),
                        onValueChange = { onStraightLengthChange((it * 2f).roundToInt() / 2.0) },
                        onDecrement = { onStraightLengthChange(spec.straightLengthM - 1.0) },
                        onIncrement = { onStraightLengthChange(spec.straightLengthM + 1.0) }
                    )

                    // 5. 弯道半径（同时标注总宽 2R）
                    TrackFineSliderRow(
                        label = stringResource(R.string.playground_radius_label, spec.totalWidthM.roundToInt()),
                        valueText = "${String.format(Locale.US, "%.1f", spec.curveRadiusM)}m",
                        value = spec.curveRadiusM.toFloat(),
                        valueRange = PlaygroundTrackSpec.MIN_RADIUS_M.toFloat()..PlaygroundTrackSpec.MAX_RADIUS_M.toFloat(),
                        onValueChange = { onCurveRadiusChange((it * 2f).roundToInt() / 2.0) },
                        onDecrement = { onCurveRadiusChange(spec.curveRadiusM - 0.5) },
                        onIncrement = { onCurveRadiusChange(spec.curveRadiusM + 0.5) }
                    )

                    // 6. 起跑点位置（沿跑道 0%~100% + 4 个快捷锚点）
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        TrackFineSliderRow(
                            label = stringResource(R.string.playground_start_point_label),
                            valueText = "${(spec.startFraction * 100.0).roundToInt()}%",
                            value = spec.startFraction.toFloat(),
                            valueRange = 0f..0.99f,
                            onValueChange = { onStartFractionChange(it.toDouble()) },
                            onDecrement = { onStartFractionChange((spec.startFraction - 0.02 + 1.0) % 1.0) },
                            onIncrement = { onStartFractionChange((spec.startFraction + 0.02) % 1.0) }
                        )
                        val quickFracs = PlaygroundTrackGeometry.quickStartFractions(spec)
                        val quickLabels = listOf(
                            stringResource(R.string.playground_start_east),
                            stringResource(R.string.playground_start_north),
                            stringResource(R.string.playground_start_west),
                            stringResource(R.string.playground_start_south)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickLabels.forEachIndexed { i, label ->
                                val targetFrac = quickFracs[i]
                                val dist = minOf(
                                    abs(spec.startFraction - targetFrac),
                                    1.0 - abs(spec.startFraction - targetFrac)
                                )
                                val selected = dist < 0.03
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerHighest,
                                    contentColor = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .clickable { onStartFractionChange(targetFrac) }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 底部主操作栏：一键收藏 + 使用此跑道
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onSaveRoute,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.secondaryContainer,
                        contentColor = scheme.onSecondaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.bookmark),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onApply,
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.playground_use_track),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackFineSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDecrement)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.primary
                )
                Surface(
                    shape = CircleShape,
                    color = scheme.surfaceContainerHighest,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onIncrement)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceContainerHighest
            )
        )
    }
}
