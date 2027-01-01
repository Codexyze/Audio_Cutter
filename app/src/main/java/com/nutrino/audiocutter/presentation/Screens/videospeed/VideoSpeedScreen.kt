package com.nutrino.audiocutter.presentation.Screens.videospeed

import android.app.Activity
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrino.audiocutter.presentation.components.ExportOptInRewardedAdDialog
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.nutrino.audiocutter.Constants.FileTypes
import com.nutrino.audiocutter.data.room.entity.RecentTable
import com.nutrino.audiocutter.presentation.Navigation.PROPACKAGESCREEN
import com.nutrino.audiocutter.presentation.Navigation.VIDEOSPEEDERRORSTATE
import com.nutrino.audiocutter.presentation.Navigation.VIDEOSPEEDSUCCESSSTATE
import com.nutrino.audiocutter.presentation.ViewModel.AdsViewModel
import com.nutrino.audiocutter.presentation.ViewModel.MediaPlayerViewModel
import com.nutrino.audiocutter.presentation.ViewModel.RecentViewModel
import com.nutrino.audiocutter.presentation.ViewModel.VideoSpeedViewModel
import com.nutrino.audiocutter.presentation.components.BannerAdView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val MIN_SPEED = 0.25f
private const val MAX_SPEED = 3.0f

