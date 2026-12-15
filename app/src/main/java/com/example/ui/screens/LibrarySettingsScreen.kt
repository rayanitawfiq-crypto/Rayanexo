package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.LocalStrings
import com.example.data.model.AiModelOption
import com.example.data.model.ChatSession
import com.example.data.model.CreationKind
import com.example.data.model.SavedCreation
import com.example.ui.MainViewModel
import com.example.ui.StreamState
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.AppleSelectablePill
import com.example.ui.components.AppleTintedPillButton

import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.ApplePrimaryButton

@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    isSignedIn: Boolean,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onRequestSignIn: () -> Unit,
    onOpenWebsite: (SavedCreation) -> Unit,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val creationsState by viewModel.creationsState.collectAsStateWithLifecycle()
    val chatsState by viewModel.chatsState.collectAsStateWithLifecycle()

    var selectedFilter by rememberSaveable { mutableStateOf("all") }
    var htmlPendingExport by remember { mutableStateOf<String?>(null) }
    var imagePendingExport by remember { mutableStateOf<Bitmap?>(null) }
    var chatToRename by remember { mutableStateOf<ChatSession?>(null) }
    var renameText by remember { mutableStateOf("") }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val html = htmlPendingExport
        if (uri != null && html != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(html.toByteArray(Charsets.UTF_8))
            }
        }
        htmlPendingExport = null
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        val bmp = imagePendingExport
        if (uri != null && bmp != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        imagePendingExport = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Header with Drawer Button, Library Title, and Settings shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                Text(strings.libraryTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }

            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, modifier = Modifier.size(20.dp))
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "all" to strings.filterAll,
                "chats" to strings.filterChats,
                CreationKind.WEBSITE.wireValue to strings.filterWebsites,
                CreationKind.IMAGE.wireValue to strings.filterImages,
                CreationKind.VIDEO.wireValue to strings.filterVideos
            ).forEach { (key, label) ->
                AppleSelectablePill(
                    selected = selectedFilter == key,
                    label = label,
                    onClick = { selectedFilter = key }
                )
            }
        }

        val chats = (chatsState as? StreamState.Success)?.data ?: emptyList()
        val creations = (creationsState as? StreamState.Success)?.data ?: emptyList()

        val showChats = selectedFilter == "all" || selectedFilter == "chats"
        val filteredCreations = when (selectedFilter) {
            "chats" -> emptyList()
            "all" -> creations
            else -> creations.filter { it.kind == selectedFilter }
        }

        val isLoading = creationsState is StreamState.Loading && chatsState is StreamState.Loading

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if ((!showChats || chats.isEmpty()) && filteredCreations.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Icon(
                        Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (isSignedIn) strings.noLibraryItems else strings.signInPromptBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    if (!isSignedIn) {
                        ApplePrimaryButton(onClick = onRequestSignIn) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signInWithGoogle, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showChats && chats.isNotEmpty()) {
                    Text(
                        text = strings.filterChats,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    AppleGroupedSurface {
                        chats.forEachIndexed { idx, chat ->
                            SavedChatLibraryRow(
                                chat = chat,
                                onOpen = { onOpenChat(chat.id) },
                                onRename = {
                                    renameText = chat.title
                                    chatToRename = chat
                                },
                                onDelete = { viewModel.deleteChat(chat.id) }
                            )
                            if (idx < chats.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }

                if (filteredCreations.isNotEmpty()) {
                    if (showChats && chats.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                    }
                    filteredCreations.forEach { item ->
                        val decodedThumb = remember(item.thumbnailBase64) {
                            decodeBase64Bitmap(item.thumbnailBase64)
                        }
                        LibraryItemCard(
                            item = item,
                            thumbnail = decodedThumb,
                            onOpenWebsite = { onOpenWebsite(item) },
                            onExport = {
                                if (item.kind == CreationKind.WEBSITE.wireValue) {
                                    htmlPendingExport = item.content
                                    exportHtmlLauncher.launch("rayanexo-site.html")
                                } else if (decodedThumb != null) {
                                    imagePendingExport = decodedThumb
                                    exportPngLauncher.launch("rayanexo-image.png")
                                }
                            },
                            onDelete = { viewModel.deleteCreation(item.id) }
                        )
                    }
                }
            }
        }
    }

    chatToRename?.let { session ->
        AlertDialog(
            onDismissRequest = { chatToRename = null },
            title = { Text(strings.renameChat) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text(strings.chatTitleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameChat(session.id, renameText)
                    chatToRename = null
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { chatToRename = null }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SavedChatLibraryRow(
    chat: ChatSession,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onOpen)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.AutoMirrored.Rounded.Chat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = chat.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = chat.lastMessagePreview.ifBlank { AiModelOption.fromId(chat.modelName).displayName },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onRename) {
            Icon(Icons.Rounded.Edit, contentDescription = strings.renameChat, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = strings.deleteChat,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LibraryItemCard(
    item: SavedCreation,
    thumbnail: Bitmap?,
    onOpenWebsite: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    val kind = CreationKind.fromWire(item.kind)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        imageVector = when (kind) {
                            CreationKind.WEBSITE -> Icons.Rounded.Code
                            CreationKind.IMAGE -> Icons.Rounded.Image
                            CreationKind.VIDEO -> Icons.Rounded.Movie
                        },
                        contentDescription = kind.wireValue,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = strings.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (thumbnail != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    if (kind == CreationKind.VIDEO) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            shape = CircleShape,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Movie,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = item.duration ?: "720p",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = item.prompt,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (kind == CreationKind.WEBSITE) {
                    AppleTintedPillButton(onClick = onOpenWebsite) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.openInTab, style = MaterialTheme.typography.labelLarge)
                    }
                    AppleTintedPillButton(onClick = onExport) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.exportHtml, style = MaterialTheme.typography.labelLarge)
                    }
                } else if (thumbnail != null) {
                    AppleTintedPillButton(onClick = onExport) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.downloadPng, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private fun decodeBase64Bitmap(b64: String?): Bitmap? {
    if (b64.isNullOrBlank()) return null
    return try {
        val bytes = Base64.decode(b64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}
