package com.nutrino.audiocutter.presentation.Screens.videofilter

import android.app.Activity
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.nutrino.audiocutter.Constants.FileTypes
import com.nutrino.audiocutter.data.room.entity.RecentTable
import com.nutrino.audiocutter.presentation.Navigation.PROPACKAGESCREEN
import com.nutrino.audiocutter.presentation.Navigation.VIDEOFILTERERRORSTATE
import com.nutrino.audiocutter.presentation.Navigation.VIDEOFILTERSUCCESSSTATE
import com.nutrino.audiocutter.presentation.Utils.VideoFilter
import com.nutrino.audiocutter.presentation.Utils.VideoFilterEngine
import com.nutrino.audiocutter.presentation.ViewModel.AdsViewModel
import com.nutrino.audiocutter.presentation.ViewModel.MediaPlayerViewModel
import com.nutrino.audiocutter.presentation.ViewModel.RecentViewModel
import com.nutrino.audiocutter.presentation.ViewModel.VideoFilterViewModel
import com.nutrino.audiocutter.presentation.components.BannerAdView
import com.nutrino.audiocutter.presentation.components.ExportOptInRewardedAdDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(UnstableApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VideoFilterScreen(
    navController: NavController,
    videoFilterViewModel: VideoFilterViewModel = hiltViewModel(),
    mediaPlayerViewModel: MediaPlayerViewModel = hiltViewModel(),
    recentViewModel: RecentViewModel = hiltViewModel(),
    adsViewModel: AdsViewModel = hiltViewModel(),
    uri: String = "",
    videoDuration: Long = 0,
    videoName: String = ""
) {
    val context = LocalContext.current

    val outputName = rememberSaveable { mutableStateOf("Filter $videoName") }
    val adShown = rememberSaveable { mutableStateOf(false) }

    var selectedFilter by rememberSaveable { mutableStateOf(VideoFilter.NORMAL) }

    val videoFilterState by videoFilterViewModel.videoFilterApplyState.collectAsState()
    val upsertRecentState = recentViewModel.upsertRecentEntryState.collectAsState()
    val userLimitState by videoFilterViewModel.userLimitState.collectAsState()

    val isUserProState by adsViewModel.isUserProState.collectAsStateWithLifecycle()
    var showExportAdDialog by rememberSaveable { mutableStateOf(false) }

    // Initialize player on launch
    LaunchedEffect(uri) {
        val fileUri = Uri.fromFile(File(uri))
        mediaPlayerViewModel.initializePlayer(fileUri)
        // Set initial video effect
        mediaPlayerViewModel.setVideoEffects(VideoFilterEngine.getFilterEffects(selectedFilter))
    }

    // Save recent entry when filter application completes
    LaunchedEffect(videoFilterState.data) {
        if (videoFilterState.data.isNotBlank()) {
            recentViewModel.resetUpsertRecentEntryState()
            recentViewModel.upsertRecentEntry(
                recentTable = RecentTable(
                    featureType = "Video Filters",
                    inputUri = uri,
                    outputUri = videoFilterState.data,
                    date_modified = System.currentTimeMillis().toString(),
                    input_duration = videoDuration.toString(),
                    output_duration = videoDuration.toString(),
                    input_name = videoName,
                    output_name = outputName.value.trim(),
                    input_size = "",
                    output_size = "",
                    fileType = FileTypes.VIDEO_FILE
                )
            )
        }
    }

    // Daily Limit Dialog
    if (userLimitState.isLimitReached) {
        val nextRefreshDate = remember {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(calendar.time)
        }

        AlertDialog(
            onDismissRequest = { videoFilterViewModel.resetUserLimitError() },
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
                        videoFilterViewModel.resetUserLimitError()
                        navController.navigate(PROPACKAGESCREEN)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Get Studio Pro", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { videoFilterViewModel.resetUserLimitError() }) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Player Container occupying 60% of total column height
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.6f)
                .background(Color.Black),
            contentAlignment = Alignment.Center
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
                modifier = Modifier.fillMaxSize()
            )
        }

        // Controls Container occupying remaining 40% height
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.4f)
        ) {
            when {
                videoFilterState.isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Applying Video Filter...",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                videoFilterState.error != null -> {
                    LaunchedEffect(videoFilterState.error) {
                        navController.navigate(VIDEOFILTERERRORSTATE)
                    }
                }

                videoFilterState.data.isNotBlank() && !adShown.value -> {
                    if (upsertRecentState.value.isLoading ||
                        (upsertRecentState.value.data.isBlank() && upsertRecentState.value.error == null)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    } else {
                        adShown.value = true
                        LaunchedEffect(Unit) {
                            navController.navigate(VIDEOFILTERSUCCESSSTATE)
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Filename Input Card
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Output Settings",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    OutlinedTextField(
                                        value = outputName.value,
                                        onValueChange = { outputName.value = it },
                                        label = { Text("Video File Name", color = MaterialTheme.colorScheme.primary) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                        ),
                                        textStyle = TextStyle(
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                                    )
                                }
                            }
                        }

                        // Video Filter Selection Bar
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = "Filters",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "Select Filter Preset",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        contentPadding = PaddingValues(vertical = 4.dp)
                                    ) {
                                        items(VideoFilter.entries.toTypedArray()) { filter ->
                                            val isSelected = selectedFilter == filter
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    selectedFilter = filter
                                                    // Live preview on ExoPlayer
                                                    mediaPlayerViewModel.setVideoEffects(
                                                        VideoFilterEngine.getFilterEffects(filter)
                                                    )
                                                },
                                                label = {
                                                    Text(
                                                        text = filter.displayName,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                                    containerColor = MaterialTheme.colorScheme.surface
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Action Button
                        item {
                            val isProcessing = videoFilterState.isLoading || userLimitState.isLoading

                            Button(
                                onClick = {
                                    if (outputName.value.isBlank()) {
                                        Toast.makeText(context, "Please enter output filename", Toast.LENGTH_SHORT).show()
                                        return@Button
                                    }

                                    val performApplyFilter = {
                                        val fileUri = Uri.fromFile(File(uri))
                                        recentViewModel.resetUpsertRecentEntryState()
                                        videoFilterViewModel.applyVideoFilter(
                                            uri = fileUri,
                                            filter = selectedFilter,
                                            filename = outputName.value.trim()
                                        )
                                    }

                                    if (isUserProState.data) {
                                        performApplyFilter()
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
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Apply Filter 🎨",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showExportAdDialog) {
            ExportOptInRewardedAdDialog(
                title = "Watch Ad to Apply Filter",
                message = "Watch a short video ad to process and save your filtered video file, or upgrade to Pro for ad-free exports.",
                onWatchAdClick = {
                    showExportAdDialog = false
                    val activity = context as? Activity
                    val performApplyFilter = {
                        val fileUri = Uri.fromFile(File(uri))
                        recentViewModel.resetUpsertRecentEntryState()
                        videoFilterViewModel.applyVideoFilter(
                            uri = fileUri,
                            filter = selectedFilter,
                            filename = outputName.value.trim()
                        )
                    }
                    if (activity != null) {
                        adsViewModel.requestAndShowRewardedAd(
                            activity = activity,
                            onAdDismissed = { performApplyFilter() },
                            onAdFailed = { performApplyFilter() }
                        )
                    } else {
                        performApplyFilter()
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
