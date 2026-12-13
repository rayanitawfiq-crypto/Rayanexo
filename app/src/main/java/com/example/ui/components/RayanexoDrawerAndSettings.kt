package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppThemeMode
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.data.model.AiModelOption
import com.example.data.model.ChatSession
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.chatLimitForPlan
import com.example.data.model.imageLimitForPlan
import com.example.data.model.videoLimitForPlan
import com.example.ui.auth.onEmailAuthSubmit
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.onOAuthProviderSignInClicked
import com.example.ui.auth.sendEmailPasswordReset
import com.example.ui.auth.signOutUser

enum class WorkspaceSection {
    ASK,
    IMAGES,
    VIDEOS,
    WEBSITE,
    LIBRARY,
    UPGRADE,
    ADMIN
}

@Composable
fun RayanexoDrawerContent(
    currentSection: WorkspaceSection,
    selectedChatId: String?,
    chats: List<ChatSession>,
    userProfile: UserProfile?,
    isSignedIn: Boolean,
    isAdmin: Boolean,
    onCloseDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSection: (WorkspaceSection) -> Unit,
    onSelectChat: (String) -> Unit,
    onRenameChat: (String, String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onOpenSettings: (initialTab: String?) -> Unit,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var chatToRename by remember { mutableStateOf<ChatSession?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filteredChats = remember(chats, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) chats else chats.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.lastMessagePreview.contains(q, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // Top Header: Brand + Search & Close pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.brandName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { showSearch = !showSearch },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_search_toggle")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = strings.searchChatsHint, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("drawer_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }

        AnimatedVisibility(visible = showSearch) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchChatsHint) },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("drawer_search_input")
            )
        }

        Spacer(Modifier.height(14.dp))

        DrawerActionRow(
            icon = Icons.Rounded.EditNote,
            label = strings.newChat,
            selected = currentSection == WorkspaceSection.ASK && selectedChatId == null,
            onClick = {
                onNewChat()
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_new_chat")
        )
        DrawerActionRow(
            icon = Icons.Rounded.GridView,
            label = strings.tabLibrary,
            selected = currentSection == WorkspaceSection.LIBRARY,
            onClick = {
                onSelectSection(WorkspaceSection.LIBRARY)
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_library")
        )
        DrawerActionRow(
            icon = Icons.Rounded.Image,
            label = strings.tabImage,
            selected = currentSection == WorkspaceSection.IMAGES,
            onClick = {
                onSelectSection(WorkspaceSection.IMAGES)
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_images")
        )
        DrawerActionRow(
            icon = Icons.Rounded.Movie,
            label = strings.tabVideo,
            selected = currentSection == WorkspaceSection.VIDEOS,
            onClick = {
                onSelectSection(WorkspaceSection.VIDEOS)
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_videos")
        )
        DrawerActionRow(
            icon = Icons.Rounded.Code,
            label = strings.tabWeb,
            selected = currentSection == WorkspaceSection.WEBSITE,
            onClick = {
                onSelectSection(WorkspaceSection.WEBSITE)
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_website")
        )
        DrawerActionRow(
            icon = Icons.Rounded.WorkspacePremium,
            label = strings.upgradePageTitle,
            selected = currentSection == WorkspaceSection.UPGRADE,
            onClick = {
                onSelectSection(WorkspaceSection.UPGRADE)
                onCloseDrawer()
            },
            modifier = Modifier.testTag("drawer_upgrade_page")
        )
        if (isAdmin) {
            DrawerActionRow(
                icon = Icons.Rounded.AdminPanelSettings,
                label = strings.adminPanelTitle,
                selected = currentSection == WorkspaceSection.ADMIN,
                onClick = {
                    onSelectSection(WorkspaceSection.ADMIN)
                    onCloseDrawer()
                },
                modifier = Modifier.testTag("drawer_admin_panel")
            )
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(Modifier.height(12.dp))

        Text(
            text = strings.allChatsLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(filteredChats, key = { it.id }) { session ->
                val isSelected = currentSection == WorkspaceSection.ASK && session.id == selectedChatId
                var showItemMenu by remember { mutableStateOf(false) }

                Surface(
                    onClick = {
                        onSelectChat(session.id)
                        onCloseDrawer()
                    },
                    shape = CircleShape,
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box {
                            IconButton(
                                onClick = { showItemMenu = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.MoreHoriz,
                                    contentDescription = strings.renameChat,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showItemMenu,
                                onDismissRequest = { showItemMenu = false }
                            ) {
                                DropdownMenuItem(
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                    text = { Text(strings.renameChat) },
                                    onClick = {
                                        showItemMenu = false
                                        renameText = session.title
                                        chatToRename = session
                                    }
                                )
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    text = { Text(strings.deleteChat, color = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showItemMenu = false
                                        onDeleteChat(session.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
        Spacer(Modifier.height(10.dp))

        // Bottom User + Upgrade + Settings row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        if (isSignedIn) onOpenSettings("account") else {
                            onCloseDrawer()
                            onRequestSignIn()
                        }
                    }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isSignedIn && !userProfile?.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userProfile?.photoUrl,
                        contentDescription = userProfile?.name ?: "Profile",
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Text(
                    text = if (isSignedIn) {
                        userProfile?.name?.ifBlank { "Creator" } ?: "Creator"
                    } else {
                        strings.guestUserLabel
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isSignedIn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                onClick = {
                    onCloseDrawer()
                    onSelectSection(WorkspaceSection.UPGRADE)
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("drawer_upgrade_button")
            ) {
                Text(
                    text = strings.upgradeBadge,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            IconButton(
                onClick = { onOpenSettings(null) },
                modifier = Modifier
                    .size(42.dp)
                    .testTag("drawer_settings_button")
            ) {
                Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle)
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
                    onRenameChat(session.id, renameText)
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
private fun DrawerActionRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsModalSheet(
    userProfile: UserProfile?,
    isSignedIn: Boolean,
    isAdmin: Boolean,
    language: AppLanguage,
    themeMode: AppThemeMode,
    selectedModel: AiModelOption,
    initialExpandedSection: String?,
    onDismiss: () -> Unit,
    onRequestSignIn: () -> Unit,
    onOpenUpgradePage: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (AppThemeMode) -> Unit,
    onModelChange: (AiModelOption) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var expandedSection by remember(initialExpandedSection) { mutableStateOf(initialExpandedSection) }

    val activePlan = SubscriptionPlan.fromWire(userProfile?.plan)
    val activePlanLabel = when (activePlan) {
        SubscriptionPlan.FREE -> strings.freePlanTitle
        SubscriptionPlan.STARTER -> strings.starterPlanTitle
        SubscriptionPlan.PRO -> strings.proPlanTitle
        SubscriptionPlan.ULTRA -> strings.ultraPlanTitle
        SubscriptionPlan.BUSINESS -> strings.businessPlanTitle
    }
    val chatLimit = chatLimitForPlan(userProfile?.plan)
    val imageLimit = imageLimitForPlan(userProfile?.plan)
    val videoLimit = videoLimitForPlan(userProfile?.plan)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline)
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center)
                )
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(40.dp)
                        .testTag("settings_close_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.cancel, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Text(
                text = strings.accountSection,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            AppleGroupedSurface {
                SettingsRowItem(
                    icon = Icons.Rounded.Person,
                    title = strings.manageAccount,
                    subtitle = if (isSignedIn) userProfile?.email?.takeIf { it.isNotBlank() } else strings.guestUserLabel,
                    onClick = {
                        expandedSection = if (expandedSection == "account") null else "account"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "account") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp, top = 6.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isSignedIn) {
                            Text(
                                text = userProfile?.name?.ifBlank { "Creator" } ?: "Creator",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = userProfile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            AppleTintedPillButton(
                                onClick = {
                                    onDismiss()
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                },
                                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("settings_sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.signOut, style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Text(
                                text = strings.signInPromptBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ApplePrimaryButton(
                                onClick = {
                                    onDismiss()
                                    onRequestSignIn()
                                },
                                modifier = Modifier.testTag("settings_sign_in_button")
                            ) {
                                Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.signInPromptTitle, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                SettingsRowItem(
                    icon = Icons.Rounded.WorkspacePremium,
                    title = strings.upgradeToPro,
                    subtitle = activePlanLabel,
                    onClick = {
                        onDismiss()
                        onOpenUpgradePage()
                    }
                )

                if (isAdmin) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    SettingsRowItem(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = strings.adminPanelTitle,
                        subtitle = strings.adminOrdersTab,
                        onClick = {
                            onDismiss()
                            onOpenAdminPanel()
                        }
                    )
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                SettingsRowItem(
                    icon = Icons.Rounded.Schedule,
                    title = strings.usageLimits,
                    subtitle = "${(chatLimit - (userProfile?.chatUsedToday ?: 0L)).coerceAtLeast(0)}/${chatLimit} • ${(videoLimit - (userProfile?.videoUsedToday ?: 0L)).coerceAtLeast(0)}/${videoLimit}",
                    onClick = {
                        expandedSection = if (expandedSection == "limits") null else "limits"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "limits") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CreditMeterRow(strings.chatCreditsLabel, userProfile?.chatUsedToday ?: 0L, chatLimit)
                        CreditMeterRow(strings.imageCreditsLabel, userProfile?.imageUsedToday ?: 0L, imageLimit)
                        CreditMeterRow(strings.videoCreditsLabel, userProfile?.videoUsedToday ?: 0L, videoLimit)
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                SettingsRowItem(
                    icon = Icons.Rounded.OpenInBrowser,
                    title = strings.apkWebSyncTitle,
                    subtitle = strings.brandDomain,
                    onClick = {
                        expandedSection = if (expandedSection == "sync") null else "sync"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "sync") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 36.dp, top = 4.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.apkWebSyncDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppleTintedPillButton(
                            onClick = { ShareUtils.openWebUrl(context, com.example.data.model.DEFAULT_WEB_PORTAL_URL) }
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.openWebPortal, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Text(
                text = strings.preferencesSection,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )

            AppleGroupedSurface {
                SettingsRowItem(
                    icon = Icons.Rounded.Language,
                    title = strings.languageSetting,
                    subtitle = language.nativeLabel,
                    onClick = {
                        expandedSection = if (expandedSection == "lang") null else "lang"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "lang") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            AppleSelectablePill(
                                selected = language == lang,
                                label = lang.nativeLabel,
                                onClick = { onLanguageChange(lang) },
                                modifier = Modifier.testTag("settings_lang_${lang.code}")
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                val themeLabel = when (themeMode) {
                    AppThemeMode.DARK -> strings.themeDark
                    AppThemeMode.LIGHT -> strings.themeLight
                    AppThemeMode.SYSTEM -> strings.themeSystem
                }
                SettingsRowItem(
                    icon = Icons.Rounded.DarkMode,
                    title = strings.themeSetting,
                    subtitle = themeLabel,
                    onClick = {
                        expandedSection = if (expandedSection == "theme") null else "theme"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "theme") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            AppThemeMode.DARK to strings.themeDark,
                            AppThemeMode.LIGHT to strings.themeLight,
                            AppThemeMode.SYSTEM to strings.themeSystem
                        ).forEach { (mode, label) ->
                            AppleSelectablePill(
                                selected = themeMode == mode,
                                label = label,
                                onClick = { onThemeChange(mode) },
                                modifier = Modifier.testTag("settings_theme_${mode.code}")
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

                SettingsRowItem(
                    icon = Icons.Rounded.Tune,
                    title = strings.defaultChatMode,
                    subtitle = selectedModel.displayName,
                    onClick = {
                        expandedSection = if (expandedSection == "mode") null else "mode"
                    }
                )
                AnimatedVisibility(visible = expandedSection == "mode") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AiModelOption.entries.forEach { opt ->
                            AppleSelectablePill(
                                selected = selectedModel == opt,
                                label = opt.displayName,
                                onClick = { onModelChange(opt) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun CreditMeterRow(
    label: String,
    used: Long,
    limit: Long
) {
    val ratio = (used.toFloat() / limit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "$used / $limit",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignInPromptSheet(
    onDismiss: () -> Unit,
    onSignedIn: () -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var showEmailForm by rememberSaveable { mutableStateOf(false) }
    var isCreateAccount by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var showPassword by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline)
            )

            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_rayanexo_logo_1797075310456),
                    contentDescription = strings.brandName,
                    modifier = Modifier.size(52.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = strings.signInPromptTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = strings.signInPromptBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!authError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authError.orEmpty(),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!infoMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = infoMessage.orEmpty(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // 1. Google Sign-In
            ApplePrimaryButton(
                onClick = {
                    authError = null
                    infoMessage = null
                    isSigningIn = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isSigningIn = false
                            onSignedIn()
                        },
                        onAuthError = { err ->
                            isSigningIn = false
                            authError = err
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isSigningIn = false
                        }
                    )
                },
                isLoading = isSigningIn,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_google_sign_in_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSigningIn) strings.signingIn else strings.signInWithGoogle,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            // 2. GitHub & Easy Free OAuth Providers (GitHub, Microsoft, Yahoo)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OAuthChipButton(
                    label = "GitHub",
                    enabled = !isSigningIn,
                    onClick = {
                        authError = null
                        infoMessage = null
                        isSigningIn = true
                        onOAuthProviderSignInClicked(
                            providerId = "github.com",
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                onSignedIn()
                            },
                            onAuthError = { err ->
                                isSigningIn = false
                                authError = err
                            },
                            onAuthCancelled = { isSigningIn = false }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_github_sign_in_button")
                )
                OAuthChipButton(
                    label = "Microsoft",
                    enabled = !isSigningIn,
                    onClick = {
                        authError = null
                        infoMessage = null
                        isSigningIn = true
                        onOAuthProviderSignInClicked(
                            providerId = "microsoft.com",
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                onSignedIn()
                            },
                            onAuthError = { err ->
                                isSigningIn = false
                                authError = err
                            },
                            onAuthCancelled = { isSigningIn = false }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_microsoft_sign_in_button")
                )
                OAuthChipButton(
                    label = "Yahoo",
                    enabled = !isSigningIn,
                    onClick = {
                        authError = null
                        infoMessage = null
                        isSigningIn = true
                        onOAuthProviderSignInClicked(
                            providerId = "yahoo.com",
                            context = context,
                            scope = scope,
                            onAuthSuccess = {
                                isSigningIn = false
                                onSignedIn()
                            },
                            onAuthError = { err ->
                                isSigningIn = false
                                authError = err
                            },
                            onAuthCancelled = { isSigningIn = false }
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_yahoo_sign_in_button")
                )
            }

            // Divider + Email & Password Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                Text(
                    text = strings.orDivider,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(modifier = Modifier.weight(1f), thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            }

            AppleTintedPillButton(
                onClick = { showEmailForm = !showEmailForm },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_toggle_email_form")
            ) {
                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.useEmailPassword, style = MaterialTheme.typography.labelLarge)
            }

            // 3. Email & Password Form
            AnimatedVisibility(visible = showEmailForm) {
                AppleGroupedSurface {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppleSelectablePill(
                            selected = !isCreateAccount,
                            label = strings.signInButton,
                            onClick = {
                                isCreateAccount = false
                                authError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                        AppleSelectablePill(
                            selected = isCreateAccount,
                            label = strings.createAccountButton,
                            onClick = {
                                isCreateAccount = true
                                authError = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isCreateAccount) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(strings.fullName) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(strings.emailAddress) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_auth_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(strings.password) },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = strings.password
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_auth_input")
                    )

                    if (!isCreateAccount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    authError = null
                                    infoMessage = null
                                    sendEmailPasswordReset(email = email, scope = scope) { res ->
                                        if (res.isSuccess) {
                                            infoMessage = strings.resetEmailSent
                                        } else {
                                            authError = res.exceptionOrNull()?.localizedMessage ?: "Failed to send reset link"
                                        }
                                    }
                                }
                            ) {
                                Text(strings.forgotPassword, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    ApplePrimaryButton(
                        onClick = {
                            authError = null
                            infoMessage = null
                            isSigningIn = true
                            onEmailAuthSubmit(
                                email = email,
                                password = password,
                                displayName = displayName,
                                isCreateAccount = isCreateAccount,
                                scope = scope,
                                onAuthSuccess = {
                                    isSigningIn = false
                                    onSignedIn()
                                },
                                onAuthError = { err ->
                                    isSigningIn = false
                                    authError = err
                                }
                            )
                        },
                        isLoading = isSigningIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_auth_submit_button")
                    ) {
                        Text(
                            text = if (isCreateAccount) strings.createAccountButton else strings.signInButton,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("sign_in_later_button")
            ) {
                Text(
                    text = strings.signInLater,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun OAuthChipButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

