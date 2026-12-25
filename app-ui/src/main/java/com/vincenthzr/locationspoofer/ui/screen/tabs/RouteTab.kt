package com.vincenthzr.locationspoofer.ui.screen.tabs

import android.annotation.SuppressLint
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincenthzr.locationspoofer.ui.R
import com.vincenthzr.locationspoofer.data.model.*
import com.vincenthzr.locationspoofer.ui.components.AppMapController
import com.vincenthzr.locationspoofer.ui.components.AppMapMarker
import com.vincenthzr.locationspoofer.ui.components.MapTypeDialog
import com.vincenthzr.locationspoofer.ui.components.MarkerType
import com.vincenthzr.locationspoofer.ui.components.map.excludeFromMapTouch
import com.vincenthzr.locationspoofer.ui.screen.AppPoiItem
import com.vincenthzr.locationspoofer.ui.screen.HomeSearchBar
import com.vincenthzr.locationspoofer.ui.screen.performPoiSearch
import com.vincenthzr.locationspoofer.ui.screen.tabs.route.*
import com.vincenthzr.locationspoofer.ui.theme.AccentBlue
import com.vincenthzr.locationspoofer.ui.theme.AccentOrange
import com.vincenthzr.locationspoofer.ui.theme.noRippleClickable
import com.vincenthzr.locationspoofer.ui.components.MapCoverageHelper
import com.vincenthzr.locationspoofer.viewmodel.prepareRouteSimulationOptions
import com.vincenthzr.locationspoofer.viewmodel.MainViewModel
import com.vincenthzr.locationspoofer.viewmodel.setAltitude
import com.vincenthzr.locationspoofer.viewmodel.setAltitudeVariation
import com.vincenthzr.locationspoofer.viewmodel.ManageDataViewModel
import com.vincenthzr.locationspoofer.viewmodel.addRoutePoint
import com.vincenthzr.locationspoofer.viewmodel.applyPlaygroundTrackPreset
import com.vincenthzr.locationspoofer.viewmodel.cancelPlaygroundTrackEditor
import com.vincenthzr.locationspoofer.viewmodel.fetchCurrentLocation
import com.vincenthzr.locationspoofer.viewmodel.finishSelectingPoints
import com.vincenthzr.locationspoofer.viewmodel.isDomesticEnvironment
import com.vincenthzr.locationspoofer.viewmodel.movePlaygroundTrackTo
import com.vincenthzr.locationspoofer.viewmodel.nudgePlaygroundTrack
import com.vincenthzr.locationspoofer.viewmodel.openPlaygroundTrackEditor
import com.vincenthzr.locationspoofer.viewmodel.performLocalSearch
import com.vincenthzr.locationspoofer.viewmodel.persistPlaygroundTrackSpec
import com.vincenthzr.locationspoofer.viewmodel.placePlaygroundStartAt
import com.vincenthzr.locationspoofer.viewmodel.restartSelectingPoints
import com.vincenthzr.locationspoofer.viewmodel.setCustomSpeedMs
import com.vincenthzr.locationspoofer.viewmodel.setEnableGlobalNativeSteps
import com.vincenthzr.locationspoofer.viewmodel.setEnableStepSimulation
import com.vincenthzr.locationspoofer.viewmodel.setIsAutoCadence
import com.vincenthzr.locationspoofer.viewmodel.setLiveSpeed
import com.vincenthzr.locationspoofer.viewmodel.setMapEngine
import com.vincenthzr.locationspoofer.viewmodel.setMapType
import com.vincenthzr.locationspoofer.viewmodel.setPlaygroundFollowMapPan
import com.vincenthzr.locationspoofer.viewmodel.setRouteClockwise
import com.vincenthzr.locationspoofer.viewmodel.setRouteRunMode
import com.vincenthzr.locationspoofer.viewmodel.setRouteSimMode
import com.vincenthzr.locationspoofer.viewmodel.setRouteStopMode
import com.vincenthzr.locationspoofer.viewmodel.setRouteTargetDistanceM
import com.vincenthzr.locationspoofer.viewmodel.setRouteTargetLaps
import com.vincenthzr.locationspoofer.viewmodel.setSatelliteCount
import com.vincenthzr.locationspoofer.viewmodel.setSearchMode
import com.vincenthzr.locationspoofer.viewmodel.setStepCadenceSpm
import com.vincenthzr.locationspoofer.viewmodel.setStepGrowWhenStill
import com.vincenthzr.locationspoofer.viewmodel.setStepNativeMode
import com.vincenthzr.locationspoofer.viewmodel.requestStepNativeGuardReset
import com.vincenthzr.locationspoofer.viewmodel.setRouteLateralDeviation
import com.vincenthzr.locationspoofer.viewmodel.setStopAtDestination
import com.vincenthzr.locationspoofer.viewmodel.setUseRealRoute
import com.vincenthzr.locationspoofer.viewmodel.startRoutePlanning
import com.vincenthzr.locationspoofer.viewmodel.stopRoutePlanning
import com.vincenthzr.locationspoofer.viewmodel.toggleEnableJitter
import com.vincenthzr.locationspoofer.viewmodel.toggleMockBluetooth
import com.vincenthzr.locationspoofer.viewmodel.toggleMockCell
import com.vincenthzr.locationspoofer.viewmodel.toggleMockWifi
import com.vincenthzr.locationspoofer.viewmodel.transformPlaygroundTrack
import com.vincenthzr.locationspoofer.viewmodel.undoLastRoutePoint
import com.vincenthzr.locationspoofer.viewmodel.updatePlaygroundTrackSpec
import com.vincenthzr.locationspoofer.utils.CoordinateUtils
import com.vincenthzr.locationspoofer.utils.GeoMath
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalSharedTransitionApi::class)
@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun RouteTab(
    viewModel: MainViewModel,
    uiState: AppState,
    mapController: AppMapController?,
    isActive: Boolean = true,
    bottomBarHeight: Dp = 90.dp,
    onNavigateToSystemHookApps: () -> Unit = {},
    manageDataViewModel: ManageDataViewModel = koinViewModel()
) {
    val collectionRoutes by viewModel.collectionRoutes.collectAsState()
    val context = LocalContext.current
    var showMapTypeDialog by remember { mutableStateOf(false) }
    var showConfigDialog by remember { mutableStateOf(false) }
    var showSaveRouteDialog by remember { mutableStateOf(false) }
    var showSavedRoutesDialog by remember { mutableStateOf(false) }
    val isDomestic = viewModel.isDomesticEnvironment()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<AppPoiItem>>(emptyList()) }
    var showSearchResults by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }
    var searchBounds by remember { mutableStateOf(Rect.Zero) }
    var searchResultBounds by remember { mutableStateOf(Rect.Zero) }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    var bottomActionHeightPx by remember { mutableIntStateOf(0) }

    val stage = uiState.routePlanStage
    val isRunning = stage == RoutePlanStage.RUNNING
    val isManual = uiState.routeRunMode == RouteRunMode.MANUAL
    val routePoints = uiState.routePoints

    val submitSearch: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        if (uiState.searchMode == SearchMode.LOCAL) {
            coroutineScope.launch {
                val results = viewModel.performLocalSearch()
                searchResults = results
                showSearchResults = results.isNotEmpty()
                if (results.isEmpty()) {
                    Toast.makeText(context, context.getString(R.string.no_matching_local_data), Toast.LENGTH_SHORT).show()
                }
            }
        } else if (searchQuery.isNotBlank()) {
            performPoiSearch(
                context = context,
                mapEngine = uiState.mapEngine,
                keyword = searchQuery,
                isDomestic = isDomestic
            ) { r ->
                searchResults = r
                showSearchResults = r.isNotEmpty()
                if (r.isEmpty()) {
                    Toast.makeText(context, context.getString(R.string.no_search_results), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            searchFocusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = isSearchActive || showSearchResults) {
        isSearchActive = false
        showSearchResults = false
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    BackHandler(enabled = uiState.isEditingPlaygroundTrack && !isSearchActive && !showSearchResults) {
        viewModel.cancelPlaygroundTrackEditor()
    }

    val density = LocalDensity.current
    val bottomActionHeightDp = with(density) { bottomActionHeightPx.toDp() }

    LaunchedEffect(mapController, uiState.mapType, isActive) {
        if (!isActive) return@LaunchedEffect
        mapController?.setMapType(uiState.mapType)
    }

    val manageDataList = manageDataViewModel.uiState.collectAsState().value.dataList
    var liveMarker by remember { mutableStateOf<AppMapMarker?>(null) }
    LaunchedEffect(routePoints, mapController, manageDataList, isActive, collectionRoutes, uiState.selectedCollectionRouteId) {
        if (!isActive) return@LaunchedEffect
        val map = mapController ?: return@LaunchedEffect
        try {
        map.clear()
        collectionRoutes.firstOrNull { it.route.id == uiState.selectedCollectionRouteId }?.let {
            com.vincenthzr.locationspoofer.ui.components.CollectionRouteMapHelper.draw(map, it.route)
        }
        liveMarker = null
        val locations = manageDataList.map { it.location }
        MapCoverageHelper.drawCoverage(map, locations)

        if (routePoints.size >= 2) {
            map.addPolyline(
                routePoints.map { Pair(it.lat, it.lng) },
                android.graphics.Color.parseColor("#FF388BFD"),
                8f
            )
        }
        val isDenseClosedLoop = routePoints.size > 20 &&
            GeoMath.distance(
                CoordinateUtils.LatLng(routePoints.first().lat, routePoints.first().lng),
                CoordinateUtils.LatLng(routePoints.last().lat, routePoints.last().lng)
            ) <= 5.0

        if (isDenseClosedLoop) {
            val start = routePoints.first()
            map.addMarker(
                start.lat,
                start.lng,
                context.getString(R.string.route_start_badge),
                MarkerType.GREEN
            )
        } else {
            routePoints.forEachIndexed { idx, p ->
                val type = when {
                    idx == 0 -> MarkerType.GREEN
                    idx == routePoints.lastIndex && routePoints.size > 1 -> MarkerType.RED
                    else -> MarkerType.DEFAULT
                }
                if (uiState.useRealRoute && uiState.routePlanStage == RoutePlanStage.RUNNING && type == MarkerType.DEFAULT) {
                    return@forEachIndexed
                }
                val startBadge = context.getString(R.string.route_start_badge)
                val endBadge = context.getString(R.string.route_end_badge)
                val label = when (type) {
                    MarkerType.GREEN -> startBadge
                    MarkerType.RED -> endBadge
                    else -> "${idx + 1}"
                }
                map.addMarker(
                    p.lat,
                    p.lng,
                    if (type == MarkerType.RED && uiState.useRealRoute && uiState.routePlanStage == RoutePlanStage.RUNNING) endBadge else label,
                    type
                )
            }
        }

        if (uiState.isSpoofingActive) {
            val currentLat = uiState.latitudeInput.toDoubleOrNull()
            val currentLng = uiState.longitudeInput.toDoubleOrNull()
            if (currentLat != null && currentLng != null) {
                liveMarker = map.addMarker(
                    currentLat, currentLng,
                    context.getString(R.string.current_location),
                    MarkerType.ORANGE
                )
            }
        }
        } catch (t: Throwable) {
            com.vincenthzr.locationspoofer.ui.components.map.MapCrashLog.record(t, "RouteTab.effect.routePoints")
        }
    }

    val lat = uiState.latitudeInput.toDoubleOrNull()
    val lng = uiState.longitudeInput.toDoubleOrNull()
    LaunchedEffect(lat, lng, uiState.isSpoofingActive, uiState.routePlanStage) {
        if (uiState.isSpoofingActive && lat != null && lng != null) {
            if (uiState.routePlanStage != RoutePlanStage.RUNNING) {
                mapController?.animateCamera(lat, lng)
            }
            if (liveMarker != null) {
                liveMarker?.setPosition(lat, lng)
            } else {
                liveMarker = mapController?.addMarker(
                    lat, lng,
                    context.getString(R.string.current_location),
                    MarkerType.ORANGE
                )
            }
        }
    }

    LaunchedEffect(uiState.routePlanStage, routePoints, isActive, mapController, uiState.selectedCollectionRouteId) {
        if (!isActive) return@LaunchedEffect
        if ((uiState.routePlanStage == RoutePlanStage.RUNNING ||
                (uiState.routePlanStage == RoutePlanStage.READY && uiState.selectedCollectionRouteId != null)) && routePoints.size >= 2) {
            val padLeft = with(density) { 36.dp.roundToPx() }
            val padTop = with(density) { 80.dp.roundToPx() }
            val padRight = with(density) { 36.dp.roundToPx() }
            val effectiveBottomDp =
                if (bottomActionHeightDp > 0.dp) bottomActionHeightDp + bottomBarHeight + 24.dp else bottomBarHeight + 160.dp
            val padBottom =
                with(density) { effectiveBottomDp.roundToPx() }
            mapController?.fitBounds(
                points = routePoints.map { Pair(it.lat, it.lng) },
                paddingLeft = padLeft,
                paddingTop = padTop,
                paddingRight = padRight,
                paddingBottom = padBottom
            )
        }
    }

    SharedTransitionLayout {
        AnimatedContent(
            targetState = isSearchActive,
            transitionSpec = {
                androidx.compose.animation.EnterTransition.None togetherWith
                        androidx.compose.animation.ExitTransition.None
            },
            label = "route_search_transition"
        ) content@{ searchActive ->
            val searchModifier = Modifier
                .sharedElement(
                    sharedContentState = rememberSharedContentState(key = "route_search_bar"),
                    animatedVisibilityScope = this@content,
                    boundsTransform = { initialBounds, targetBounds ->
                        val isTopSearchTransition = (initialBounds.top < 350f && targetBounds.top > 350f) ||
                                (initialBounds.top > 350f && targetBounds.top < 350f)
                        if (isTopSearchTransition) {
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        } else {
                            snap()
                        }
                    }
                )
                .onGloballyPositioned { searchBounds = it.boundsInRoot() }

            Box(modifier = Modifier.fillMaxSize()) {
                // 操场「调跑道」手势透明层：单指点击放置起点，单/双指拖动移位，双指捏合放大缩小与旋转
                if (uiState.isEditingPlaygroundTrack && uiState.playgroundFollowMapPan && !isRunning && !searchActive) {
                    val currentMap by rememberUpdatedState(mapController)
                    val haptic = LocalHapticFeedback.current
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .excludeFromMapTouch("route_playground_gesture_layer")
                            .pointerInput(Unit) {
                                val touchSlop = viewConfiguration.touchSlop
                                awaitEachGesture {
                                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                                    firstDown.consume()
                                    var maxPointers = 1
                                    var totalPan = Offset.Zero
                                    var isTransforming = false
                                    var lastTapPos = firstDown.position
                                    var didModify = false

                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val activeChanges = event.changes.filter { it.pressed }
                                        if (activeChanges.isEmpty()) {
                                            event.changes.firstOrNull()?.let { lastTapPos = it.position }
                                            if (!isTransforming && maxPointers == 1) {
                                                currentMap?.screenToLatLng(lastTapPos.x, lastTapPos.y)?.let { (tapLat, tapLng) ->
                                                    viewModel.placePlaygroundStartAt(tapLat, tapLng)
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            } else if (didModify) {
                                                viewModel.persistPlaygroundTrackSpec()
                                            }
                                            break
                                        }

                                        if (activeChanges.size > maxPointers) {
                                            maxPointers = activeChanges.size
                                        }

                                        val pan = event.calculatePan()
                                        val zoom = event.calculateZoom()
                                        val rotation = event.calculateRotation()
                                        val centroid = event.calculateCentroid(useCurrent = true)

                                        if (!isTransforming) {
                                            totalPan += pan
                                            if (maxPointers >= 2 ||
                                                totalPan.getDistance() > touchSlop ||
                                                kotlin.math.abs(zoom - 1f) > 0.02f ||
                                                kotlin.math.abs(rotation) > 1.5f
                                            ) {
                                                isTransforming = true
                                            }
                                        }

                                        if (isTransforming && centroid != Offset.Unspecified) {
                                            val map = currentMap
                                            var dLat = 0.0
                                            var dLng = 0.0
                                            if (map != null && (pan.x != 0f || pan.y != 0f)) {
                                                val before = map.screenToLatLng(centroid.x - pan.x, centroid.y - pan.y)
                                                val after = map.screenToLatLng(centroid.x, centroid.y)
                                                if (before != null && after != null) {
                                                    dLat = after.first - before.first
                                                    dLng = after.second - before.second
                                                }
                                            }
                                            val effectiveZoom = if (maxPointers >= 2) zoom.toDouble() else 1.0
                                            val effectiveRot = if (maxPointers >= 2) rotation.toDouble() else 0.0
                                            if (dLat != 0.0 || dLng != 0.0 ||
                                                kotlin.math.abs(effectiveZoom - 1.0) > 1e-4 ||
                                                kotlin.math.abs(effectiveRot) > 1e-3
                                            ) {
                                                viewModel.transformPlaygroundTrack(
                                                    deltaLat = dLat,
                                                    deltaLng = dLng,
                                                    scaleFactor = effectiveZoom,
                                                    deltaRotationDeg = effectiveRot
                                                )
                                                didModify = true
                                            }
                                        }

                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            }
                    )
                }

                // 搜索激活且显示联想结果时：点击外部遮罩退出联想列表
                if (searchActive && showSearchResults) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(searchBounds, searchResultBounds) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val up = waitForUpOrCancellation()
                                    if (up != null &&
                                        (up.position - down.position).getDistance() < viewConfiguration.touchSlop &&
                                        !searchBounds.contains(up.position) &&
                                        !searchResultBounds.contains(up.position)
                                    ) {
                                        showSearchResults = false
                                    }
                                }
                            }
                    )
                }

                // 中心瞄准十字准心（普通选点阶段显示；操场「移地图」模式显示轻量中心准心辅助对齐）
                if ((stage == RoutePlanStage.SELECTING || stage == RoutePlanStage.IDLE) && !searchActive && !uiState.isEditingPlaygroundTrack) {
                    Icon(
                        Icons.Rounded.AddLocationAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                            .padding(bottom = 16.dp)
                    )
                } else if (uiState.isEditingPlaygroundTrack && !uiState.playgroundFollowMapPan && !searchActive) {
                    Icon(
                        Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(24.dp)
                    )
                }

                // 操场编辑顶部轻量手势提示胶囊
                if (uiState.isEditingPlaygroundTrack && !isRunning && !searchActive) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp, start = 16.dp, end = 16.dp)
                            .excludeFromMapTouch("route_playground_hint"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        shadowElevation = 0.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Text(
                            text = stringResource(
                                if (uiState.playgroundFollowMapPan) R.string.playground_gesture_hint_track
                                else R.string.playground_gesture_hint_map
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }

                if (isRunning && isManual) {
                    Icon(
                        Icons.Rounded.PersonPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                            .padding(bottom = 16.dp)
                    )
                }

                // 顶部操作胶囊：包含路径点统计与撤销操作（普通选点模式显示，操场精调模式隐藏）
                if (routePoints.isNotEmpty() && (stage == RoutePlanStage.IDLE || stage == RoutePlanStage.SELECTING) && !searchActive && !uiState.isEditingPlaygroundTrack) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 12.dp)
                            .excludeFromMapTouch("route_top_bar")
                            .animateContentSize(),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                        shadowElevation = 0.dp,
                        tonalElevation = 3.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${routePoints.size}",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }

                            Text(
                                stringResource(R.string.selected_waypoints_count, routePoints.size),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            VerticalDivider(
                                modifier = Modifier.height(18.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            // 撤销上一个点
                            IconButton(
                                onClick = { viewModel.undoLastRoutePoint() },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = stringResource(R.string.undo),
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // 全部清除 / 重新选点
                            IconButton(
                                onClick = { viewModel.restartSelectingPoints() },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = stringResource(R.string.reselect),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 右侧悬浮地图控制按钮组
                val animatedBottomPadding by animateDpAsState(
                    targetValue = bottomBarHeight + bottomActionHeightDp + 16.dp,
                    animationSpec = tween(durationMillis = 200),
                    label = "fab_padding"
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = animatedBottomPadding)
                        .excludeFromMapTouch("route_right_controls")
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!isRunning) {
                            RouteControlButton(
                                icon = Icons.Rounded.Stadium,
                                highlighted = uiState.isEditingPlaygroundTrack,
                                onClick = {
                                    if (uiState.isEditingPlaygroundTrack) {
                                        viewModel.cancelPlaygroundTrackEditor()
                                    } else {
                                        val fallbackLat = mapController?.cameraTargetLat
                                            ?: uiState.latitudeInput.toDoubleOrNull()
                                            ?: 39.9042
                                        val fallbackLng = mapController?.cameraTargetLng
                                            ?: uiState.longitudeInput.toDoubleOrNull()
                                            ?: 116.4074
                                        val (spec, restored) = viewModel.openPlaygroundTrackEditor(
                                            fallbackLat = fallbackLat,
                                            fallbackLng = fallbackLng
                                        )
                                        mapController?.animateCamera(spec.centerLat, spec.centerLng, 17.5f)
                                        if (restored) {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.playground_restored_toast),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                }
                            )
                        }
                        RouteControlButton(
                            icon = Icons.Rounded.Layers,
                            onClick = { showMapTypeDialog = true }
                        )
                        RouteControlButton(
                            icon = Icons.Rounded.Bookmarks,
                            onClick = { showSavedRoutesDialog = true }
                        )
                        RouteControlButton(
                            icon = Icons.Rounded.MyLocation,
                            onClick = {
                                viewModel.fetchCurrentLocation(context) { lat, lng ->
                                    mapController?.animateCamera(lat, lng, 16f)
                                }
                            }
                        )
                    }
                }

                // 底部多状态操作面板（操场精调模式 vs 普通路线面板）
                val activePlaygroundSpec = uiState.playgroundTrackSpec
                if (uiState.isEditingPlaygroundTrack && activePlaygroundSpec != null && !isRunning) {
                    PlaygroundTrackEditorPanel(
                        spec = activePlaygroundSpec,
                        followMapPan = uiState.playgroundFollowMapPan,
                        onToggleFollowMapPan = viewModel::setPlaygroundFollowMapPan,
                        onMoveToMapCenter = {
                            val cLat = mapController?.cameraTargetLat ?: return@PlaygroundTrackEditorPanel
                            val cLng = mapController?.cameraTargetLng ?: return@PlaygroundTrackEditorPanel
                            viewModel.movePlaygroundTrackTo(cLat, cLng)
                        },
                        onSelectPreset = { newSpec ->
                            viewModel.updatePlaygroundTrackSpec { newSpec }
                        },
                        onNudgeMeters = { dx, dy ->
                            viewModel.nudgePlaygroundTrack(dx, dy)
                        },
                        onRotationChange = { deg ->
                            viewModel.updatePlaygroundTrackSpec { it.copy(rotationDeg = deg) }
                        },
                        onStraightLengthChange = { len ->
                            viewModel.updatePlaygroundTrackSpec { it.copy(straightLengthM = len) }
                        },
                        onCurveRadiusChange = { radius ->
                            viewModel.updatePlaygroundTrackSpec { it.copy(curveRadiusM = radius) }
                        },
                        onStartFractionChange = { frac ->
                            viewModel.updatePlaygroundTrackSpec { it.copy(startFraction = frac) }
                        },
                        onSaveRoute = { showSaveRouteDialog = true },
                        onApply = { viewModel.applyPlaygroundTrackPreset() },
                        onCancel = { viewModel.cancelPlaygroundTrackEditor() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = bottomBarHeight + 6.dp, start = 14.dp, end = 14.dp)
                            .excludeFromMapTouch("route_playground_panel")
                            .onGloballyPositioned { coordinates ->
                                bottomActionHeightPx = coordinates.size.height
                            }
                    )
                } else {
                RouteBottomPanel(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = bottomBarHeight + 6.dp, start = 14.dp, end = 14.dp)
                        .excludeFromMapTouch("route_bottom_panel")
                        .onGloballyPositioned { coordinates ->
                            bottomActionHeightPx = coordinates.size.height
                        },
                    stage = stage,
                    routePoints = routePoints,
                    uiState = uiState,
                    onConfirmPoint = {
                        val tLat = mapController?.cameraTargetLat
                        val tLng = mapController?.cameraTargetLng
                        if (tLat != null && tLng != null) {
                            viewModel.addRoutePoint(tLat, tLng)
                        } else {
                            val fallbackLat = uiState.latitudeInput.toDoubleOrNull()
                            val fallbackLng = uiState.longitudeInput.toDoubleOrNull()
                            if (fallbackLat != null && fallbackLng != null) {
                                viewModel.addRoutePoint(fallbackLat, fallbackLng)
                            }
                        }
                    },
                    onFinishSelecting = {
                        viewModel.finishSelectingPoints()
                    },
                    onRestartSelecting = {
                        viewModel.restartSelectingPoints()
                    },
                    onSaveRoute = { showSaveRouteDialog = true },
                    onStartPlanning = { viewModel.prepareRouteSimulationOptions { showConfigDialog = true } },
                    onStopRoute = {
                        viewModel.stopRoutePlanning()
                    },
                    onLiveSpeedChange = { viewModel.setLiveSpeed(it) },
                    onLiveCadenceChange = { viewModel.setStepCadenceSpm(it) },
                    onLiveAutoCadenceChange = { viewModel.setIsAutoCadence(it) },
                    searchBar = if (stage == RoutePlanStage.IDLE || stage == RoutePlanStage.SELECTING) {
                        { barModifier ->
                            if (!searchActive) {
                                HomeSearchBar(
                                    query = searchQuery,
                                    searchMode = uiState.searchMode,
                                    onSearchModeChange = viewModel::setSearchMode,
                                    onQueryChange = { searchQuery = it },
                                    onSearch = submitSearch,
                                    onFocus = { isSearchActive = true },
                                    modifier = searchModifier.then(barModifier),
                                    focusRequester = searchFocusRequester
                                )
                            } else {
                                Spacer(modifier = barModifier.height(52.dp))
                            }
                        }
                    } else null
                )
                }

                // 搜索激活时：顶部搜索栏与联想结果卡片
                if (searchActive) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(top = 8.dp)
                    ) {
                        HomeSearchBar(
                            query = searchQuery,
                            searchMode = uiState.searchMode,
                            onSearchModeChange = viewModel::setSearchMode,
                            onQueryChange = { searchQuery = it },
                            onSearch = submitSearch,
                            onFocus = { isSearchActive = true },
                            modifier = searchModifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            focusRequester = searchFocusRequester
                        )

                        AnimatedVisibility(
                            visible = showSearchResults && searchResults.isNotEmpty(),
                            enter = fadeIn(tween(160)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(120)) + shrinkVertically(tween(160))
                        ) {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.75.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .onGloballyPositioned { searchResultBounds = it.boundsInRoot() }
                            ) {
                                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                                    items(searchResults) { poi ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .noRippleClickable {
                                                    mapController?.animateCamera(poi.lat, poi.lng, 17f)
                                                    isSearchActive = false
                                                    showSearchResults = false
                                                    focusManager.clearFocus()
                                                    keyboardController?.hide()
                                                }
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AccentBlue.copy(alpha = 0.12f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Place,
                                                    null,
                                                    tint = AccentBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    poi.title,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 14.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (poi.snippet.isNotBlank()) {
                                                    Text(
                                                        poi.snippet,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(
                                                            alpha = 0.6f
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfigDialog) {
        RouteConfigDialog(
            uiState = uiState,
            onDismiss = {
                showConfigDialog = false
            },
            onStartRoute = {
                showConfigDialog = false
                viewModel.startRoutePlanning()
            },
            onRunModeChange = viewModel::setRouteRunMode,
            onSpeedChange = viewModel::setRouteSimMode,
            onCustomSpeedChange = viewModel::setCustomSpeedMs,
            onUseRealRouteChange = viewModel::setUseRealRoute,
            onStopAtDestinationChange = viewModel::setStopAtDestination,
            onRouteClockwiseChange = viewModel::setRouteClockwise,
            onRouteStopModeChange = viewModel::setRouteStopMode,
            onRouteTargetLapsChange = viewModel::setRouteTargetLaps,
            onRouteTargetDistanceChange = viewModel::setRouteTargetDistanceM,
            onRouteLateralDeviationChange = viewModel::setRouteLateralDeviation,
            onEnableStepSimulationChange = viewModel::setEnableStepSimulation,
            onStepCadenceChange = viewModel::setStepCadenceSpm,
            onIsAutoCadenceChange = viewModel::setIsAutoCadence,
            onEnableGlobalNativeStepsChange = viewModel::setEnableGlobalNativeSteps,
            onStepGrowWhenStillChange = viewModel::setStepGrowWhenStill,
            onStepNativeModeChange = viewModel::setStepNativeMode,
            onResetStepNativeGuard = viewModel::requestStepNativeGuardReset,
            onToggleWifi = viewModel::toggleMockWifi,
            onToggleCell = viewModel::toggleMockCell,
            onToggleBluetooth = viewModel::toggleMockBluetooth,
            onToggleJitter = viewModel::toggleEnableJitter,
            onAltitudeChange = viewModel::setAltitude,
            onAltitudeVariationChange = viewModel::setAltitudeVariation,
            onSatelliteCountChange = viewModel::setSatelliteCount,
            onOpenSystemHookSettings = {
                showConfigDialog = false
                onNavigateToSystemHookApps()
            }
        )
    }

    if (uiState.isFetchingRoute) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.35f)),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = AccentBlue)
                    Text(
                        stringResource(R.string.planning_route_trajectory),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showMapTypeDialog) {
        MapTypeDialog(
            currentMapType = uiState.mapType,
            onMapTypeSelected = { viewModel.setMapType(it) },
            currentMapEngine = uiState.mapEngine,
            onMapEngineSelected = { viewModel.setMapEngine(it) },
            onDismiss = { showMapTypeDialog = false }
        )
    }

    if (showSaveRouteDialog) {
        SaveRouteDialog(
            routePoints = routePoints,
            viewModel = viewModel,
            onDismiss = { showSaveRouteDialog = false }
        )
    }

    if (showSavedRoutesDialog) {
        SavedRoutesDialog(
            uiState = uiState,
            viewModel = viewModel,
            mapController = mapController,
            bottomActionHeightDp = bottomActionHeightDp,
            bottomBarHeight = bottomBarHeight,
            onDismiss = { showSavedRoutesDialog = false }
        )
    }
}
