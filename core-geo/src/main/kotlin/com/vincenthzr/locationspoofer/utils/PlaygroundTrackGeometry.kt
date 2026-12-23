package com.vincenthzr.locationspoofer.utils

import com.vincenthzr.locationspoofer.utils.CoordinateUtils.LatLng
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 标准田径场跑道几何参数（两条平行直道 + 两个半圆弯道）。
 *
 * 所有几何计算均为纯数学函数，与平台/地图引擎解耦，便于单元测试并在高德/Google/开放地图共用。
 */
data class PlaygroundTrackSpec(
    val centerLat: Double,
    val centerLng: Double,
    /** 直道朝向顺时针旋转角（度），0° 表示直道沿正南北方向 */
    val rotationDeg: Double = 0.0,
    /** 单条直道长度（米），标准 400m 田径场为 84.39m */
    val straightLengthM: Double = STANDARD_400M_STRAIGHT_M,
    /** 半圆弯道半径（米），标准 400m 内圈实跑线为 36.80m（总宽 = 2 * curveRadiusM） */
    val curveRadiusM: Double = STANDARD_400M_RADIUS_M,
    /** 起跑点沿闭合跑道的归一化位置 [0.0, 1.0)；0.0 = 东侧直道中点，按逆时针方向递增 */
    val startFraction: Double = 0.0
) {
    /** 单圈周长（米）= 2 * 直道长 + 2 * π * 弯道半径 */
    val lapDistanceM: Double
        get() = 2.0 * straightLengthM + 2.0 * PI * curveRadiusM

    /** 操场外廓总长（米）= 直道长 + 2 * 弯道半径 */
    val totalLengthM: Double
        get() = straightLengthM + 2.0 * curveRadiusM

    /** 操场外廓总宽（米）= 2 * 弯道半径 */
    val totalWidthM: Double
        get() = 2.0 * curveRadiusM

    fun sanitized(): PlaygroundTrackSpec = copy(
        centerLat = centerLat.coerceIn(-85.0, 85.0),
        centerLng = ((centerLng + 180.0) % 360.0 + 360.0) % 360.0 - 180.0,
        rotationDeg = ((rotationDeg % 360.0) + 360.0) % 360.0,
        straightLengthM = straightLengthM.coerceIn(MIN_STRAIGHT_M, MAX_STRAIGHT_M),
        curveRadiusM = curveRadiusM.coerceIn(MIN_RADIUS_M, MAX_RADIUS_M),
        startFraction = ((startFraction % 1.0) + 1.0) % 1.0
    )

    companion object {
        const val MIN_STRAIGHT_M = 20.0
        const val MAX_STRAIGHT_M = 160.0
        const val MIN_RADIUS_M = 10.0
        const val MAX_RADIUS_M = 70.0

        /** IAAF 标准 400m 跑道第 1 道实跑线（36.5 + 0.3 = 36.80m，周长精确 400.00m） */
        const val STANDARD_400M_STRAIGHT_M = 84.39
        const val STANDARD_400M_RADIUS_M = 36.80

        /** 常见 300m 校园操场（周长 300.0m） */
        const val STANDARD_300M_STRAIGHT_M = 60.0
        const val STANDARD_300M_RADIUS_M = 28.65

        /** 常见 200m 小型操场（周长 200.0m） */
        const val STANDARD_200M_STRAIGHT_M = 40.0
        const val STANDARD_200M_RADIUS_M = 19.10

        fun standard400m(centerLat: Double, centerLng: Double): PlaygroundTrackSpec =
            PlaygroundTrackSpec(
                centerLat = centerLat,
                centerLng = centerLng,
                straightLengthM = STANDARD_400M_STRAIGHT_M,
                curveRadiusM = STANDARD_400M_RADIUS_M
            )

        fun standard300m(centerLat: Double, centerLng: Double): PlaygroundTrackSpec =
            PlaygroundTrackSpec(
                centerLat = centerLat,
                centerLng = centerLng,
                straightLengthM = STANDARD_300M_STRAIGHT_M,
                curveRadiusM = STANDARD_300M_RADIUS_M
            )

        fun standard200m(centerLat: Double, centerLng: Double): PlaygroundTrackSpec =
            PlaygroundTrackSpec(
                centerLat = centerLat,
                centerLng = centerLng,
                straightLengthM = STANDARD_200M_STRAIGHT_M,
                curveRadiusM = STANDARD_200M_RADIUS_M
            )
    }
}

/**
 * 标准操场跑道轨迹生成器。
 *
 * 按弧长均匀采样生成闭合跑道点列（首点与尾点完全重合，满足 [RoutePath.isClosedLoop]）：
 * - 默认生成**逆时针**点列；顺时针运行可直接传 `clockwise = true` 或对闭合点列执行 `reversed()`；
 * - 起点精确对应 `startFraction`，切换顺/逆时针时起跑点保持不变；
 * - 弯道平滑采样，相邻点方位角差 < 6°，避免运动 App 将拐角误判为 GPS 漂移。
 */
