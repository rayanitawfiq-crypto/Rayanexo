package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BillingImageUtils
import com.example.core.LocalStrings
import com.example.data.model.BillingSettings
import com.example.data.model.PaymentMethodConfig
import com.example.data.model.PaymentOrder
import com.example.ui.MainViewModel
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleSelectablePill
import com.example.ui.components.AppleTintedPillButton

@Composable
fun AdminPanelScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val adminOrders by viewModel.adminPaymentOrders.collectAsStateWithLifecycle()
    val paymentConfigs by viewModel.paymentConfigs.collectAsStateWithLifecycle()
    val billingSettings by viewModel.billingSettings.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableStateOf("orders") }
    var orderFilter by rememberSaveable { mutableStateOf("pending") }
    var previewScreenshot by remember { mutableStateOf<Bitmap?>(null) }

    val filteredOrders = remember(adminOrders, orderFilter) {
        if (orderFilter == "all") adminOrders else adminOrders.filter { it.status == orderFilter }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onBack,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("admin_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, modifier = Modifier.size(20.dp))
                }
            }
            Icon(
                Icons.Rounded.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.adminPanelTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Main Section Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val pendingCount = adminOrders.count { it.status == "pending" }
            AppleSelectablePill(
                selected = activeTab == "orders",
                label = "${strings.adminOrdersTab} ($pendingCount)",
                onClick = { activeTab = "orders" },
                modifier = Modifier.testTag("admin_tab_orders")
            )
            AppleSelectablePill(
                selected = activeTab == "config",
                label = strings.adminConfigTab,
                onClick = { activeTab = "config" },
                modifier = Modifier.testTag("admin_tab_config")
            )
        }

        if (activeTab == "orders") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "pending" to strings.statusPending,
                    "approved" to strings.statusApproved,
                    "rejected" to strings.statusRejected,
                    "all" to strings.filterAll
                ).forEach { (key, label) ->
                    AppleSelectablePill(
                        selected = orderFilter == key,
                        label = label,
                        onClick = { orderFilter = key }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filteredOrders.isEmpty()) {
                    item(key = "empty_orders") {
                        AppleGroupedSurface {
                            Text(
                                text = strings.noOrdersYet,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filteredOrders, key = { it.id }) { order ->
                        AdminOrderCard(
                            order = order,
                            onInspectScreenshot = { bmp -> previewScreenshot = bmp },
                            onApprove = { note ->
                                viewModel.approvePaymentOrder(
                                    order = order,
                                    adminNote = note,
                                    successMsg = strings.orderApprovedMsg
                                )
                            },
                            onReject = { note ->
                                viewModel.rejectPaymentOrder(
                                    orderId = order.id,
                                    adminNote = note,
                                    successMsg = strings.orderRejectedMsg
                                )
                            }
                        )
                    }
                }
            }
        } else {
            AdminConfigTab(
                billingSettings = billingSettings,
                paymentConfigs = paymentConfigs,
                onSaveSettings = { updated ->
                    viewModel.saveBillingSettings(updated, strings.savedSuccess)
                },
                onSavePaymentMethod = { updated ->
                    viewModel.savePaymentMethodConfig(updated, strings.savedSuccess)
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally)
            )
        }
    }

    previewScreenshot?.let { bmp ->
        Dialog(onDismissRequest = { previewScreenshot = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = strings.viewScreenshot,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(420.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Spacer(Modifier.height(10.dp))
                    AppleTintedPillButton(
                        onClick = { previewScreenshot = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.cancel)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: PaymentOrder,
    onInspectScreenshot: (Bitmap) -> Unit,
    onApprove: (String) -> Unit,
    onReject: (String) -> Unit
) {
    val strings = LocalStrings.current
    var adminNote by rememberSaveable(order.id) { mutableStateOf(order.adminNote.orEmpty()) }
    val screenshotBmp = remember(order.screenshotBase64) {
        BillingImageUtils.decodeBase64ToBitmap(order.screenshotBase64)
    }

    val (statusLabel, badgeColor) = when (order.status) {
        "approved" -> strings.statusApproved to Color(0xFF16A34A)
        "rejected" -> strings.statusRejected to MaterialTheme.colorScheme.error
        else -> strings.statusPending to Color(0xFFD97706)
    }

    AppleGroupedSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = order.userName.ifBlank { "User" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = order.userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = badgeColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Text(
            text = "${order.planId.uppercase()}  •  $${order.amountUsd} USD  •  ${BillingImageUtils.formatIqd(order.amountIqd)} ${strings.iqdCurrency}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = order.paymentMethodName,
            style = MaterialTheme.typography.bodyMedium
        )
        if (order.transferNote.isNotBlank()) {
            Text(
                text = order.transferNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (screenshotBmp != null) {
            Image(
                bitmap = screenshotBmp.asImageBitmap(),
                contentDescription = strings.viewScreenshot,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onInspectScreenshot(screenshotBmp) },
                contentScale = ContentScale.Crop
            )
            Text(
                text = strings.viewScreenshot,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (order.status == "pending") {
            OutlinedTextField(
                value = adminNote,
                onValueChange = { adminNote = it },
                label = { Text(strings.transferNoteHint) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AppleTintedPillButton(
                    onClick = { onReject(adminNote) },
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_reject_${order.id}")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.rejectOrder, style = MaterialTheme.typography.labelLarge)
                }
                ApplePrimaryButton(
                    onClick = { onApprove(adminNote) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_${order.id}")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.approveOrder, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AdminConfigTab(
    billingSettings: BillingSettings,
    paymentConfigs: List<PaymentMethodConfig>,
    onSaveSettings: (BillingSettings) -> Unit,
    onSavePaymentMethod: (PaymentMethodConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val eff = remember(billingSettings) { billingSettings.effective() }

    var iqdPerUsdText by rememberSaveable { mutableStateOf(eff.iqdPerUsd.toString()) }
    var starterPriceText by rememberSaveable { mutableStateOf((eff.starterPriceUsd ?: 20L).toString()) }
    var proPriceText by rememberSaveable { mutableStateOf(eff.proPriceUsd.toString()) }
    var ultraPriceText by rememberSaveable { mutableStateOf(eff.ultraPriceUsd.toString()) }
    var businessPriceText by rememberSaveable { mutableStateOf((eff.businessPriceUsd ?: 200L).toString()) }
    var telegramUrl by rememberSaveable { mutableStateOf(eff.telegramUrl) }
    var whatsappUrl by rememberSaveable { mutableStateOf(eff.whatsappUrl) }
    var webPortalUrl by rememberSaveable { mutableStateOf(eff.webPortalUrl) }

    LaunchedEffect(billingSettings) {
        val next = billingSettings.effective()
        iqdPerUsdText = next.iqdPerUsd.toString()
        starterPriceText = (next.starterPriceUsd ?: 20L).toString()
        proPriceText = next.proPriceUsd.toString()
        ultraPriceText = next.ultraPriceUsd.toString()
        businessPriceText = (next.businessPriceUsd ?: 200L).toString()
        telegramUrl = next.telegramUrl
        whatsappUrl = next.whatsappUrl
        webPortalUrl = next.webPortalUrl
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "billing_settings_editor") {
            AppleGroupedSurface {
                Text(
                    text = strings.adminConfigTab,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = iqdPerUsdText,
                    onValueChange = { iqdPerUsdText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(strings.iqdRateLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = starterPriceText,
                        onValueChange = { starterPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.starterPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proPriceText,
                        onValueChange = { proPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.proPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = ultraPriceText,
                        onValueChange = { ultraPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.ultraPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = businessPriceText,
                        onValueChange = { businessPriceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.businessPriceLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = telegramUrl,
                    onValueChange = { telegramUrl = it },
                    label = { Text(strings.chatTelegram) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = whatsappUrl,
                    onValueChange = { whatsappUrl = it },
                    label = { Text(strings.chatWhatsapp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = webPortalUrl,
                    onValueChange = { webPortalUrl = it },
                    label = { Text(strings.webPortalUrlLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                ApplePrimaryButton(
                    onClick = {
                        onSaveSettings(
                            BillingSettings(
                                iqdPerUsd = iqdPerUsdText.toLongOrNull()?.coerceAtLeast(100L) ?: 1690L,
                                starterPriceUsd = starterPriceText.toLongOrNull()?.coerceAtLeast(1L) ?: 20L,
                                proPriceUsd = proPriceText.toLongOrNull()?.coerceAtLeast(1L) ?: 45L,
                                ultraPriceUsd = ultraPriceText.toLongOrNull()?.coerceAtLeast(1L) ?: 99L,
                                businessPriceUsd = businessPriceText.toLongOrNull()?.coerceAtLeast(1L) ?: 200L,
                                telegramUrl = telegramUrl.trim(),
                                whatsappUrl = whatsappUrl.trim(),
                                webPortalUrl = webPortalUrl.trim()
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_billing_settings")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.saveSettings, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        items(paymentConfigs, key = { it.methodId.ifBlank { it.id } }) { config ->
            PaymentMethodAdminCard(
                config = config,
                onSave = onSavePaymentMethod
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PaymentMethodAdminCard(
    config: PaymentMethodConfig,
    onSave: (PaymentMethodConfig) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val id = config.methodId.ifBlank { config.id }

    var displayName by rememberSaveable(id) { mutableStateOf(config.displayName) }
    var accountName by rememberSaveable(id) { mutableStateOf(config.accountName) }
    var accountNumber by rememberSaveable(id) { mutableStateOf(config.accountNumber) }
    var instructions by rememberSaveable(id) { mutableStateOf(config.instructions) }
    var enabled by rememberSaveable(id) { mutableStateOf(config.enabled) }
    var iconB64 by remember(id, config.iconBase64) { mutableStateOf(config.iconBase64) }
    var qrB64 by remember(id, config.qrCodeBase64) { mutableStateOf(config.qrCodeBase64) }

    LaunchedEffect(config) {
        displayName = config.displayName
        accountName = config.accountName
        accountNumber = config.accountNumber
        instructions = config.instructions
        enabled = config.enabled
    }

    val iconPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            BillingImageUtils.compressUriToBase64(context, uri, maxDimension = 256, maxBase64Length = 120_000)?.let {
                iconB64 = it
            }
        }
    }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            BillingImageUtils.compressUriToBase64(context, uri, maxDimension = 512, maxBase64Length = 220_000)?.let {
                qrB64 = it
            }
        }
    }

    val iconBmp = remember(iconB64) { BillingImageUtils.decodeBase64ToBitmap(iconB64) }
    val qrBmp = remember(qrB64) { BillingImageUtils.decodeBase64ToBitmap(qrB64) }

    AppleGroupedSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (iconBmp != null) {
                    Image(
                        bitmap = iconBmp.asImageBitmap(),
                        contentDescription = displayName,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = displayName.ifBlank { id.uppercase() },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(strings.enabledLabel, style = MaterialTheme.typography.labelLarge)
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text(strings.fullName) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = accountName,
            onValueChange = { accountName = it },
            label = { Text(strings.accountHolderLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = accountNumber,
            onValueChange = { accountNumber = it },
            label = { Text(strings.accountNumberLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = instructions,
            onValueChange = { instructions = it },
            label = { Text(strings.instructionsLabel) },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppleTintedPillButton(
                onClick = {
                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.uploadIcon, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            AppleTintedPillButton(
                onClick = {
                    qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.uploadQr, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }

        if (qrBmp != null) {
            Image(
                bitmap = qrBmp.asImageBitmap(),
                contentDescription = strings.qrCodeLabel,
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )
        }

        ApplePrimaryButton(
            onClick = {
                onSave(
                    config.copy(
                        id = id,
                        methodId = id,
                        displayName = displayName.trim(),
                        accountName = accountName.trim(),
                        accountNumber = accountNumber.trim(),
                        instructions = instructions.trim(),
                        iconBase64 = iconB64,
                        qrCodeBase64 = qrB64,
                        enabled = enabled
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_save_method_$id")
        ) {
            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.saveMethod, style = MaterialTheme.typography.labelLarge)
        }
    }
}
