package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.data.model.imageLimitForPlan
import com.example.ui.GeneratedImageItem
import com.example.ui.GenerationUiState
import com.example.ui.MainViewModel
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.AppleSelectablePill
import com.example.ui.components.AppleTintedPillButton

@Composable
fun ImageCreateScreen(
    viewModel: MainViewModel,
    isSignedIn: Boolean,
    onOpenDrawer: () -> Unit,
    onRequireSignIn: (afterSignIn: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val imageState by viewModel.imageState.collectAsStateWithLifecycle()
    val sessionImages by viewModel.sessionImages.collectAsStateWithLifecycle()
    val pendingPrompt by viewModel.pendingImagePrompt.collectAsStateWithLifecycle()

    var prompt by rememberSaveable { mutableStateOf("") }
    var selectedStyle by rememberSaveable { mutableStateOf("Photorealistic") }
    var selectedRatio by rememberSaveable { mutableStateOf("1:1") }
    var bitmapPendingExport by rememberSaveable { mutableStateOf<Int?>(null) }

    val styles = listOf("Photorealistic", "Digital Art", "Minimal 3D", "Anime", "Oil Painting", "Cyberpunk")
    val ratios = listOf("1:1", "16:9", "9:16", "4:3", "3:4")
    val listState = rememberLazyListState()

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val idx = bitmapPendingExport
        val targetBitmap = idx?.let { sessionImages.getOrNull(it)?.bitmap }
            ?: (imageState as? GenerationUiState.Success)?.data?.bitmap
        if (uri != null && targetBitmap != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                targetBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bitmapPendingExport = null
    }

    LaunchedEffect(sessionImages.size, pendingPrompt) {
        val total = sessionImages.size + (if (pendingPrompt != null) 1 else 0)
        if (total > 0) listState.animateScrollToItem(total - 1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Chat-style Minimal Top Header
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
                Text(strings.imageTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }

            val used = userProfile?.imageUsedToday ?: 0L
            val imageLimit = imageLimitForPlan(userProfile?.plan)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "${(imageLimit - used).coerceAtLeast(0)}/${imageLimit}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Chat-Style Image Feed
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (sessionImages.isEmpty() && pendingPrompt == null && imageState !is GenerationUiState.Error) {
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
                            Icons.Rounded.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(34.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(strings.imageTitle, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    val samples = listOf(
                        "Futuristic Kurdish mountain city at golden sunset, ultra detailed",
                        "Minimalist luxury perfume bottle on dark obsidian stone, studio lighting",
                        "Cyberpunk rainy street in Duhok with neon Kurdish calligraphy"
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
                    items(sessionImages.indices.toList(), key = { idx -> sessionImages[idx].id }) { idx ->
                        val item = sessionImages[idx]
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            // User prompt bubble
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 520.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(item.prompt, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = "${item.style} • ${item.aspectRatio}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            // Assistant image card
                            GeneratedImageCard(
                                item = item,
                                downloadLabel = strings.downloadPng,
                                shareLabel = strings.share,
                                onDownload = {
                                    bitmapPendingExport = idx
                                    exportPngLauncher.launch("rayanexo-${item.id}.png")
                                },
                                onShare = {
                                    ShareUtils.sharePngBitmap(context, item.bitmap, "rayanexo-${item.id}.png")
                                }
                            )
                        }
                    }

                    if (pendingPrompt != null) {
                        item(key = "pending_image") {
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
                                        Text(strings.generatingImageNotice, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    if (imageState is GenerationUiState.Error) {
                        item(key = "image_error") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = (imageState as GenerationUiState.Error).message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Style & Ratio Chips tucked cleanly above the Floating Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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

        // Floating Pill Composer (Chat-Style!)
        val isLoading = imageState is GenerationUiState.Loading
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
                                text = strings.imagePromptHint,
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
                                .testTag("image_prompt_input")
                        )
                    }

                    val dispatchImage: () -> Unit = {
                        val p = prompt
                        prompt = ""
                        viewModel.generateImage(
                            prompt = p,
                            style = selectedStyle,
                            aspectRatio = selectedRatio,
                            loadingMsg = strings.generatingImageNotice,
                            rateLimitMsg = strings.rateLimitMessage,
                            dailyLimitMsg = strings.dailyLimitReached,
                            savedMsg = strings.savedToLibrary
                        )
                    }
                    Surface(
                        onClick = {
                            if (canSend) {
                                if (isSignedIn) {
                                    dispatchImage()
                                } else {
                                    onRequireSignIn(dispatchImage)
                                }
                            }
                        },
                        enabled = canSend || isLoading,
                        shape = CircleShape,
                        color = if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("image_generate_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = strings.generateImage,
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
private fun GeneratedImageCard(
    item: GeneratedImageItem,
    downloadLabel: String,
    shareLabel: String,
    onDownload: () -> Unit,
    onShare: () -> Unit
) {
    AppleGroupedSurface {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                bitmap = item.bitmap.asImageBitmap(),
                contentDescription = item.prompt,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (item.aspectRatio) {
                            "16:9" -> 16f / 9f
                            "9:16" -> 9f / 16f
                            "4:3" -> 4f / 3f
                            "3:4" -> 3f / 4f
                            else -> 1f
                        }
                    ),
                contentScale = ContentScale.Crop
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppleTintedPillButton(onClick = onDownload, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(downloadLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            AppleTintedPillButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = shareLabel, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(shareLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}
