package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.data.model.videoCreditCostFor
import com.example.data.model.videoLimitForPlan
import com.example.ui.GeneratedVideoResult
import com.example.ui.GenerationUiState
import com.example.ui.MainViewModel
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleSelectablePill
import com.example.ui.components.AppleTintedPillButton
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun VideoAiScreen(
    viewModel: MainViewModel,
    isSignedIn: Boolean,
    onOpenDrawer: () -> Unit,
    onRequireSignIn: (afterSignIn: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val videoState by viewModel.videoState.collectAsStateWithLifecycle()
    val sessionVideos by viewModel.sessionVideos.collectAsStateWithLifecycle()
    val pendingPrompt by viewModel.pendingVideoPrompt.collectAsStateWithLifecycle()

    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedDuration by rememberSaveable { mutableStateOf("10s") }
    var selectedRatio by rememberSaveable { mutableStateOf("16:9") }
    var selectedStyle by rememberSaveable { mutableStateOf("Cinematic") }
    var videoIdxPendingExport by rememberSaveable { mutableStateOf<Int?>(null) }

    val durations = listOf("5s", "10s", "15s")
    val ratios = listOf("16:9", "9:16", "1:1")
    val styles = listOf("Cinematic", "Anime", "3D Render", "Documentary")
    val currentCreditCost = videoCreditCostFor(selectedDuration)
    val listState = rememberLazyListState()

    val exportMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4")
    ) { uri ->
        val path = videoIdxPendingExport?.let { sessionVideos.getOrNull(it)?.videoFilePath }
            ?: (videoState as? GenerationUiState.Success)?.data?.videoFilePath
        if (uri != null && !path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                viewModel.showBanner(strings.savedSuccess)
            }
        }
        videoIdxPendingExport = null
    }

    val exportKeyframeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = videoIdxPendingExport?.let { sessionVideos.getOrNull(it)?.keyframeBitmap }
            ?: (videoState as? GenerationUiState.Success)?.data?.keyframeBitmap
        if (uri != null && bmp != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        videoIdxPendingExport = null
    }

    LaunchedEffect(sessionVideos.size, pendingPrompt) {
        val total = sessionVideos.size + (if (pendingPrompt != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Minimal Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenDrawer,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, contentDescription = "Menu", modifier = Modifier.size(22.dp))
                    }
                }
                Column {
                    Text(strings.videoTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "720p HD • ${currentCreditCost} cr / $selectedDuration",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            val used = userProfile?.videoUsedToday ?: 0L
            val videoLimit = videoLimitForPlan(userProfile?.plan)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "${(videoLimit - used).coerceAtLeast(0)}/${videoLimit}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Studio capability strip
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Videocam,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.veoComingSoonNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        // Chat-style Video Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (sessionVideos.isEmpty() && pendingPrompt == null && videoState !is GenerationUiState.Error) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Icon(
                            Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(34.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(strings.videoTitle, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.videoSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    val samples = listOf(
                        "Drone shot flying over snow-capped Zagros mountains at sunrise",
                        "Slow-motion espresso pour in a dark minimalist cafe, cinematic bokeh",
                        "Futuristic electric hypercar driving through neon rain at night"
                    )
                    AppleGroupedSurface(modifier = Modifier.widthIn(max = 520.dp)) {
                        samples.forEachIndexed { idx, sample ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { prompt = sample }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(sample, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (idx < samples.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(sessionVideos.indices.toList(), key = { idx -> sessionVideos[idx].id }) { idx ->
                        val res = sessionVideos[idx]
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(res.prompt, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = "720p HD • ${res.duration} • ${res.aspectRatio} • ${res.style}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            VideoResultChatCard(
                                res = res,
                                onCopyPrompt = { clipboard.setText(AnnotatedString(res.plan.veoPrompt)) },
                                onDownloadMp4 = {
                                    videoIdxPendingExport = idx
                                    exportMp4Launcher.launch("rayanexo-video-720p.mp4")
                                },
                                onShareMp4 = {
                                    res.videoFilePath?.let { path ->
                                        ShareUtils.shareVideoFile(context, path, res.plan.title)
                                    }
                                },
                                onDownloadKeyframe = {
                                    videoIdxPendingExport = idx
                                    exportKeyframeLauncher.launch("rayanexo-frame-720p.png")
                                }
                            )
                        }
                    }

                    if (pendingPrompt != null) {
                        item(key = "pending_video") {
                            val loadingMsg = (videoState as? GenerationUiState.Loading)?.progressMessage ?: strings.videoStagePlan
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Surface(
                                        modifier = Modifier.widthIn(max = 520.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
                                    ) {
                                        Text(
                                            text = pendingPrompt.orEmpty(),
                                            style = MaterialTheme.typography.bodyLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                AppleGroupedSurface {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                        Text(loadingMsg, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    if (videoState is GenerationUiState.Error) {
                        item(key = "video_error") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = (videoState as GenerationUiState.Error).message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Duration, Ratio & Style Pills tucked above Floating Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            durations.forEach { dur ->
                val cost = videoCreditCostFor(dur)
                AppleSelectablePill(
                    selected = selectedDuration == dur,
                    label = "$dur • ${cost}cr",
                    onClick = { selectedDuration = dur }
                )
            }
            ratios.forEach { ratio ->
                AppleSelectablePill(
                    selected = selectedRatio == ratio,
                    label = ratio,
                    onClick = { selectedRatio = ratio }
                )
            }
            styles.forEach { st ->
                AppleSelectablePill(
                    selected = selectedStyle == st,
                    label = st,
                    onClick = { selectedStyle = st }
                )
            }
        }

        // Floating Pill Composer
        val isLoading = videoState is GenerationUiState.Loading
        val canSend = prompt.isNotBlank() && !isLoading
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (prompt.isEmpty()) {
                            Text(
                                text = strings.videoPromptHint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_prompt_input")
                        )
                    }

                    val dispatchVideo: () -> Unit = {
                        val p = prompt
                        prompt = ""
                        viewModel.generateVideoConcept(
                            prompt = p,
                            duration = selectedDuration,
                            aspectRatio = selectedRatio,
                            style = selectedStyle,
                            rateLimitMsg = strings.rateLimitMessage,
                            dailyLimitMsg = strings.dailyLimitReached,
                            savedMsg = strings.savedToLibrary,
                            stagePlanMsg = strings.videoStagePlan,
                            stageFramesMsg = strings.videoStageFrames,
                            stageRenderMsg = strings.videoStageRender
                        )
                    }
                    Surface(
                        onClick = {
                            if (canSend) {
                                if (isSignedIn) {
                                    dispatchVideo()
                                } else {
                                    onRequireSignIn(dispatchVideo)
                                }
                            }
                        },
                        enabled = canSend || isLoading,
                        shape = CircleShape,
                        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("video_generate_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = strings.generateStoryboard,
                                    tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoResultChatCard(
    res: GeneratedVideoResult,
    onCopyPrompt: () -> Unit,
    onDownloadMp4: () -> Unit,
    onShareMp4: () -> Unit,
    onDownloadKeyframe: () -> Unit
) {
    val strings = LocalStrings.current
    val aspect = when (res.aspectRatio) {
        "9:16" -> 9f / 16f
        "1:1" -> 1f
        else -> 16f / 9f
    }
    val hasPlayableMp4 = remember(res.videoFilePath) {
        !res.videoFilePath.isNullOrBlank() && File(res.videoFilePath).exists()
    }

    AppleGroupedSurface {
        Text(res.plan.title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = "720p HD • ${res.duration} • ${res.aspectRatio} • ${res.plan.visualMood}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )

        if (hasPlayableMp4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF05070D))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            val controller = MediaController(ctx)
                            controller.setAnchorView(this)
                            setMediaController(controller)
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                            setVideoURI(Uri.fromFile(File(res.videoFilePath!!)))
                        }
                    },
                    update = { vv ->
                        if (vv.tag != res.videoFilePath) {
                            vv.tag = res.videoFilePath
                            vv.setVideoURI(Uri.fromFile(File(res.videoFilePath!!)))
                            vv.start()
                        }
                    }
                )
            }
        } else {
            val frames = remember(res.keyframes, res.keyframeBitmap) {
                res.keyframes.ifEmpty { listOfNotNull(res.keyframeBitmap) }
            }
            if (frames.isNotEmpty()) {
                AnimatedKenBurnsPlayer(
                    frames = frames,
                    aspectRatio = aspect,
                    contentDescription = res.plan.title
                )
            }
        }

        // Download / Share / Copy Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasPlayableMp4) {
                ApplePrimaryButton(onClick = onDownloadMp4) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.downloadVideoLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                AppleTintedPillButton(onClick = onShareMp4) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.shareVideoLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            } else if (res.keyframeBitmap != null) {
                AppleTintedPillButton(onClick = onDownloadKeyframe) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.downloadPng, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
            AppleTintedPillButton(onClick = onCopyPrompt) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.copyVeoPrompt, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = strings.aiProductionPromptLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(res.plan.veoPrompt, style = MaterialTheme.typography.bodyMedium)
            }
        }

        res.plan.scenes.forEachIndexed { idx, scene ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${strings.sceneLabel} ${idx + 1} (${scene.timeRange})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(scene.visualDescription, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "${strings.cameraLabel}: ${scene.cameraMovement} • ${strings.audioLabel}: ${scene.audioCue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedKenBurnsPlayer(
    frames: List<Bitmap>,
    aspectRatio: Float,
    contentDescription: String
) {
    var activeIndex by remember(frames) { mutableIntStateOf(0) }
    LaunchedEffect(frames) {
        if (frames.size > 1) {
            while (true) {
                delay(3200L)
                activeIndex = (activeIndex + 1) % frames.size
            }
        }
    }
    val infiniteTransition = rememberInfiniteTransition(label = "ken_burns")
    val zoom by infiniteTransition.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zoom"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF05070D))
    ) {
        Crossfade(
            targetState = frames[activeIndex.coerceIn(0, frames.lastIndex)],
            animationSpec = tween(700),
            label = "scene_crossfade"
        ) { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = zoom,
                        scaleY = zoom
                    )
            )
        }
    }
}
