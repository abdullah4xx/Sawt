package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.bluetooth.BatteryDataStatus
import com.example.audio.bluetooth.BatteryReading
import com.example.audio.bluetooth.BatterySource
import com.example.audio.bluetooth.BluetoothEngineState
import com.example.audio.bluetooth.DiscoveredAudioDevice
import com.example.audio.visual.AudioDeviceVisual
import com.example.audio.visual.AudioDeviceVisualCategory
import com.example.audio.visual.DeviceVisualState
import com.example.audio.visual.VisualMatchConfidence
import com.example.ui.AuxioViewModel
import com.example.ui.components.AuxioTopBar
import com.example.ui.theme.AdaptiveBadge
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AdaptiveCard
import com.example.ui.theme.AdaptiveToggle
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioIcon
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.AuxioThemedIcon
import com.example.ui.theme.BlurFloatingTopBarScaffold
import com.example.ui.theme.LocalAppVisualStyle
import dev.ggoggam.inklet.material3.InkletVariant
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioDevicesScreen(
    viewModel: AuxioViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val btState by viewModel.bluetoothState.collectAsStateWithLifecycle()
    val visualStyle = LocalAppVisualStyle.current
    var selectedAddress by remember { mutableStateOf<String?>(null) }
    var showRenameFor by remember { mutableStateOf<DiscoveredAudioDevice?>(null) }
    var showOverrideFor by remember { mutableStateOf<DiscoveredAudioDevice?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onBluetoothPermissionsResult()
    }

    LaunchedEffect(btState.hasPermission, btState.isBluetoothEnabled) {
        viewModel.refreshBluetoothDevices(requestBleScan = true)
        if (btState.hasPermission && btState.isBluetoothEnabled) {
            while (true) {
                delay(18_000L)
                viewModel.refreshBluetoothDevices(requestBleScan = true)
            }
        }
    }

    val focusedDevice = remember(btState.devices, btState.activeDevice, selectedAddress) {
        selectedAddress?.let { addr -> btState.devices.firstOrNull { it.address == addr } }
            ?: btState.activeDevice
            ?: btState.devices.firstOrNull()
    }
    var heroLidOpen by remember(focusedDevice?.address) { mutableStateOf(false) }
    var heroPulse by remember(focusedDevice?.address) { mutableFloatStateOf(0f) }

    val content: @Composable (androidx.compose.ui.unit.Dp) -> Unit = { topPad ->
        val blurBottomPad = if (visualStyle == AppVisualStyle.BLUR_THEME || visualStyle == AppVisualStyle.LIQUID_GLASS) 128.dp else 96.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(
                start = AuxioSpace.lg,
                end = AuxioSpace.lg,
                top = topPad + AuxioSpace.sm,
                bottom = blurBottomPad,
            ),
            verticalArrangement = Arrangement.spacedBy(AuxioSpace.md),
        ) {
            // Permission gate (API 31+ BLUETOOTH_CONNECT & BLUETOOTH_SCAN neverForLocation)
            if (!btState.hasPermission) {
                item {
                    PermissionBannerCard(
                        onGrant = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.BLUETOOTH_SCAN,
                                    ),
                                )
                            } else {
                                viewModel.onBluetoothPermissionsResult()
                            }
                        },
                    )
                }
            } else if (!btState.isBluetoothEnabled) {
                item {
                    InfoBannerCard(
                        title = stringResource(R.string.audio_dev_bt_off),
                        body = stringResource(R.string.audio_dev_bt_off_desc),
                    )
                }
            }

            // Hero live visual + battery panel
            item {
                if (focusedDevice != null) {
                    val liveCaseOpen = focusedDevice.battery.isCaseOpen ?: heroLidOpen
                    HeroDeviceStageCard(
                        device = focusedDevice,
                        isBleScanning = btState.isBleScanning,
                        caseOpen = liveCaseOpen,
                        interactivePulse = heroPulse,
                        lowThreshold = btState.smartSettings.lowBatteryThreshold,
                        onTapVisual = {
                            heroLidOpen = !heroLidOpen
                            heroPulse = if (heroPulse > 0.5f) 0f else 1f
                        },
                        onToggleFavorite = { viewModel.toggleDeviceFavorite(focusedDevice.address) },
                        onRename = { showRenameFor = focusedDevice },
                        onPickShape = { showOverrideFor = focusedDevice },
                    )
                } else {
                    InfoBannerCard(
                        title = stringResource(R.string.audio_dev_no_active),
                        body = stringResource(R.string.audio_dev_no_active_desc),
                    )
                }
            }

            // Real Audio Intelligence panel
            if (focusedDevice != null) {
                item {
                    AudioIntelligenceCard(device = focusedDevice)
                }
            }

            // Connected & paired devices
            if (btState.devices.isNotEmpty()) {
                item(key = "connected_devices_header") {
                    SectionLabel(stringResource(R.string.audio_dev_connected_list))
                }
                items(btState.devices, key = { it.address }) { dev ->
                    DeviceListItemCard(
                        device = dev,
                        selected = focusedDevice?.address == dev.address,
                        onClick = { selectedAddress = dev.address },
                    )
                }
            }

            // Only display the shape picker grid automatically when detection failed (FALLBACK).
            if (focusedDevice != null && focusedDevice.visualSpec.confidence == VisualMatchConfidence.FALLBACK) {
                item(key = "fallback_picker_header") {
                    InfoBannerCard(
                        title = stringResource(R.string.audio_dev_pick_fallback_title),
                        body = stringResource(R.string.audio_dev_pick_fallback_desc),
                    )
                }
                val pairs = AudioDeviceVisualCategory.galleryCategories.chunked(2)
                items(pairs.size, key = { rowIdx -> "fallback_gallery_row_$rowIdx" }) { rowIdx ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                    ) {
                        pairs[rowIdx].forEach { cat ->
                            VisualGalleryTile(
                                category = cat,
                                onClick = { viewModel.setDeviceVisualOverride(focusedDevice.address, cat) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pairs[rowIdx].size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Smart controls
            item(key = "smart_controls_card") {
                SmartControlsCard(
                    btState = btState,
                    onToggleAutoPause = { checked ->
                        viewModel.updateSmartAudioSettings { it.copy(autoPlayPauseOnConnection = checked) }
                    },
                    onToggleWear = { checked ->
                        viewModel.updateSmartAudioSettings { it.copy(wearDetectionEnabled = checked) }
                    },
                    onToggleLowBat = { checked ->
                        viewModel.updateSmartAudioSettings { it.copy(lowBatteryAlertsEnabled = checked) }
                    },
                    onToggleConnNotifs = { checked ->
                        viewModel.updateSmartAudioSettings { it.copy(connectionNotificationsEnabled = checked) }
                    },
                )
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        BlurFloatingTopBarScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = { haze ->
                AudioDevicesTopBar(
                    isScanning = btState.isBleScanning && focusedDevice == null,
                    blurHazeStateOverride = haze,
                    onBack = onClose,
                    onRefresh = { viewModel.refreshBluetoothDevices(requestBleScan = true) },
                )
            },
            content = content,
        )
    }

    // Rename dialog
    showRenameFor?.let { dev ->
        var text by remember(dev.address) { mutableStateOf(dev.customName ?: dev.hardwareName) }
        AlertDialog(
            onDismissRequest = { showRenameFor = null },
            title = { Text(stringResource(R.string.audio_dev_rename)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.audio_dev_rename_hint)) },
                    modifier = Modifier.fillMaxWidth().testTag("rename_device_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameDevice(dev.address, text)
                        showRenameFor = null
                    },
                ) { Text(stringResource(R.string.lbl_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showRenameFor = null }) {
                    Text(stringResource(R.string.lbl_cancel))
                }
            },
        )
    }

    // Visual shape override dialog with live mini hardware previews
    showOverrideFor?.let { dev ->
        AlertDialog(
            onDismissRequest = { showOverrideFor = null },
            title = { Text(stringResource(R.string.audio_dev_visual_override)) },
            text = {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                ) {
                    item(key = "override_auto_chip") {
                        VisualChoiceChip(
                            label = stringResource(R.string.audio_dev_visual_auto),
                            selected = dev.userVisualOverride == null,
                            onClick = {
                                viewModel.setDeviceVisualOverride(dev.address, null)
                                showOverrideFor = null
                            },
                        )
                    }
                    val pairs = AudioDeviceVisualCategory.galleryCategories.chunked(2)
                    items(pairs.size, key = { rowIdx -> "override_gallery_row_$rowIdx" }) { rowIdx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AuxioSpace.sm),
                        ) {
                            pairs[rowIdx].forEach { cat ->
                                VisualGalleryTile(
                                    category = cat,
                                    onClick = {
                                        viewModel.setDeviceVisualOverride(dev.address, cat)
                                        showOverrideFor = null
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pairs[rowIdx].size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOverrideFor = null }) {
                    Text(stringResource(R.string.lbl_cancel))
                }
            },
        )
    }
}

@Composable
private fun AudioDevicesTopBar(
    isScanning: Boolean,
    blurHazeStateOverride: dev.chrisbanes.haze.HazeState?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    Column {
        AuxioTopBar(
            title = stringResource(R.string.audio_dev_title),
            showBack = true,
            blurHazeStateOverride = blurHazeStateOverride,
            onBack = onBack,
            actions = {
                AdaptiveButton(
                    onClick = onRefresh,
                    variant = InkletVariant.Outline,
                    modifier = Modifier.testTag("audio_dev_refresh_button"),
                ) {
                    AuxioThemedIcon(
                        icon = AuxioIcon.Refresh,
                        contentDescription = stringResource(R.string.audio_dev_refresh),
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
        )
        if (isScanning) {
            Text(
                text = stringResource(R.string.audio_dev_ble_scanning),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = AuxioSpace.lg, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroDeviceStageCard(
    device: DiscoveredAudioDevice,
    isBleScanning: Boolean,
    caseOpen: Boolean,
    interactivePulse: Float,
    lowThreshold: Int,
    onTapVisual: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRename: () -> Unit,
    onPickShape: () -> Unit,
) {
    val bat = device.battery
    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AdaptiveBadge(
                    text = stringResource(
                        when {
                            device.isActiveOutput -> R.string.audio_dev_active_output
                            device.isConnected -> R.string.audio_dev_connected
                            else -> R.string.audio_dev_paired
                        },
                    ),
                )
                AdaptiveBadge(
                    text = stringResource(
                        when (device.visualSpec.confidence) {
                            VisualMatchConfidence.HIGH -> R.string.audio_dev_confidence_high
                            VisualMatchConfidence.MEDIUM -> R.string.audio_dev_confidence_medium
                            VisualMatchConfidence.FALLBACK -> R.string.audio_dev_confidence_fallback
                        },
                    ),
                )
            }

            Box(
                modifier = Modifier
                    .padding(vertical = AuxioSpace.sm)
                    .size(168.dp)
                    .clickable(onClick = onTapVisual)
                    .testTag("hero_device_visual"),
                contentAlignment = Alignment.Center,
            ) {
                AudioDeviceVisual(
                    category = device.visualSpec.category,
                    state = DeviceVisualState(
                        connected = device.isConnected,
                        isCaseOpen = caseOpen,
                        earbudsOut = bat.leftInEar != false || bat.rightInEar != false,
                        leftBattery = bat.left?.percent,
                        rightBattery = bat.right?.percent,
                        caseBattery = bat.case?.percent,
                        mainBattery = bat.main?.percent,
                        isLeftCharging = bat.left?.isCharging == true,
                        isRightCharging = bat.right?.isCharging == true,
                        isCaseCharging = bat.case?.isCharging == true,
                        isMainCharging = bat.main?.isCharging == true,
                        lowBatteryThreshold = lowThreshold,
                        interactivePulse = interactivePulse,
                    ),
                    interactiveTilt = true,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Text(
                text = device.displayName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val categoryLabel = stringResource(device.visualSpec.category.labelRes)
            val subtitleParts = buildList {
                device.detectedModelName?.takeIf { it.isNotBlank() && !it.equals(device.displayName, ignoreCase = true) }?.let { add(it) }
                add(categoryLabel)
                if (isBleScanning) add(stringResource(R.string.audio_dev_ble_scanning))
            }
            Text(
                text = subtitleParts.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            // Live case / wear sensor pills (only when genuinely reported)
            if (bat.isCaseOpen != null || bat.leftInEar != null || bat.rightInEar != null) {
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    bat.isCaseOpen?.let { open ->
                        AdaptiveBadge(stringResource(if (open) R.string.audio_dev_case_open else R.string.audio_dev_case_closed))
                    }
                    bat.leftInEar?.let { inEar ->
                        AdaptiveBadge(
                            "${stringResource(R.string.audio_dev_bat_left)}: " +
                                stringResource(if (inEar) R.string.audio_dev_in_ear else R.string.audio_dev_out_ear),
                        )
                    }
                    bat.rightInEar?.let { inEar ->
                        AdaptiveBadge(
                            "${stringResource(R.string.audio_dev_bat_right)}: " +
                                stringResource(if (inEar) R.string.audio_dev_in_ear else R.string.audio_dev_out_ear),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AuxioSpace.md))

            val hasPerBudData = bat.left?.percent != null || bat.right?.percent != null || bat.case?.percent != null
            val isDualBud = device.visualSpec.category.isDualUnit

            if (isDualBud) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BatterySlotCard(
                        shortBadge = stringResource(R.string.audio_dev_bat_l_short),
                        label = stringResource(R.string.audio_dev_bat_left),
                        reading = bat.left,
                        lowThreshold = lowThreshold,
                        modifier = Modifier.weight(1f),
                    )
                    BatterySlotCard(
                        shortBadge = stringResource(R.string.audio_dev_bat_r_short),
                        label = stringResource(R.string.audio_dev_bat_right),
                        reading = bat.right,
                        lowThreshold = lowThreshold,
                        modifier = Modifier.weight(1f),
                    )
                    if (device.visualSpec.category.supportsCaseLid || bat.case?.percent != null) {
                        BatterySlotCard(
                            shortBadge = "C",
                            label = stringResource(R.string.audio_dev_bat_case),
                            reading = bat.case,
                            lowThreshold = lowThreshold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (!hasPerBudData) {
                    bat.main?.takeIf { it.percent != null }?.let { mainReading ->
                        Spacer(modifier = Modifier.height(8.dp))
                        BatteryUnitPill(stringResource(R.string.audio_dev_bat_main), mainReading, lowThreshold)
                    }
                    if (device.isConnected) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.audio_dev_waiting_buds_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else if (bat.hasAnyRealReading) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    bat.left?.takeIf { it.percent != null }?.let {
                        BatteryUnitPill(stringResource(R.string.audio_dev_bat_left), it, lowThreshold)
                    }
                    bat.right?.takeIf { it.percent != null }?.let {
                        BatteryUnitPill(stringResource(R.string.audio_dev_bat_right), it, lowThreshold)
                    }
                    bat.case?.takeIf { it.percent != null }?.let {
                        BatteryUnitPill(stringResource(R.string.audio_dev_bat_case), it, lowThreshold)
                    }
                    bat.main?.takeIf { it.percent != null }?.let {
                        BatteryUnitPill(stringResource(R.string.audio_dev_bat_main), it, lowThreshold)
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.audio_dev_bat_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (bat.hasAnyRealReading && bat.lastUpdatedMs > 0L) {
                val ageMin = remember(bat.lastUpdatedMs) {
                    ((System.currentTimeMillis() - bat.lastUpdatedMs).coerceAtLeast(0L) / 60_000L).toInt()
                }
                val isStale = remember(bat) {
                    listOfNotNull(bat.left, bat.right, bat.case, bat.main)
                        .any { it.percent != null && it.status == BatteryDataStatus.STALE }
                }
                val timestampText = buildString {
                    append(
                        if (ageMin <= 0) {
                            stringResource(R.string.audio_dev_updated_now)
                        } else {
                            stringResource(R.string.audio_dev_updated_min, ageMin)
                        },
                    )
                    if (isStale) {
                        append(" • ")
                        append(stringResource(R.string.audio_dev_stale_label))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = timestampText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isStale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(AuxioSpace.md))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AdaptiveButton(
                    onClick = onToggleFavorite,
                    variant = if (device.isFavorite) InkletVariant.Solid else InkletVariant.Outline,
                    modifier = Modifier.weight(1f).testTag("device_favorite_button"),
                ) {
                    Text(
                        stringResource(if (device.isFavorite) R.string.audio_dev_unfavorite else R.string.audio_dev_favorite),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AdaptiveButton(
                    onClick = onRename,
                    variant = InkletVariant.Outline,
                    modifier = Modifier.weight(1f).testTag("device_rename_button"),
                ) {
                    Text(stringResource(R.string.lbl_rename), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                AdaptiveButton(
                    onClick = onPickShape,
                    variant = InkletVariant.Outline,
                    modifier = Modifier.weight(1f).testTag("device_shape_button"),
                ) {
                    Text(stringResource(R.string.audio_dev_visual_override), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BatterySlotCard(
    shortBadge: String,
    label: String,
    reading: BatteryReading?,
    lowThreshold: Int,
    modifier: Modifier = Modifier,
) {
    val pct = reading?.percent
    val isCharging = reading?.isCharging == true
    val isLow = pct != null && pct <= lowThreshold && !isCharging
    val accentColor = when {
        pct == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        isCharging -> MaterialTheme.colorScheme.primary
        isLow -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val textColor = when {
        pct == null -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        isCharging -> MaterialTheme.colorScheme.primary
        isLow -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val sourceLabel = when (reading?.source) {
        BatterySource.BLE_FAST_PAIR_ADV, BatterySource.BLE_CONTINUITY_ADV -> stringResource(R.string.audio_dev_source_ble)
        BatterySource.BLE_GATT_BAS -> stringResource(R.string.audio_dev_source_gatt)
        BatterySource.OS_METADATA -> stringResource(R.string.audio_dev_source_os)
        BatterySource.HFP_SYSTEM -> stringResource(R.string.audio_dev_source_hfp)
        else -> ""
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (pct != null) 0.18f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = shortBadge,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (pct != null) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            )
        }
        Text(
            text = if (pct != null) "$pct%${if (isCharging) " ⚡" else ""}" else "—",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = textColor,
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
        ) {
            if (pct != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((pct / 100f).coerceIn(0.03f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (pct != null && sourceLabel.isNotBlank()) {
            Text(
                text = sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BatteryUnitPill(
    label: String,
    reading: BatteryReading,
    lowThreshold: Int,
) {
    val pct = reading.percent ?: return
    val isLow = pct <= lowThreshold && !reading.isCharging
    val accentColor = when {
        reading.isCharging -> MaterialTheme.colorScheme.primary
        isLow -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val sourceLabel = when (reading.source) {
        BatterySource.BLE_FAST_PAIR_ADV, BatterySource.BLE_CONTINUITY_ADV -> stringResource(R.string.audio_dev_source_ble)
        BatterySource.BLE_GATT_BAS -> stringResource(R.string.audio_dev_source_gatt)
        BatterySource.OS_METADATA -> stringResource(R.string.audio_dev_source_os)
        BatterySource.HFP_SYSTEM -> stringResource(R.string.audio_dev_source_hfp)
        BatterySource.NONE -> ""
    }
    val statusSuffix = when (reading.status) {
        BatteryDataStatus.STALE -> " •"
        BatteryDataStatus.DISCONNECTED -> " —"
        else -> ""
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "$pct%$statusSuffix",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = accentColor,
        )
        Text(
            text = label + if (reading.isCharging) " ⚡" else "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (sourceLabel.isNotBlank()) {
            Text(
                text = sourceLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun AudioIntelligenceCard(device: DiscoveredAudioDevice) {
    val audio = device.audio
    val unavailable = stringResource(R.string.audio_dev_unavailable)
    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.audio_dev_audio_info),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            AudioInfoRow(stringResource(R.string.audio_dev_codec), audio.activeCodec?.name ?: unavailable)
            AudioInfoRow(
                stringResource(R.string.audio_dev_sample_rate),
                audio.activeCodec?.sampleRateHz?.let { "${it / 1000.0} kHz" }
                    ?: audio.supportedSampleRatesHz.maxOrNull()?.let { "${it / 1000.0} kHz" }
                    ?: unavailable,
            )
            AudioInfoRow(
                stringResource(R.string.audio_dev_channels),
                audio.activeCodec?.channelMode
                    ?: audio.channelCounts.maxOrNull()?.let { "$it ch" }
                    ?: unavailable,
            )
            AudioInfoRow(
                stringResource(R.string.audio_dev_bit_depth),
                audio.activeCodec?.bitsPerSample?.let { "$it-bit" } ?: unavailable,
            )
            AudioInfoRow(
                stringResource(R.string.audio_dev_profiles),
                audio.profiles.takeIf { it.isNotEmpty() }?.joinToString(" • ") ?: unavailable,
            )
            AudioInfoRow(
                stringResource(R.string.audio_dev_mic),
                stringResource(if (audio.hasMicrophone) R.string.audio_dev_mic_yes else R.string.audio_dev_mic_no),
            )
        }
    }
}

@Composable
private fun AudioInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun DeviceListItemCard(
    device: DiscoveredAudioDevice,
    selected: Boolean,
    onClick: () -> Unit,
) {
    AdaptiveCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("audio_device_item_${device.address}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AuxioSpace.md, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                AudioDeviceVisual(
                    category = device.visualSpec.category,
                    state = DeviceVisualState(
                        connected = device.isConnected,
                        mainBattery = device.battery.primaryPercent,
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val modelPrefix = device.detectedModelName?.takeIf {
                    it.isNotBlank() && !it.equals(device.displayName, ignoreCase = true)
                }
                Text(
                    text = (if (modelPrefix != null) "$modelPrefix • " else "") +
                        stringResource(device.visualSpec.category.labelRes) + " • " +
                        stringResource(
                            when {
                                device.isActiveOutput -> R.string.audio_dev_active_output
                                device.isConnected -> R.string.audio_dev_connected
                                else -> R.string.audio_dev_paired
                            },
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val leftSlot = device.battery.left
                val rightSlot = device.battery.right
                val caseSlot = device.battery.case
                val lPct = leftSlot?.percent
                val rPct = rightSlot?.percent
                val cPct = caseSlot?.percent
                if (lPct != null || rPct != null || cPct != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (leftSlot != null && lPct != null) {
                            AdaptiveBadge(
                                text = "${stringResource(R.string.audio_dev_bat_l_short)} $lPct%${if (leftSlot.isCharging) "⚡" else ""}",
                            )
                        }
                        if (rightSlot != null && rPct != null) {
                            AdaptiveBadge(
                                text = "${stringResource(R.string.audio_dev_bat_r_short)} $rPct%${if (rightSlot.isCharging) "⚡" else ""}",
                            )
                        }
                        if (caseSlot != null && cPct != null) {
                            AdaptiveBadge(
                                text = "C $cPct%${if (caseSlot.isCharging) "⚡" else ""}",
                            )
                        }
                    }
                }
            }
            if (device.battery.left?.percent == null &&
                device.battery.right?.percent == null &&
                device.battery.case?.percent == null
            ) {
                device.battery.primaryPercent?.let { pct ->
                    AdaptiveBadge(text = "$pct%")
                }
            }
        }
    }
}

@Composable
private fun SmartControlsCard(
    btState: BluetoothEngineState,
    onToggleAutoPause: (Boolean) -> Unit,
    onToggleWear: (Boolean) -> Unit,
    onToggleLowBat: (Boolean) -> Unit,
    onToggleConnNotifs: (Boolean) -> Unit,
) {
    val smart = btState.smartSettings
    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.audio_dev_smart_features),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SmartToggleRow(
                title = stringResource(R.string.audio_dev_auto_pause),
                subtitle = stringResource(R.string.audio_dev_auto_pause_desc),
                checked = smart.autoPlayPauseOnConnection,
                onCheckedChange = onToggleAutoPause,
                testTag = "smart_auto_pause_toggle",
            )
            SmartToggleRow(
                title = stringResource(R.string.audio_dev_wear_detect),
                subtitle = stringResource(R.string.audio_dev_wear_detect_desc),
                checked = smart.wearDetectionEnabled,
                onCheckedChange = onToggleWear,
                testTag = "smart_wear_toggle",
            )
            SmartToggleRow(
                title = stringResource(R.string.audio_dev_low_bat_alert),
                subtitle = stringResource(R.string.audio_dev_low_bat_alert_desc, smart.lowBatteryThreshold),
                checked = smart.lowBatteryAlertsEnabled,
                onCheckedChange = onToggleLowBat,
                testTag = "smart_low_bat_toggle",
            )
            SmartToggleRow(
                title = stringResource(R.string.audio_dev_conn_alerts),
                subtitle = stringResource(R.string.audio_dev_conn_alerts_desc),
                checked = smart.connectionNotificationsEnabled,
                onCheckedChange = onToggleConnNotifs,
                testTag = "smart_conn_notifs_toggle",
            )
        }
    }
}

@Composable
private fun SmartToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AdaptiveToggle(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun VisualGalleryTile(
    category: AudioDeviceVisualCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AdaptiveCard(
        modifier = modifier
            .heightIn(min = 124.dp)
            .clickable(onClick = onClick)
            .testTag("visual_gallery_${category.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AudioDeviceVisual(
                category = category,
                state = DeviceVisualState(
                    connected = true,
                    isCaseOpen = category == AudioDeviceVisualCategory.CHARGING_CASE,
                    earbudsOut = true,
                    caseBattery = 76,
                    mainBattery = 82,
                ),
                modifier = Modifier.size(72.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(category.labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun VisualChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PermissionBannerCard(onGrant: () -> Unit) {
    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.audio_dev_permission_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.audio_dev_permission_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AdaptiveButton(
                onClick = onGrant,
                variant = InkletVariant.Solid,
                modifier = Modifier.testTag("grant_bluetooth_permission_button"),
            ) {
                Text(stringResource(R.string.audio_dev_grant_permission))
            }
        }
    }
}

@Composable
private fun InfoBannerCard(title: String, body: String) {
    AdaptiveCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuxioSpace.md),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
    )
}
