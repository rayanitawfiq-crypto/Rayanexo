package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Web
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.ui.BuildStepStatus
import com.example.ui.GenerationUiState
import com.example.ui.MainViewModel
import com.example.ui.StreamState
import com.example.ui.WebsiteBuildStep
import com.example.ui.WebsiteStepKey
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleTintedPillButton
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.roundToInt

private class RayanexoAndroidDbBridge(
    private val scope: CoroutineScope,
    private val webView: WebView,
    private val onExecute: suspend (siteId: String, op: String, col: String, docId: String, payload: String) -> String
) {
    @JavascriptInterface
    fun request(reqId: String, siteId: String, op: String, col: String, docId: String, payload: String) {
        scope.launch {
            val responseJson = onExecute(siteId, op, col, docId, payload)
            withContext(Dispatchers.Main) {
                webView.evaluateJavascript(
                    "window.__rxDbResolve && window.__rxDbResolve(${JSONObject.quote(reqId)}, $responseJson);",
                    null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildWebsiteScreen(
    viewModel: MainViewModel,
    isSignedIn: Boolean,
    onOpenDrawer: () -> Unit,
    onRequireSignIn: (afterSignIn: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val websiteState by viewModel.websiteState.collectAsStateWithLifecycle()
    val savedPrompt by viewModel.websitePrompt.collectAsStateWithLifecycle()
    val studioMessages by viewModel.websiteMessages.collectAsStateWithLifecycle()
    val buildSteps by viewModel.websiteBuildSteps.collectAsStateWithLifecycle()
    val useDatabase by viewModel.websiteUseDatabase.collectAsStateWithLifecycle()
    val publishedSiteId by viewModel.publishedSiteId.collectAsStateWithLifecycle()
    val publishedSiteUrl by viewModel.publishedSiteUrl.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishingWebsite.collectAsStateWithLifecycle()
    val billingSettings by viewModel.billingSettings.collectAsStateWithLifecycle()
    val savedProjectsState by viewModel.websiteProjectsState.collectAsStateWithLifecycle()
    val currentProjectId by viewModel.currentWebsiteProjectId.collectAsStateWithLifecycle()
    val savedProjects = (savedProjectsState as? StreamState.Success)?.data.orEmpty()

    var promptInput by rememberSaveable(savedPrompt) {
        mutableStateOf(if (websiteState is GenerationUiState.Success) "" else savedPrompt)
    }
    var showCodeView by rememberSaveable { mutableStateOf(false) }
    var mobileViewport by rememberSaveable { mutableStateOf(true) }
    var showPublishSheet by rememberSaveable { mutableStateOf(false) }
    var showSavedSitesSheet by rememberSaveable { mutableStateOf(false) }
    var fullscreenPreviewOpen by rememberSaveable { mutableStateOf(false) }
    var zoomScale by rememberSaveable { mutableFloatStateOf(1.0f) }

    val listState = rememberLazyListState()

    val currentHtml = when (val st = websiteState) {
        is GenerationUiState.Success -> st.data
        is GenerationUiState.Streaming -> st.partialText
        else -> null
    }
    val hasWebsite = !currentHtml.isNullOrBlank()
    val isGenerating = websiteState is GenerationUiState.Loading || websiteState is GenerationUiState.Streaming

    LaunchedEffect(studioMessages.size, buildSteps, publishedSiteUrl) {
        val total = studioMessages.size +
            (if (buildSteps.isNotEmpty()) 1 else 0) +
            (if (hasWebsite) 1 else 0) +
            (if (publishedSiteUrl.isNotBlank()) 1 else 0)
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null && currentHtml != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(currentHtml.toByteArray(Charsets.UTF_8))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Studio Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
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
                Text(
                    text = strings.webTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isGenerating || isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
                if (hasWebsite || studioMessages.isNotEmpty()) {
                    Surface(
                        onClick = {
                            showCodeView = false
                            fullscreenPreviewOpen = false
                            viewModel.startNewWebsite()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("website_new_site_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.newSiteBtn, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.newSiteBtn,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (hasWebsite) {
                    Surface(
                        onClick = {
                            val publishAction = {
                                viewModel.publishCurrentWebsite(strings.publishedLinkReady)
                            }
                            if (isSignedIn) publishAction() else onRequireSignIn(publishAction)
                        },
                        enabled = !isPublishing && !isGenerating,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("website_publish_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = strings.publishSite,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isPublishing) strings.publishingSite else strings.publishSite,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Studio Action Toolbar: Database (Firebase) Toggle + Fullscreen Preview + Code + Export Sheet
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { viewModel.toggleWebsiteDatabase() },
                shape = CircleShape,
                color = if (useDatabase) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (useDatabase) 1.dp else 0.5.dp,
                    color = if (useDatabase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                ),
                modifier = Modifier.testTag("website_db_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = strings.useDatabaseLabel,
                        tint = if (useDatabase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = strings.useDatabaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (useDatabase) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (useDatabase) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }

            if (savedProjects.isNotEmpty()) {
                Surface(
                    onClick = { showSavedSitesSheet = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("website_saved_sites_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = strings.savedSitesBtn,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${strings.savedSitesBtn} (${savedProjects.size})",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            if (hasWebsite) {
                Surface(
                    onClick = { fullscreenPreviewOpen = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("website_fullscreen_preview_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Fullscreen,
                            contentDescription = strings.fullscreenPreview,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(strings.fullscreenPreview, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    onClick = { showCodeView = !showCodeView },
                    shape = CircleShape,
                    color = if (showCodeView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = strings.codeMode, modifier = Modifier.size(15.dp))
                        Text(strings.codeMode, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    onClick = { showPublishSheet = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = strings.exportHtml, modifier = Modifier.size(15.dp))
                        Text(strings.exportHtml, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (websiteState is GenerationUiState.Error) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = (websiteState as GenerationUiState.Error).message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // Studio Workspace Feed (Messages + Step-by-Step Build Progress + Mini Preview / Code + Published Link)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            if (!hasWebsite && studioMessages.isEmpty() && buildSteps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Web,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(16.dp)
                                .size(36.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(strings.webTitle, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.webEmptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))

                    val templates = listOf(
                        "Modern dark AI SaaS landing page with pricing cards and animated hero",
                        "Kurdish luxury coffee shop & menu website with reservation form",
                        "Task & notes web app connected with Firebase Database"
                    )
                    AppleGroupedSurface(modifier = Modifier.widthIn(max = 520.dp)) {
                        templates.forEachIndexed { idx, tpl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { promptInput = tpl }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(tpl, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (idx < templates.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(studioMessages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary,
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.widthIn(max = 320.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = msg.content,
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (msg.usesDatabase) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Storage,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.9f),
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = strings.useDatabaseLabel,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            val dynamicHeadline = if (msg.siteTitle.isNotBlank() || msg.rawPrompt.isNotBlank()) {
                                                if (msg.isEdit) {
                                                    "${strings.siteChangesNote}: ${msg.rawPrompt}"
                                                } else {
                                                    "${msg.siteTitle.ifBlank { "Website" }} — ${strings.stepReady}"
                                                }
                                            } else {
                                                msg.content
                                            }
                                            Text(
                                                text = dynamicHeadline,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (msg.usesDatabase) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = strings.dbEnabledBadge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    if (hasWebsite) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                onClick = { fullscreenPreviewOpen = true },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Fullscreen,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Text(
                                                        text = strings.fullscreenPreview,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }

                                            Surface(
                                                onClick = { showCodeView = !showCodeView },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Text(strings.codeMode, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }

                                            Surface(
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(currentHtml.orEmpty()))
                                                    viewModel.showBanner(strings.copied)
                                                },
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Text(strings.copyCode, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Step-by-Step Build Progress Card
                    if (buildSteps.isNotEmpty()) {
                        item(key = "build_steps_card") {
                            WebsiteBuildStepsCard(steps = buildSteps)
                        }
                    }

                    // Live Published Link Card (Open in Safari / Copy Link)
                    if (publishedSiteUrl.isNotBlank()) {
                        item(key = "published_link_card") {
                            Surface(
                                color = Color(0xFF0E7A5F).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Public,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.publishedLinkReady,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    SelectionContainer {
                                        Text(
                                            text = publishedSiteUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        AppleTintedPillButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(publishedSiteUrl))
                                                viewModel.showBanner(strings.copied)
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(strings.copyLink, style = MaterialTheme.typography.labelMedium)
                                        }
                                        ApplePrimaryButton(
                                            onClick = { ShareUtils.openWebUrl(context, publishedSiteUrl) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(strings.openInSafari, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Inline Preview Card OR Code Drawer
                    if (hasWebsite && showCodeView) {
                        item(key = "inline_code_card") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(340.dp),
                                color = Color(0xFF0A0F1C),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                SelectionContainer {
                                    Text(
                                        text = currentHtml.orEmpty(),
                                        fontFamily = MonoFontFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = Color(0xFFE2E8F0),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .horizontalScroll(rememberScrollState())
                                            .padding(14.dp)
                                    )
                                }
                            }
                        }
                    } else if (hasWebsite && !isGenerating) {
                        item(key = "mini_preview_card") {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    HtmlLiveWebView(
                                        html = currentHtml.orEmpty(),
                                        siteId = publishedSiteId ?: "__draft__",
                                        zoomScale = 1.0f,
                                        onExecuteDb = { siteId, op, col, docId, payload ->
                                            viewModel.executeSiteDbOperation(siteId, op, col, docId, payload)
                                        }
                                    )
                                    Surface(
                                        onClick = { fullscreenPreviewOpen = true },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.75f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Fullscreen,
                                                contentDescription = strings.fullscreenPreview,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = strings.fullscreenPreview,
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium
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

        // Bottom Floating Pill Studio Prompt / Follow-up Edit Bar
        val canSubmit = promptInput.isNotBlank() && !isGenerating
        val isEditMode = websiteState is GenerationUiState.Success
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
                        if (promptInput.isEmpty()) {
                            Text(
                                text = if (isEditMode) strings.webEditHint else strings.webPromptHint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (isEditMode) "website_edit_input" else "website_prompt_input")
                        )
                    }

                    val dispatchWebsite: () -> Unit = {
                        val req = promptInput
                        promptInput = ""
                        viewModel.generateOrUpdateWebsite(
                            prompt = req,
                            isFollowUpEdit = isEditMode,
                            rateLimitMsg = strings.rateLimitMessage,
                            dailyLimitMsg = strings.dailyLimitReached,
                            changesLabel = strings.siteChangesNote,
                            readyLabel = strings.stepReady
                        )
                    }
                    Surface(
                        onClick = {
                            if (canSubmit) {
                                if (isSignedIn) {
                                    dispatchWebsite()
                                } else {
                                    onRequireSignIn(dispatchWebsite)
                                }
                            }
                        },
                        enabled = canSubmit || isGenerating,
                        shape = CircleShape,
                        color = if (canSubmit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag(if (isEditMode) "website_apply_edit_button" else "website_generate_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    contentDescription = if (isEditMode) strings.updateSite else strings.generateSite,
                                    tint = if (canSubmit) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // True Fullscreen Preview Overlay with Top Zoom Controls & X Close Button
    if (fullscreenPreviewOpen && currentHtml != null) {
        Dialog(
            onDismissRequest = { fullscreenPreviewOpen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left: Prominent X Close button back to Studio chat
                        Surface(
                            onClick = { fullscreenPreviewOpen = false },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("fullscreen_preview_close")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = strings.back,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        // Center: Zoom - / % / + and Mobile / Desktop Toggle
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.5f) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = strings.zoomOutLabel)
                            }
                            Text(
                                text = "${(zoomScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(2.0f) },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = strings.zoomInLabel)
                            }

                            Spacer(Modifier.width(4.dp))

                            Surface(
                                onClick = { mobileViewport = !mobileViewport },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (mobileViewport) Icons.Rounded.PhoneAndroid else Icons.Rounded.Laptop,
                                        contentDescription = if (mobileViewport) strings.mobileViewLabel else strings.desktopViewLabel,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (mobileViewport) strings.mobileViewLabel else strings.desktopViewLabel,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        // Right: Open Live Site or Publish shortcut
                        if (publishedSiteUrl.isNotBlank()) {
                            IconButton(
                                onClick = { ShareUtils.openWebUrl(context, publishedSiteUrl) },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.OpenInBrowser,
                                    contentDescription = strings.openInSafari,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val publishAction = {
                                        viewModel.publishCurrentWebsite(strings.publishedLinkReady)
                                    }
                                    if (isSignedIn) publishAction() else onRequireSignIn(publishAction)
                                },
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Public,
                                    contentDescription = strings.publishSite,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(if (mobileViewport) Color(0xFF0A0D14) else MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (mobileViewport) {
                                    Modifier
                                        .padding(vertical = 8.dp, horizontal = 8.dp)
                                        .widthIn(max = 430.dp)
                                } else {
                                    Modifier.fillMaxSize()
                                }
                            ),
                        shape = if (mobileViewport) RoundedCornerShape(18.dp) else RoundedCornerShape(0.dp),
                        border = if (mobileViewport) BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)) else null
                    ) {
                        HtmlLiveWebView(
                            html = currentHtml,
                            siteId = publishedSiteId ?: "__draft__",
                            zoomScale = zoomScale,
                            onExecuteDb = { siteId, op, col, docId, payload ->
                                viewModel.executeSiteDbOperation(siteId, op, col, docId, payload)
                            }
                        )
                    }
                }
            }
        }
    }

    // Export / Share / Portal Bottom Sheet
    if (showPublishSheet && currentHtml != null) {
        val portalUrl = billingSettings.effective().webPortalUrl
        ModalBottomSheet(
            onDismissRequest = { showPublishSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.publishTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    text = strings.publishSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ApplePrimaryButton(
                    onClick = {
                        showPublishSheet = false
                        val saveAction = { viewModel.saveWebsiteToLibrary(strings.savedToLibrary) }
                        if (isSignedIn) saveAction() else onRequireSignIn(saveAction)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.saveToLibrary, style = MaterialTheme.typography.labelLarge)
                }

                AppleGroupedSurface {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showPublishSheet = false
                                ShareUtils.openHtmlInExternalBrowser(context, currentHtml)
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.openInBrowser, style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showPublishSheet = false
                                ShareUtils.shareHtmlPackage(context, currentHtml, savedPrompt.ifBlank { "Rayanexo Site" })
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.shareHtmlFile, style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showPublishSheet = false
                                exportHtmlLauncher.launch("rayanexo-site.html")
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.exportHtml, style = MaterialTheme.typography.titleMedium)
                    }
                }

                AppleGroupedSurface {
                    Text(strings.apkWebSyncTitle, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = strings.apkWebSyncDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppleTintedPillButton(
                        onClick = { ShareUtils.openWebUrl(context, portalUrl) }
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.openWebPortal, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showSavedSitesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavedSitesSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${strings.savedSitesTitle} (${savedProjects.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (savedProjects.isEmpty()) {
                    Text(
                        text = strings.noSavedSites,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(savedProjects, key = { it.id }) { proj ->
                            val isSelected = proj.id == currentProjectId
                            Surface(
                                onClick = {
                                    showCodeView = false
                                    showSavedSitesSheet = false
                                    viewModel.loadWebsiteProject(proj)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = proj.title.ifBlank { "Website" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isSelected) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape
                                                ) {
                                                    Text(
                                                        text = strings.currentPlanBadge,
                                                        color = Color.White,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (proj.prompt.isNotBlank()) {
                                            Text(
                                                text = proj.prompt,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (proj.usesDatabase || !proj.publishedUrl.isNullOrBlank()) {
                                            Text(
                                                text = buildString {
                                                    if (proj.usesDatabase) append("Firebase DB")
                                                    if (proj.usesDatabase && !proj.publishedUrl.isNullOrBlank()) append(" • ")
                                                    if (!proj.publishedUrl.isNullOrBlank()) append("Published")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteWebsiteProject(proj.id) },
                                        modifier = Modifier.size(42.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = strings.delete,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun WebsiteBuildStepsCard(steps: List<WebsiteBuildStep>) {
    val strings = LocalStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            steps.forEachIndexed { idx, step ->
                val label = when (step.key) {
                    WebsiteStepKey.UNDERSTAND -> strings.stepUnderstand
                    WebsiteStepKey.DESIGN -> strings.stepDesign
                    WebsiteStepKey.BUILD -> strings.stepBuild
                    WebsiteStepKey.DB -> strings.stepDb
                    WebsiteStepKey.READY -> strings.stepReady
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    when (step.status) {
                        BuildStepStatus.DONE -> {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        BuildStepStatus.ACTIVE -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        BuildStepStatus.PENDING -> {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (step.status == BuildStepStatus.ACTIVE) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (step.status == BuildStepStatus.PENDING) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }
}

private fun preparePreviewHtml(rawHtml: String, siteId: String): String {
    val guardCss = "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"/>" +
        "<style>html,body{min-height:100%;max-width:100%;overflow-x:hidden;box-sizing:border-box;margin:0;}*,*::before,*::after{box-sizing:border-box;}</style>"
    val safeSiteJson = JSONObject.quote(siteId)
    val dbScript = """
        <script>(function(){
          try{
            window.localStorage.getItem("__rx_test");
          }catch(_){
            var mem={};
            var store={getItem:function(k){return Object.prototype.hasOwnProperty.call(mem,k)?mem[k]:null;},setItem:function(k,v){mem[String(k)]=String(v);},removeItem:function(k){delete mem[String(k)];},clear:function(){mem={};},key:function(i){return Object.keys(mem)[i]||null;},get length(){return Object.keys(mem).length;}};
            try{Object.defineProperty(window,"localStorage",{value:store,configurable:true});}catch(e){}
            try{Object.defineProperty(window,"sessionStorage",{value:store,configurable:true});}catch(e){}
          }
          window.addEventListener("DOMContentLoaded",function(){
            setTimeout(function(){
              try{
                if(document.body){
                  if(getComputedStyle(document.body).opacity==="0")document.body.style.opacity="1";
                  document.querySelectorAll("[data-aos],.reveal,.fade-in,section,main").forEach(function(el){
                    if(getComputedStyle(el).opacity==="0")el.style.opacity="1";
                  });
                }
              }catch(e){}
            },750);
          });
          var pending={};var seq=0;
          window.__rxDbResolve=function(reqId,res){
            var cb=pending[reqId];if(!cb)return;delete pending[reqId];
            if(res&&res.ok){cb.resolve(res.result);}else{cb.reject(new Error((res&&res.error)||"DB error"));}
          };
          function call(op,col,id,data){
            return new Promise(function(resolve,reject){
              var reqId="rx_"+(++seq)+"_"+Date.now();
              pending[reqId]={resolve:resolve,reject:reject};
              try{
                if(window.RayanexoNativeDb){
                  window.RayanexoNativeDb.request(reqId,$safeSiteJson,op,col||"items",id||"",JSON.stringify(data||{}));
                }else{
                  delete pending[reqId];resolve([]);
                }
              }catch(e){delete pending[reqId];reject(e);}
              setTimeout(function(){if(pending[reqId]){delete pending[reqId];reject(new Error("DB timeout"));}},10000);
            });
          }
          window.RayanexoDB={
            getAll:function(col){return call("getAll",col);},
            add:function(col,data){return call("add",col,"",data);},
            update:function(col,id,data){return call("update",col,id,data);},
            remove:function(col,id){return call("remove",col,id);}
          };
        })();</script>
    """.trimIndent()
    val injection = guardCss + dbScript
    val headMatch = Regex("<head[^>]*>", RegexOption.IGNORE_CASE).find(rawHtml)
    return if (headMatch != null) {
        rawHtml.replaceRange(headMatch.range, "${headMatch.value}\n$injection")
    } else {
        "<!DOCTYPE html><html><head>$injection</head><body>$rawHtml</body></html>"
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
private fun HtmlLiveWebView(
    html: String,
    siteId: String,
    zoomScale: Float,
    onExecuteDb: suspend (siteId: String, op: String, col: String, docId: String, payload: String) -> String
) {
    val scope = rememberCoroutineScope()
    val preparedHtml = remember(html, siteId) { preparePreviewHtml(html, siteId) }
    val currentZoom by androidx.compose.runtime.rememberUpdatedState(zoomScale)
    val currentDbHandler by androidx.compose.runtime.rememberUpdatedState(onExecuteDb)

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.WHITE)
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        view?.evaluateJavascript("document.documentElement.style.zoom='$currentZoom';", null)
                    }
                }
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.builtInZoomControls = true
                settings.displayZoomControls = false
                addJavascriptInterface(
                    RayanexoAndroidDbBridge(
                        scope = scope,
                        webView = this,
                        onExecute = { sId, op, col, dId, payload ->
                            currentDbHandler(sId, op, col, dId, payload)
                        }
                    ),
                    "RayanexoNativeDb"
                )
            }
        },
        update = { webView ->
            if (webView.tag != preparedHtml) {
                webView.tag = preparedHtml
                webView.loadDataWithBaseURL(
                    "https://gen-lang-client-0573799413.web.app/",
                    preparedHtml,
                    "text/html",
                    "UTF-8",
                    null
                )
            } else {
                webView.evaluateJavascript("document.documentElement.style.zoom='$currentZoom';", null)
            }
        }
    )
}