@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun VideoSpeedScreen(
    navController: NavController,
    videoSpeedViewModel: VideoSpeedViewModel = hiltViewModel(),
    mediaPlayerViewModel: MediaPlayerViewModel = hiltViewModel(),
    recentViewModel: RecentViewModel = hiltViewModel(),
    adsViewModel: AdsViewModel = hiltViewModel(),
    uri: String = "",
    videoDuration: Long = 0,
    videoName: String = ""
) {
    val context = LocalContext.current

    val outputName = rememberSaveable { mutableStateOf("Speed $videoName") }
    val adShown = rememberSaveable { mutableStateOf(false) }

    var speedValue by rememberSaveable { mutableFloatStateOf(1f) }
    var speedText by rememberSaveable { mutableStateOf("1.00") }
    var speedDropdownExpanded by rememberSaveable { mutableStateOf(false) }
    val speedOptions = rememberSaveable {
        (1..12).map { step -> step * 0.25f }
    }
    val quickPresets = remember { listOf(0.50f, 0.75f, 1.00f, 1.25f, 1.50f, 2.00f) }

    val isUserProState by adsViewModel.isUserProState.collectAsStateWithLifecycle()
    var showExportAdDialog by rememberSaveable { mutableStateOf(false) }

    val videoSpeedState by videoSpeedViewModel.videoSpeedState.collectAsState()
    val upsertRecentState = recentViewModel.upsertRecentEntryState.collectAsState()
    val userLimitState by videoSpeedViewModel.userLimitState.collectAsState()

    // Daily Limit Dialog
    if (userLimitState.isLimitReached) {
        val nextRefreshDate = remember {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(calendar.time)
        }

        AlertDialog(
            onDismissRequest = { videoSpeedViewModel.resetUserLimitError() },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.WorkspacePremium,
                        contentDescription = "Pro",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Daily Limit Reached",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your free trial has expired for today.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Your daily limit will refresh tomorrow on $nextRefreshDate.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                    Text(
                        text = "Upgrade to Studio Pro now to get unlimited access and remove all restrictions instantly!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        videoSpeedViewModel.resetUserLimitError()
                        navController.navigate(PROPACKAGESCREEN)
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("Buy Studio Pro", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { videoSpeedViewModel.resetUserLimitError() }
                ) {
                    Text("Maybe Later", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shape = RoundedCornerShape(24.dp)
        )
    }

    LaunchedEffect(uri) {
        runCatching {
            val fileUri = Uri.fromFile(File(uri))
            mediaPlayerViewModel.initializePlayer(fileUri)
        }.onFailure {
            navController.navigate(VIDEOSPEEDERRORSTATE)
        }
    }

    LaunchedEffect(videoSpeedState.data) {
        if (videoSpeedState.data.isNotBlank()) {
            val outputDuration = if (speedValue > 0f) {
                (videoDuration / speedValue).toLong().coerceAtLeast(1L)
            } else {
                videoDuration
            }

            recentViewModel.resetUpsertRecentEntryState()
            recentViewModel.upsertRecentEntry(
                recentTable = RecentTable(
                    featureType = "Video Speed",
                    inputUri = uri,
                    outputUri = videoSpeedState.data,
                    date_modified = System.currentTimeMillis().toString(),
                    input_duration = videoDuration.toString(),
                    output_duration = outputDuration.toString(),
                    input_name = videoName,
                    output_name = outputName.value.trim(),
                    input_size = "",
                    output_size = "",
                    fileType = FileTypes.VIDEO_FILE
                )
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayerViewModel.getPlayer().pause()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Player View Framed in Studio Card Container
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Video Speed Preview",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                    AndroidView(
                        factory = {
                            PlayerView(it).apply {
                                player = mediaPlayerViewModel.getPlayer()
                                useController = true
                                setShowNextButton(false)
                                setShowPreviousButton(false)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                }
            }

            when {
                videoSpeedState.isLoading -> {
                    CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                    return@Column
                }

                videoSpeedState.error != null -> {
                    navController.navigate(VIDEOSPEEDERRORSTATE)
                }

                videoSpeedState.data.isNotBlank() && !adShown.value -> {
                    if (upsertRecentState.value.isLoading ||
                        (upsertRecentState.value.data.isBlank() && upsertRecentState.value.error == null)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.padding(24.dp))
                        return@Column
                    }

                    adShown.value = true
                    navController.navigate(VIDEOSPEEDSUCCESSSTATE)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = outputName.value,
                        onValueChange = { outputName.value = it },
                        label = { Text("Video File Name", color = MaterialTheme.colorScheme.primary) },
                        modifier = Modifier.fillMaxWidth(0.92f),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
                        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Text),
                        singleLine = true
                    )
                }

                // Tempo Controls Studio Card Container
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.92f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Tempo Controls",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            // Speed Readout Badge Pill (Monospaced, Jitter-Free)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                                ) {
                                    val formattedSpeedText = remember(speedValue) {
                                        String.format(Locale.getDefault(), "%.2fx", speedValue)
                                    }
                                    Text(
                                        text = formattedSpeedText,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // Quick Tempo Preset Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(quickPresets) { preset ->
                                    val isSelected = (speedValue - preset).let { kotlin.math.abs(it) < 0.01f }
                                    val presetTextFormatted = remember(preset) {
                                        String.format(Locale.getDefault(), "%.2fx", preset)
                                    }
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            speedValue = preset
                                            speedText = String.format(Locale.getDefault(), "%.2f", preset)
                                        },
                                        label = {
                                            Text(
                                                text = presetTextFormatted,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = isSelected,
                                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                            selectedBorderColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                }
                            }

                            // Tempo Slider
                            Slider(
                                value = speedValue,
                                onValueChange = {
                                    speedValue = it
                                    speedText = String.format(Locale.getDefault(), "%.2f", it)
                                },
                                valueRange = MIN_SPEED..MAX_SPEED,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

                            // Custom Numeric Entry & Preset Dropdown Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = speedText,
                                    onValueChange = { newValue ->
                                        speedText = newValue
                                        val parsed = newValue.toFloatOrNull()
                                        if (parsed != null && parsed in MIN_SPEED..MAX_SPEED) {
                                            speedValue = parsed
                                        }
                                    },
                                    label = { Text("Custom Speed") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                    ),
                                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
                                    keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Decimal),
                                    singleLine = true
                                )

                                ExposedDropdownMenuBox(
                                    expanded = speedDropdownExpanded,
                                    onExpandedChange = { speedDropdownExpanded = !speedDropdownExpanded },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    val formattedDropdownValue = remember(speedValue) {
                                        String.format(Locale.getDefault(), "%.2fx", speedValue)
                                    }
                                    OutlinedTextField(
                                        value = formattedDropdownValue,
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Preset List") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = speedDropdownExpanded)
                                        },
                                        modifier = Modifier
                                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        ),
                                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface)
                                    )

                                    ExposedDropdownMenu(
                                        expanded = speedDropdownExpanded,
                                        onDismissRequest = { speedDropdownExpanded = false }
                                    ) {
                                        for (option in speedOptions) {
                                            val optionTextFormatted = remember(option) {
                                                String.format(Locale.getDefault(), "%.2fx", option)
                                            }
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = optionTextFormatted,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    speedValue = option
                                                    speedText = String.format(Locale.getDefault(), "%.2f", option)
                                                    speedDropdownExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Apply Speed Primary CTA Button
                item {
                    val isProcessing = userLimitState.isLoading

                    Button(
                        onClick = {
                            val parsedSpeed = speedText.toFloatOrNull()
                            if (outputName.value.isBlank()) {
                                Toast.makeText(context, "Please enter output filename", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            if (uri.isBlank() || videoDuration <= 0L) {
                                navController.navigate(VIDEOSPEEDERRORSTATE)
                                return@Button
                            }

                            if (parsedSpeed == null || parsedSpeed < MIN_SPEED || parsedSpeed > MAX_SPEED) {
                                Toast.makeText(
                                    context,
                                    "Please enter a valid speed between 0.25 and 3.00",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@Button
                            }

                            val performApplySpeed = {
                                val fileUri = Uri.fromFile(File(uri))
                                recentViewModel.resetUpsertRecentEntryState()
                                videoSpeedViewModel.changeVideoSpeed(
                                    uri = fileUri,
                                    speed = parsedSpeed,
                                    filename = outputName.value.trim()
                                )
                            }

                            if (isUserProState.data) {
                                performApplySpeed()
                            } else {
                                showExportAdDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        enabled = !isProcessing
                    ) {
                        if (isProcessing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Apply Speed",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (showExportAdDialog) {
            val parsedSpeed = speedText.toFloatOrNull() ?: speedValue
            ExportOptInRewardedAdDialog(
                title = "Watch Ad to Change Video Speed",
                message = "Watch a short video ad to process and save your speed-adjusted video file, or upgrade to Pro for ad-free exports.",
                onWatchAdClick = {
                    showExportAdDialog = false
                    val activity = context as? Activity
                    val performApplySpeed = {
                        val fileUri = Uri.fromFile(File(uri))
                        recentViewModel.resetUpsertRecentEntryState()
                        videoSpeedViewModel.changeVideoSpeed(
                            uri = fileUri,
                            speed = parsedSpeed,
                            filename = outputName.value.trim()
                        )
                    }
                    if (activity != null) {
                        adsViewModel.requestAndShowRewardedAd(
                            activity = activity,
                            onAdDismissed = { performApplySpeed() },
                            onAdFailed = { performApplySpeed() }
                        )
                    } else {
                        performApplySpeed()
                    }
                },
                onGetProClick = {
                    showExportAdDialog = false
                    navController.navigate(PROPACKAGESCREEN)
                },
                onDismiss = {
                    showExportAdDialog = false
                }
            )
        }

        BannerAdView(modifier = Modifier.fillMaxWidth())
    }
}
