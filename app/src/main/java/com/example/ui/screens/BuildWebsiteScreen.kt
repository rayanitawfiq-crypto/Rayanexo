package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.ui.GenerationUiState
import com.example.ui.MainViewModel
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleTintedPillButton
import com.example.ui.theme.MonoFontFamily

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

    var promptInput by rememberSaveable(savedPrompt) { mutableStateOf(if (websiteState is GenerationUiState.Success) "" else savedPrompt) }
    var showCodeView by rememberSaveable { mutableStateOf(false) }
    var mobileViewport by rememberSaveable { mutableStateOf(true) }
    var showPublishSheet by rememberSaveable { mutableStateOf(false) }

    val currentHtml = when (val st = websiteState) {
        is GenerationUiState.Success -> st.data
        is GenerationUiState.Streaming -> st.partialText
        else -> null
    }
    val hasWebsite = !currentHtml.isNullOrBlank()
    val isGenerating = websiteState is GenerationUiState.Loading || websiteState is GenerationUiState.Streaming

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
        // Dedicated Website Studio Header with Drawer Button, Title, and Publish CTA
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
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }
                if (hasWebsite) {
                    Surface(
                        onClick = { showPublishSheet = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("website_publish_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Public,
                                contentDescription = strings.publishSite,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.publishSite,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Toolbar: Preview / Code Switcher + Viewport + Copy + New Site
        if (hasWebsite) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf(
                            false to (Icons.Rounded.Visibility to strings.previewMode),
                            true to (Icons.Rounded.Code to strings.codeMode)
                        ).forEach { (isCode, pair) ->
                            val selected = showCodeView == isCode
                            Surface(
                                onClick = { showCodeView = isCode },
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(pair.first, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(pair.second, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!showCodeView) {
                        IconButton(onClick = { mobileViewport = !mobileViewport }) {
                            Icon(
                                imageVector = if (mobileViewport) Icons.Rounded.PhoneAndroid else Icons.Rounded.Laptop,
                                contentDescription = "Viewport"
                            )
                        }
                    }
                    IconButton(onClick = { clipboard.setText(AnnotatedString(currentHtml.orEmpty())) }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.copyCode)
                    }
                    IconButton(onClick = {
                        val createStarter: () -> Unit = {
                            promptInput = ""
                            viewModel.generateOrUpdateWebsite(
                                prompt = "Create a sleek modern startup landing page with hero, features, and pricing",
                                isFollowUpEdit = false,
                                rateLimitMsg = strings.rateLimitMessage,
                                dailyLimitMsg = strings.dailyLimitReached
                            )
                        }
                        if (isSignedIn) createStarter() else onRequireSignIn(createStarter)
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.newChat)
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

        // Dedicated Preview / Code Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!hasWebsite) {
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
                        "Personal developer portfolio with projects grid and contact modal"
                    )
                    AppleGroupedSurface(modifier = Modifier.widthIn(max = 520.dp)) {
                        templates.forEachIndexed { idx, tpl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { promptInput = tpl }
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
                                Text(tpl, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (idx < templates.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
            } else if (showCodeView) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0A0F1C),
                    shape = RoundedCornerShape(22.dp),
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
            } else {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (mobileViewport) Modifier.widthIn(max = 420.dp) else Modifier.fillMaxWidth()),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    HtmlLiveWebView(html = currentHtml.orEmpty())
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
                            dailyLimitMsg = strings.dailyLimitReached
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

    // Publish & Connect Modal Sheet
    if (showPublishSheet && currentHtml != null) {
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
                        onClick = { ShareUtils.openWebUrl(context, "https://${strings.brandDomain}") }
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
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HtmlLiveWebView(html: String) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                webViewClient = WebViewClient()
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
            }
        },
        update = { webView ->
            webView.loadDataWithBaseURL(
                "https://rayanexo.com/",
                html,
                "text/html",
                "UTF-8",
                null
            )
        }
    )
}
