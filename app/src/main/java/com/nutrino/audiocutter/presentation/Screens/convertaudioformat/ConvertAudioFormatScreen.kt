package com.nutrino.audiocutter.presentation.Screens.convertaudioformat

import android.app.Activity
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SwapHoriz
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import com.nutrino.audiocutter.presentation.Navigation.PROPACKAGESCREEN
import com.nutrino.audiocutter.presentation.components.ExportOptInRewardedAdDialog
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.nutrino.audiocutter.Constants.FileTypes
import com.nutrino.audiocutter.data.room.entity.RecentTable
import com.nutrino.audiocutter.presentation.Navigation.CONVERTAUDIOFORMATERRORSTATE
import com.nutrino.audiocutter.presentation.Navigation.CONVERTAUDIOFORMATSUCCESSSTATE
import com.nutrino.audiocutter.presentation.ViewModel.AdsViewModel
import com.nutrino.audiocutter.presentation.ViewModel.ConvertAudioFormatViewModel
import com.nutrino.audiocutter.presentation.ViewModel.MediaPlayerViewModel
import com.nutrino.audiocutter.presentation.ViewModel.RecentViewModel
import com.nutrino.audiocutter.presentation.components.BannerAdView
import java.io.File

// Data class representing an output audio format supported by Transformer
data class AudioFormatOption(
    val displayName: String,
    val mimeType: String,
    val extension: String,
    val comingSoon: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@UnstableApi
@Composable
fun ConvertAudioFormatScreen(
    navController: NavController,
    convertAudioFormatViewModel: ConvertAudioFormatViewModel = hiltViewModel(),
    mediaPlayerViewModel: MediaPlayerViewModel = hiltViewModel(),
    recentViewModel: RecentViewModel = hiltViewModel(),
    adsViewModel: AdsViewModel = hiltViewModel(),
    uri: String = "",
    songDuration: Long = 0,
    songName: String = ""
) {
    val context = LocalContext.current

    val supportedFormats = remember {
        listOf(
            AudioFormatOption("AAC (.m4a)", MimeTypes.AUDIO_AAC, "m4a"),
            AudioFormatOption("MP3 (.mp3) — Coming Soon", "", "mp3", comingSoon = true),
            AudioFormatOption("WAV (.wav) — Coming Soon", "", "wav", comingSoon = true),
            AudioFormatOption("OGG (.ogg) — Coming Soon", "", "ogg", comingSoon = true),
            AudioFormatOption("FLAC (.flac) — Coming Soon", "", "flac", comingSoon = true)
        )
    }

    // State
    val filename = rememberSaveable { mutableStateOf("Converted $songName") }
    var selectedFormatIndex by rememberSaveable { mutableStateOf(0) }
    var dropdownExpanded by remember { mutableStateOf(false) }
    val adShown = rememberSaveable { mutableStateOf(false) }

    val isUserProState by adsViewModel.isUserProState.collectAsStateWithLifecycle()
    var showExportAdDialog by rememberSaveable { mutableStateOf(false) }

    val convertState by convertAudioFormatViewModel.convertAudioFormatState.collectAsState()
    val upsertRecentState = recentViewModel.upsertRecentEntryState.collectAsState()

    // Initialize player
    LaunchedEffect(uri) {
        mediaPlayerViewModel.initializePlayer(uri.toUri())
    }

    // Save conversion to recent table when operation completes
    LaunchedEffect(convertState.data) {
        if (convertState.data.isNotBlank()) {
            recentViewModel.resetUpsertRecentEntryState()
            
            // Get output file size
            val outputSize = runCatching {
                val outputUri = convertState.data.toUri()
                if (outputUri.scheme == "content") {
                    context.contentResolver.openAssetFileDescriptor(outputUri, "r")?.use { it.length.toString() } ?: ""
                } else {
                    val path = outputUri.path ?: convertState.data
                    File(path).length().toString()
                }
            }.getOrDefault("")
            
            recentViewModel.upsertRecentEntry(
                recentTable = RecentTable(
                    featureType = "Audio Converter",
                    inputUri = uri,
                    outputUri = convertState.data,
                    date_modified = System.currentTimeMillis().toString(),
                    input_duration = songDuration.toString(),
                    output_duration = songDuration.toString(),  // Same duration as input
                    input_name = songName,
                    output_name = filename.value.trim(),
                    input_size = "",
                    output_size = outputSize,
                    fileType = FileTypes.AUDIO_FILE
                )
            )
        }
    }

    // Cleanup on dispose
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
            // ExoPlayer Studio Card Container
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
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Audio Format Preview",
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

            // Handle states
            when {
                convertState.isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(24.dp)
                    )
                    return@Column
                }
                convertState.error != null -> {
                    navController.navigate(CONVERTAUDIOFORMATERRORSTATE)
                }
                convertState.data.isNotBlank() && !adShown.value -> {
                    // Wait for recent entry to be saved
                    if (upsertRecentState.value.isLoading ||
                        (upsertRecentState.value.data.isBlank() && upsertRecentState.value.error == null)
                    ) {
                        return@Column
                    }

                    adShown.value = true // prevent re-entry
                    navController.navigate(CONVERTAUDIOFORMATSUCCESSSTATE)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Filename input
                item {
                    OutlinedTextField(
                        value = filename.value,
                        onValueChange = { filename.value = it },
                        label = { Text("Output Filename", color = MaterialTheme.colorScheme.primary) },
                        placeholder = { Text("Enter filename for converted audio", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)) },
                        modifier = Modifier.fillMaxWidth(0.92f),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Text)
                    )
                }

                // Format selector section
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
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                "Select Output Format",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            // Dropdown for format selection
                            ExposedDropdownMenuBox(
                                expanded = dropdownExpanded,
                                onExpandedChange = { dropdownExpanded = !dropdownExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = supportedFormats[selectedFormatIndex].displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Output Format", color = MaterialTheme.colorScheme.primary) },
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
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
                                    expanded = dropdownExpanded,
                                    onDismissRequest = { dropdownExpanded = false }
                                ) {
                                    supportedFormats.forEachIndexed { index, format ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = format.displayName,
                                                    color = if (format.comingSoon)
                                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                                    else if (index == selectedFormatIndex)
                                                        MaterialTheme.colorScheme.primary
                                                    else
                                                        MaterialTheme.colorScheme.onSurface
                                                )
                                            },
                                            onClick = {
                                                if (!format.comingSoon) {
                                                    selectedFormatIndex = index
                                                    dropdownExpanded = false
                                                }
                                            },
                                            enabled = !format.comingSoon
                                        )
                                    }
                                }
                            }

                            // Format info
                            Text(
                                text = "Target: ${supportedFormats[selectedFormatIndex].extension.uppercase()} format",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Convert button
                item {
                    Button(
                        onClick = {
                            if (filename.value.isBlank()) {
                                Toast.makeText(
                                    context,
                                    "Please enter a filename",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                val performConvert = {
                                    val selectedFormat = supportedFormats[selectedFormatIndex]
                                    convertAudioFormatViewModel.convertAudioFormat(
                                        context = context,
                                        uri = uri,
                                        outputMimeType = selectedFormat.mimeType,
                                        outputExtension = selectedFormat.extension,
                                        filename = filename.value.trim()
                                    )
                                }

                                if (isUserProState.data) {
                                    performConvert()
                                } else {
                                    showExportAdDialog = true
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(52.dp),
                        enabled = !convertState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (convertState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Convert Audio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Banner Ad at bottom
        if (showExportAdDialog) {
            ExportOptInRewardedAdDialog(
                title = "Watch Ad to Convert Format",
                message = "Watch a short video ad to process and save your converted audio file, or upgrade to Pro for ad-free exports.",
                onWatchAdClick = {
                    showExportAdDialog = false
                    val activity = context as? Activity
                    val performConvert = {
                        val selectedFormat = supportedFormats[selectedFormatIndex]
                        convertAudioFormatViewModel.convertAudioFormat(
                            context = context,
                            uri = uri,
                            outputMimeType = selectedFormat.mimeType,
                            outputExtension = selectedFormat.extension,
                            filename = filename.value.trim()
                        )
                    }
                    if (activity != null) {
                        adsViewModel.requestAndShowRewardedAd(
                            activity = activity,
                            onAdDismissed = { performConvert() },
                            onAdFailed = { performConvert() }
                        )
                    } else {
                        performConvert()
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