object PlaygroundTrackGeometry {

    const val DEFAULT_SAMPLE_COUNT = 96

    /**
     * 按 [spec] 生成闭合跑道坐标列表，共 `samples + 1` 个点（`first() == last()`）。
     */
    fun generateTrackPoints(
        spec: PlaygroundTrackSpec,
        clockwise: Boolean = false,
        samples: Int = DEFAULT_SAMPLE_COUNT
    ): List<LatLng> {
        val s = spec.sanitized()
        val count = max(32, samples)
        val perimeter = s.lapDistanceM
        val rotRad = Math.toRadians(s.rotationDeg)
        val cosR = cos(rotRad)
        val sinR = sin(rotRad)
        val latRad = Math.toRadians(s.centerLat)
        val cosLat = cos(latRad).coerceAtLeast(1e-6)

        val points = ArrayList<LatLng>(count + 1)
        for (i in 0..count) {
            val step = if (i == count) 0.0 else i.toDouble() / count
            val rawFrac = if (clockwise) s.startFraction - step else s.startFraction + step
            val frac = ((rawFrac % 1.0) + 1.0) % 1.0
            val (localX, localY) = sampleLocalStadium(
                distanceAlongM = frac * perimeter,
                straightLengthM = s.straightLengthM,
                curveRadiusM = s.curveRadiusM
            )
            // 顺时针旋转 rotationDeg：正北(0, 1) 顺时针转 90° → 正东(1, 0)
            val eastM = localX * cosR + localY * sinR
            val northM = -localX * sinR + localY * cosR

            val lat = s.centerLat + Math.toDegrees(northM / GeoMath.EARTH_RADIUS_M)
            val lng = s.centerLng + Math.toDegrees(eastM / (GeoMath.EARTH_RADIUS_M * cosLat))
            points.add(LatLng(lat, lng))
        }
        // 确保闭合点与起点二进制完全一致
        points[points.lastIndex] = points[0]
        return points
    }

    /**
     * 将跑道中心沿正东/正北平移指定米数（用于地图 1m 微调按钮）。
     */
    fun offsetCenter(spec: PlaygroundTrackSpec, eastM: Double, northM: Double): PlaygroundTrackSpec {
        val s = spec.sanitized()
        val cosLat = cos(Math.toRadians(s.centerLat)).coerceAtLeast(1e-6)
        val newLat = s.centerLat + Math.toDegrees(northM / GeoMath.EARTH_RADIUS_M)
        val newLng = s.centerLng + Math.toDegrees(eastM / (GeoMath.EARTH_RADIUS_M * cosLat))
        return s.copy(centerLat = newLat, centerLng = newLng).sanitized()
    }

    /**
     * 按比例等比缩放跑道尺寸（直道长度与弯道半径同步乘以 [scaleFactor]，用于地图双指捏合缩放）。
     */
    fun scaleTrack(spec: PlaygroundTrackSpec, scaleFactor: Double): PlaygroundTrackSpec {
        val s = spec.sanitized()
        if (scaleFactor <= 0.0 || !scaleFactor.isFinite()) return s
        val minScale = max(
            PlaygroundTrackSpec.MIN_STRAIGHT_M / s.straightLengthM,
            PlaygroundTrackSpec.MIN_RADIUS_M / s.curveRadiusM
        )
        val maxScale = minOf(
            PlaygroundTrackSpec.MAX_STRAIGHT_M / s.straightLengthM,
            PlaygroundTrackSpec.MAX_RADIUS_M / s.curveRadiusM
        )
        val clamped = scaleFactor.coerceIn(minScale, maxScale)
        return s.copy(
            straightLengthM = s.straightLengthM * clamped,
            curveRadiusM = s.curveRadiusM * clamped
        ).sanitized()
    }

