package com.nutrino.audiocutter.presentation.Screens.audioextractor

import android.app.Activity
import android.util.Log
import android.widget.Toast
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutrino.audiocutter.presentation.components.ExportOptInRewardedAdDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.nutrino.audiocutter.Constants.FileTypes
import com.nutrino.audiocutter.data.room.entity.RecentTable
import com.nutrino.audiocutter.presentation.Navigation.AUDIOEXTRACTORERRORSTATE
import com.nutrino.audiocutter.presentation.Navigation.AUDIOEXTRACTORSUCCESSSTATE
import com.nutrino.audiocutter.presentation.Navigation.PROPACKAGESCREEN
import com.nutrino.audiocutter.presentation.ViewModel.AdsViewModel
import com.nutrino.audiocutter.presentation.ViewModel.MediaPlayerViewModel
import com.nutrino.audiocutter.presentation.ViewModel.RecentViewModel
import com.nutrino.audiocutter.presentation.ViewModel.VideoViewModel
import com.nutrino.audiocutter.presentation.components.BannerAdView
import java.io.File
import java.util.Locale


@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun AudioExtractorScreen(
    navController: NavController,
    videoViewModel: VideoViewModel = hiltViewModel(),
    mediaPlayerViewModel: MediaPlayerViewModel = hiltViewModel(),
    recentViewModel: RecentViewModel = hiltViewModel(),
    adsViewModel: AdsViewModel = hiltViewModel(),
    uri: String = "",
    videoDuration: Long = 0,
    videoName: String = "",
) {
    val context = LocalContext.current

    // Range slider for start and end time selection
    val startValue = rememberSaveable { mutableStateOf(0f) }
    val endValue = rememberSaveable { mutableStateOf(videoDuration.toFloat()) }

    // Manual time entry states (HH:MM:SS or MM:SS)
    val startText = rememberSaveable { mutableStateOf("") }
    val endText = rememberSaveable { mutableStateOf("") }

    val filename = rememberSaveable { mutableStateOf("Extracted $videoName") }

    // Flag to ensure ad only attempts once per successful extraction
    val adShown = rememberSaveable { mutableStateOf(false) }

    // Convert slider values to seconds
    val startTime = startValue.value.toLong()
    val endTime = endValue.value.toLong()

    val isUserProState by adsViewModel.isUserProState.collectAsStateWithLifecycle()
    var showExportAdDialog by rememberSaveable { mutableStateOf(false) }

    val audioExtractorState = videoViewModel.audioExtractorState.collectAsState()
    val upsertRecentState = recentViewModel.upsertRecentEntryState.collectAsState()
    val userLimitState by videoViewModel.userLimitState.collectAsState()

    // Daily Limit Dialog
    if (userLimitState.isLimitReached) {
        val nextRefreshDate = remember {
            val calendar = java.util.Calendar.getInstance()
            calendar.add(java.util.Calendar.DAY_OF_YEAR, 1)
            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()).format(calendar.time)
        }

        AlertDialog(
            onDismissRequest = { videoViewModel.resetUserLimitError() },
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
                        videoViewModel.resetUserLimitError()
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
                    onClick = { videoViewModel.resetUserLimitError() }
                ) {
                    Text("Maybe Later", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shape = RoundedCornerShape(24.dp)
        )
    }

    // Helper function to format time from seconds to MM:SS or HH:MM:SS
    fun formatTime(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, secs)
        } else {
            String.format(Locale.getDefault(), "%d:%02d", minutes, secs)
        }
    }

    // Helper function to parse time string (HH:MM:SS or MM:SS or SS) to milliseconds
    fun parseTimeToMillis(timeStr: String): Long? {
        return try {
            val parts = timeStr.split(":").map { it.trim().toLong() }
            when (parts.size) {
                1 -> parts[0] * 1000L // SS
                2 -> (parts[0] * 60 + parts[1]) * 1000L // MM:SS
                3 -> (parts[0] * 3600 + parts[1] * 60 + parts[2]) * 1000L // HH:MM:SS
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    // Initialize text fields
    LaunchedEffect(videoDuration) {
        if (startText.value.isEmpty()) startText.value = formatTime(0)
        if (endText.value.isEmpty()) endText.value = formatTime(videoDuration / 1000)
    }

    LaunchedEffect(uri) {
        // Convert file path to proper URI using File to avoid issues with special characters like # in filename
        val fileUri = android.net.Uri.fromFile(File(uri))
        mediaPlayerViewModel.initializePlayer(fileUri)
    }

    LaunchedEffect(audioExtractorState.value.data) {
        if (audioExtractorState.value.data.isNotBlank()) {
            recentViewModel.resetUpsertRecentEntryState()
            recentViewModel.upsertRecentEntry(
                recentTable = RecentTable(
                    featureType = "Audio Extractor",
                    inputUri = uri,
                    outputUri = audioExtractorState.value.data,
                    date_modified = System.currentTimeMillis().toString(),
                    input_duration = videoDuration.toString(),
                    output_duration = (endTime - startTime).toString(),
                    input_name = videoName,
                    output_name = filename.value.trim(),
                    input_size = "",
                    output_size = "",
                    fileType = FileTypes.AUDIO_FILE
                )
            )
        }
    }

    // Monitor playback position and pause at endValue
    LaunchedEffect(Unit) {
        val player = mediaPlayerViewModel.getPlayer()
        while (true) {
            if (player.isPlaying && player.currentPosition >= endValue.value) {
                player.pause()
            }
            kotlinx.coroutines.delay(100) // Check every 100ms
        }
    }

    val isPlaying = remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val player = mediaPlayerViewModel.getPlayer()
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying.value = playing
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.pause()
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
                    .height(300.dp)
            )

            when {
                audioExtractorState.value.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(24.dp)
                    )
                    return@Column
                }

                audioExtractorState.value.error != null -> {
                    navController.navigate(AUDIOEXTRACTORERRORSTATE)
                }

                audioExtractorState.value.data.isNotBlank() && !adShown.value -> {
                    if (upsertRecentState.value.isLoading ||
                        (upsertRecentState.value.data.isBlank() && upsertRecentState.value.error == null)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(24.dp)
                        )
                        return@Column
                    }

                    adShown.value = true // prevent re-entry
                    navController.navigate(AUDIOEXTRACTORSUCCESSSTATE)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = filename.value,
                        onValueChange = { filename.value = it },
                        label = {
                            Text(
                                "Audio File Name",
                                color = MaterialTheme.colorScheme.primary
                            )
                        },
                        modifier = Modifier.fillMaxWidth(0.85f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.primary),
                        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Text)
                    )
                }

                // RANGE SLIDER FOR AUDIO EXTRACTION
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Select Audio Range to Extract",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(0.9f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        IconButton(
                            onClick = {
                                val player = mediaPlayerViewModel.getPlayer()
                                if (player.isPlaying) {
                                    player.pause()
                                } else {
                                    // If player is at or beyond the end handle, seek back to start handle before playing
                                    if (player.currentPosition >= endValue.value || player.currentPosition < startValue.value) {
                                        player.seekTo(startValue.value.toLong())
                                    }
                                    player.play()
                                }
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying.value) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying.value) "Pause" else "Play",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        RangeSlider(
                            value = startValue.value..endValue.value,
                            onValueChange = {
                                val oldStart = startValue.value
                                val oldEnd = endValue.value

                                startValue.value = it.start
                                endValue.value = it.endInclusive

                                // Seek player to the handle that moved
                                if (it.start != oldStart) {
                                    mediaPlayerViewModel.getPlayer().seekTo(it.start.toLong())
                                } else if (it.endInclusive != oldEnd) {
                                    mediaPlayerViewModel.getPlayer().pause()
                                }

                                // Update text fields when slider moves
                                startText.value = formatTime(it.start.toLong() / 1000)
                                endText.value = formatTime(it.endInclusive.toLong() / 1000)
                            },
                            valueRange = 0f..videoDuration.toFloat(),
                            steps = 0, // Always allow slider to work
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        OutlinedTextField(
                            value = startText.value,
                            onValueChange = { newValue ->
                                startText.value = newValue
                                val parsed = parseTimeToMillis(newValue)
                                if (parsed != null) {
                                    val milli = parsed.toFloat()
                                    if (milli >= 0 && milli < endValue.value) {
                                        startValue.value = milli
                                        mediaPlayerViewModel.getPlayer().seekTo(milli.toLong())
                                    }
                                }
                            },
                            label = { Text("Start (HH:MM:SS)", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                        )
                        Spacer(modifier = Modifier.padding(8.dp))
                        OutlinedTextField(
                            value = endText.value,
                            onValueChange = { newValue ->
                                endText.value = newValue
                                val parsed = parseTimeToMillis(newValue)
                                if (parsed != null) {
                                    val milli = parsed.toFloat()
                                    if (milli > startValue.value && milli <= videoDuration) {
                                        endValue.value = milli
                                        mediaPlayerViewModel.getPlayer().pause()
                                    }
                                }
                            },
                            label = { Text("End (HH:MM:SS)", fontSize = 12.sp) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 14.sp
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        Text(
                            text = "Start: ${formatTime(startTime / 1000)}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "End: ${formatTime(endTime / 1000)}",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                }

                item {
                    val isProcessing = audioExtractorState.value.isLoading || userLimitState.isLoading

                    Button(
                        onClick = {
                            val isStartValid = startTime >= 0 // Allow 0
                            val isEndValid = endTime > 0
                            val isRangeValid = startTime < endTime && endTime <= videoDuration

                            if (isStartValid && isEndValid && isRangeValid && filename.value.isNotBlank()) {
                                val performExtract = {
                                    recentViewModel.resetUpsertRecentEntryState()
                                    val fileUri = android.net.Uri.fromFile(File(uri))
                                    videoViewModel.extractAudioFromVideo(
                                        uri = fileUri,
                                        startTime = startTime,
                                        endTime = endTime,
                                        filename = filename.value.trim()
                                    )
                                }

                                if (isUserProState.data) {
                                    performExtract()
                                } else {
                                    showExportAdDialog = true
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "Please enter valid start/end time or file name",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.75f)
                            .height(60.dp),
                        shape = RoundedCornerShape(12.dp),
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
                            Text("Extract Audio 🎵", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            if (showExportAdDialog) {
                ExportOptInRewardedAdDialog(
                    title = "Watch Ad to Extract Audio",
                    message = "Watch a short video ad to extract and save your audio file, or upgrade to Pro for ad-free exports.",
                    onWatchAdClick = {
                        showExportAdDialog = false
                        val activity = context as? Activity
                        val performExtract = {
                            recentViewModel.resetUpsertRecentEntryState()
                            val fileUri = android.net.Uri.fromFile(File(uri))
                            videoViewModel.extractAudioFromVideo(
                                uri = fileUri,
                                startTime = startTime,
                                endTime = endTime,
                                filename = filename.value.trim()
                            )
                        }
                        if (activity != null) {
                            adsViewModel.requestAndShowRewardedAd(
                                activity = activity,
                                onAdDismissed = { performExtract() },
                                onAdFailed = { performExtract() }
                            )
                        } else {
                            performExtract()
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

            // Banner Ad at bottom
            BannerAdView(modifier = Modifier.fillMaxWidth())
        }
    }
}