    /**
     * 将地图上点击的任意坐标 [target] 吸附到跑道闭合线上，返回最近点对应的归一化起跑点位置 [0.0, 1.0)。
     */
    fun nearestStartFraction(spec: PlaygroundTrackSpec, target: LatLng): Double {
        val s = spec.sanitized()
        val cosLat = cos(Math.toRadians(s.centerLat)).coerceAtLeast(1e-6)
        val eastM = Math.toRadians(target.lng - s.centerLng) * GeoMath.EARTH_RADIUS_M * cosLat
        val northM = Math.toRadians(target.lat - s.centerLat) * GeoMath.EARTH_RADIUS_M

        // 逆旋转回跑道未旋转局部坐标（x=东, y=北）
        val rotRad = Math.toRadians(s.rotationDeg)
        val cosR = cos(rotRad)
        val sinR = sin(rotRad)
        val localX = eastM * cosR - northM * sinR
        val localY = eastM * sinR + northM * cosR

        val h = s.straightLengthM / 2.0
        val r = s.curveRadiusM
        val halfArc = PI * r
        val perimeter = s.lapDistanceM.coerceAtLeast(1.0)

        // 分别计算到 4 段几何体（东直道、北半圆、西直道、南半圆）的最近点与距离平方
        var bestDistSq = Double.POSITIVE_INFINITY
        var bestAlongM = 0.0

        fun consider(px: Double, py: Double, alongM: Double) {
            val dx = localX - px
            val dy = localY - py
            val dSq = dx * dx + dy * dy
            if (dSq < bestDistSq) {
                bestDistSq = dSq
                bestAlongM = alongM
            }
        }

        // 1. 东直道：x = +r, y ∈ [-h, +h]
        val yEast = localY.coerceIn(-h, h)
        val alongEast = if (yEast >= 0.0) yEast else perimeter - (-yEast)
        consider(r, yEast, alongEast)

        // 2. 西直道：x = -r, y ∈ [-h, +h]
        val yWest = localY.coerceIn(-h, h)
        val alongWest = h + halfArc + (h - yWest)
        consider(-r, yWest, alongWest)

        // 3. 北半圆：圆心 (0, +h)，角度 θ ∈ [0, π]
        val northAngle = kotlin.math.atan2(localY - h, localX)
            .let { a -> if (a < 0.0) (if (localX >= 0.0) 0.0 else PI) else a.coerceIn(0.0, PI) }
        consider(r * cos(northAngle), h + r * sin(northAngle), h + northAngle * r)

        // 4. 南半圆：圆心 (0, -h)，角度 φ ∈ [π, 2π]
        val rawSouth = kotlin.math.atan2(localY + h, localX)
        val southAngle = if (rawSouth <= 0.0) {
            (rawSouth + 2.0 * PI).coerceIn(PI, 2.0 * PI)
        } else {
            if (localX >= 0.0) 2.0 * PI else PI
        }
        consider(
            r * cos(southAngle),
            -h + r * sin(southAngle),
            h + halfArc + s.straightLengthM + (southAngle - PI) * r
        )

        return (((bestAlongM / perimeter) % 1.0) + 1.0) % 1.0
    }

    /**
     * 按弧长在未旋转的局部平面坐标系（x=东, y=北，中心为原点）上采样逆时针跑道点。
     *
     * `distanceAlongM = 0` 对应东侧直道中点 `(+R, 0)`，沿逆时针方向依次经过：
     * 东直道上半段 → 北半圆弯道 → 西直道 → 南半圆弯道 → 东直道下半段。
     */
    internal fun sampleLocalStadium(
        distanceAlongM: Double,
        straightLengthM: Double,
        curveRadiusM: Double
    ): Pair<Double, Double> {
        val h = straightLengthM / 2.0
        val r = curveRadiusM
        val halfArc = PI * r
        val perimeter = 2.0 * straightLengthM + 2.0 * halfArc
        var d = ((distanceAlongM % perimeter) + perimeter) % perimeter

        // 1. 东直道上半段：(+r, 0) -> (+r, +h)
        if (d <= h) {
            return r to d
        }
        d -= h

        // 2. 北半圆弯道：圆心 (0, +h)，角度 0 -> π
        if (d <= halfArc) {
            val angle = d / r
            return (r * cos(angle)) to (h + r * sin(angle))
        }
        d -= halfArc

        // 3. 西直道：(-r, +h) -> (-r, -h)
        if (d <= straightLengthM) {
            return (-r) to (h - d)
        }
        d -= straightLengthM

        // 4. 南半圆弯道：圆心 (0, -h)，角度 π -> 2π
        if (d <= halfArc) {
            val angle = PI + d / r
            return (r * cos(angle)) to (-h + r * sin(angle))
        }
        d -= halfArc

        // 5. 东直道下半段：(+r, -h) -> (+r, 0)
        return r to (-h + d)
    }

    /** 计算 4 个快捷起跑点（东/右直道中点、北/上弯道顶点、西/左直道中点、南/下弯道顶点）的归一化位置。 */
    fun quickStartFractions(spec: PlaygroundTrackSpec): List<Double> {
        val s = spec.sanitized()
        val p = s.lapDistanceM.coerceAtLeast(1.0)
        val halfStraight = s.straightLengthM / 2.0
        val quarterArc = 0.5 * PI * s.curveRadiusM
        return listOf(
            0.0,
            ((halfStraight + quarterArc) / p) % 1.0,
            0.5,
            ((0.5 * p + halfStraight + quarterArc) / p) % 1.0
        )
    }

    /** 格式化跑道周长用于 UI 显示，如 `400m` 或 `398.5m`。 */
    fun formatMeters(meters: Double): String {
        val rounded = (meters * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()}m" else "${rounded}m"
    }
}
