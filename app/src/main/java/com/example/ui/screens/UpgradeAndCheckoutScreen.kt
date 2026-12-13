package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BillingImageUtils
import com.example.core.LocalStrings
import com.example.core.ShareUtils
import com.example.data.model.BillingSettings
import com.example.data.model.PaymentMethodConfig
import com.example.data.model.PaymentMethodId
import com.example.data.model.PaymentOrder
import com.example.data.model.SubscriptionPlan
import com.example.ui.MainViewModel
import com.example.ui.components.AppleGroupedSurface
import com.example.ui.components.ApplePrimaryButton
import com.example.ui.components.AppleTintedPillButton

@Composable
fun UpgradeAndCheckoutScreen(
    viewModel: MainViewModel,
    isSignedIn: Boolean,
    onBack: () -> Unit,
    onRequireSignIn: (afterSignIn: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val context = LocalContext.current

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val paymentConfigs by viewModel.paymentConfigs.collectAsStateWithLifecycle()
    val billingSettings by viewModel.billingSettings.collectAsStateWithLifecycle()
    val userOrders by viewModel.userPaymentOrders.collectAsStateWithLifecycle()
    val isSubmittingOrder by viewModel.isSubmittingOrder.collectAsStateWithLifecycle()

    val effBilling = remember(billingSettings) { billingSettings.effective() }
    val currentPlan = SubscriptionPlan.fromWire(userProfile?.plan)
    var planPendingCheckout by rememberSaveable { mutableStateOf<String?>(null) }

    val enabledMethods = remember(paymentConfigs) {
        paymentConfigs.filter { it.enabled }.ifEmpty { paymentConfigs }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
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
                        .testTag("upgrade_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back, modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = strings.upgradePageTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = when (currentPlan) {
                        SubscriptionPlan.FREE -> strings.freePlanTitle
                        SubscriptionPlan.STARTER -> strings.starterPlanTitle
                        SubscriptionPlan.PRO -> strings.proPlanTitle
                        SubscriptionPlan.ULTRA -> strings.ultraPlanTitle
                        SubscriptionPlan.BUSINESS -> strings.businessPlanTitle
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Exchange Rate Banner ($100 = 169,000 IQD)
            item(key = "rate_banner") {
                val hundredUsdIqd = BillingImageUtils.formatIqd(100L * effBilling.iqdPerUsd)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = String.format(strings.exchangeRateNote, hundredUsdIqd),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // 1. FREE PLAN CARD
            item(key = "plan_free") {
                PlanTierCard(
                    title = strings.freePlanTitle,
                    usdPrice = 0L,
                    iqdPrice = 0L,
                    perMonthLabel = strings.perMonth,
                    iqdCurrencyLabel = strings.iqdCurrency,
                    bullets = listOf(
                        "${SubscriptionPlan.FREE.chatLimit} ${strings.chatCreditsLabel}",
                        "${SubscriptionPlan.FREE.imageLimit} ${strings.imageCreditsLabel}",
                        "${SubscriptionPlan.FREE.videoLimit} ${strings.videoCreditsLabel}"
                    ),
                    isCurrent = currentPlan == SubscriptionPlan.FREE,
                    highlighted = false,
                    ctaLabel = strings.currentPlanBadge,
                    onClick = null,
                    modifier = Modifier.testTag("plan_card_free")
                )
            }

            // 2. STARTER PLAN CARD ($20)
            item(key = "plan_starter") {
                val starterUsd = effBilling.priceUsdFor(SubscriptionPlan.STARTER)
                val starterIqd = starterUsd * effBilling.iqdPerUsd
                PlanTierCard(
                    title = strings.starterPlanTitle,
                    usdPrice = starterUsd,
                    iqdPrice = starterIqd,
                    perMonthLabel = strings.perMonth,
                    iqdCurrencyLabel = strings.iqdCurrency,
                    bullets = listOf(
                        "${SubscriptionPlan.STARTER.chatLimit} ${strings.chatCreditsLabel}",
                        "${SubscriptionPlan.STARTER.imageLimit} ${strings.imageCreditsLabel}",
                        "${SubscriptionPlan.STARTER.videoLimit} ${strings.videoCreditsLabel}"
                    ),
                    isCurrent = currentPlan == SubscriptionPlan.STARTER,
                    highlighted = false,
                    ctaLabel = if (!isSignedIn) strings.signInToBuy else if (currentPlan == SubscriptionPlan.STARTER) strings.currentPlanBadge else strings.choosePlan,
                    onClick = if (currentPlan == SubscriptionPlan.STARTER) null else {
                        {
                            val launchCheckout = { planPendingCheckout = SubscriptionPlan.STARTER.wireValue }
                            if (isSignedIn) launchCheckout() else onRequireSignIn(launchCheckout)
                        }
                    },
                    modifier = Modifier.testTag("plan_card_starter")
                )
            }

            // 3. PRO PLAN CARD ($45)
            item(key = "plan_pro") {
                val proUsd = effBilling.priceUsdFor(SubscriptionPlan.PRO)
                val proIqd = proUsd * effBilling.iqdPerUsd
                PlanTierCard(
                    title = strings.proPlanTitle,
                    usdPrice = proUsd,
                    iqdPrice = proIqd,
                    perMonthLabel = strings.perMonth,
                    iqdCurrencyLabel = strings.iqdCurrency,
                    bullets = listOf(
                        "${SubscriptionPlan.PRO.chatLimit} ${strings.chatCreditsLabel}",
                        "${SubscriptionPlan.PRO.imageLimit} ${strings.imageCreditsLabel}",
                        "${SubscriptionPlan.PRO.videoLimit} ${strings.videoCreditsLabel}"
                    ),
                    isCurrent = currentPlan == SubscriptionPlan.PRO,
                    highlighted = true,
                    ctaLabel = if (!isSignedIn) strings.signInToBuy else if (currentPlan == SubscriptionPlan.PRO) strings.currentPlanBadge else strings.choosePlan,
                    onClick = if (currentPlan == SubscriptionPlan.PRO) null else {
                        {
                            val launchCheckout = { planPendingCheckout = SubscriptionPlan.PRO.wireValue }
                            if (isSignedIn) launchCheckout() else onRequireSignIn(launchCheckout)
                        }
                    },
                    modifier = Modifier.testTag("plan_card_pro")
                )
            }

            // 4. ULTRA PLAN CARD ($99)
            item(key = "plan_ultra") {
                val ultraUsd = effBilling.priceUsdFor(SubscriptionPlan.ULTRA)
                val ultraIqd = ultraUsd * effBilling.iqdPerUsd
                PlanTierCard(
                    title = strings.ultraPlanTitle,
                    usdPrice = ultraUsd,
                    iqdPrice = ultraIqd,
                    perMonthLabel = strings.perMonth,
                    iqdCurrencyLabel = strings.iqdCurrency,
                    bullets = listOf(
                        "${SubscriptionPlan.ULTRA.chatLimit} ${strings.chatCreditsLabel}",
                        "${SubscriptionPlan.ULTRA.imageLimit} ${strings.imageCreditsLabel}",
                        "${SubscriptionPlan.ULTRA.videoLimit} ${strings.videoCreditsLabel}"
                    ),
                    isCurrent = currentPlan == SubscriptionPlan.ULTRA,
                    highlighted = false,
                    ctaLabel = if (!isSignedIn) strings.signInToBuy else if (currentPlan == SubscriptionPlan.ULTRA) strings.currentPlanBadge else strings.choosePlan,
                    onClick = if (currentPlan == SubscriptionPlan.ULTRA) null else {
                        {
                            val launchCheckout = { planPendingCheckout = SubscriptionPlan.ULTRA.wireValue }
                            if (isSignedIn) launchCheckout() else onRequireSignIn(launchCheckout)
                        }
                    },
                    modifier = Modifier.testTag("plan_card_ultra")
                )
            }

            // 5. BUSINESS PLAN CARD ($200)
            item(key = "plan_business") {
                val bizUsd = effBilling.priceUsdFor(SubscriptionPlan.BUSINESS)
                val bizIqd = bizUsd * effBilling.iqdPerUsd
                PlanTierCard(
                    title = strings.businessPlanTitle,
                    usdPrice = bizUsd,
                    iqdPrice = bizIqd,
                    perMonthLabel = strings.perMonth,
                    iqdCurrencyLabel = strings.iqdCurrency,
                    bullets = listOf(
                        "${SubscriptionPlan.BUSINESS.chatLimit} ${strings.chatCreditsLabel}",
                        "${SubscriptionPlan.BUSINESS.imageLimit} ${strings.imageCreditsLabel}",
                        "${SubscriptionPlan.BUSINESS.videoLimit} ${strings.videoCreditsLabel}"
                    ),
                    isCurrent = currentPlan == SubscriptionPlan.BUSINESS,
                    highlighted = false,
                    ctaLabel = if (!isSignedIn) strings.signInToBuy else if (currentPlan == SubscriptionPlan.BUSINESS) strings.currentPlanBadge else strings.choosePlan,
                    onClick = if (currentPlan == SubscriptionPlan.BUSINESS) null else {
                        {
                            val launchCheckout = { planPendingCheckout = SubscriptionPlan.BUSINESS.wireValue }
                            if (isSignedIn) launchCheckout() else onRequireSignIn(launchCheckout)
                        }
                    },
                    modifier = Modifier.testTag("plan_card_business")
                )
            }

            // 6. CUSTOM PLAN CARD (Contact Support)
            item(key = "plan_custom") {
                AppleGroupedSurface(modifier = Modifier.testTag("plan_card_custom")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = strings.customPlanTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = strings.customPlanPriceLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                    Text(
                        text = strings.customPlanDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ApplePrimaryButton(
                        onClick = { ShareUtils.openWebUrl(context, effBilling.telegramUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_plan_support_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.contactSupportAction, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Contact Support Section (Telegram + WhatsApp)
            item(key = "contact_support") {
                SupportPurchaseCard(
                    title = strings.contactSupportTitle,
                    desc = strings.contactSupportDesc,
                    telegramLabel = strings.chatTelegram,
                    whatsappLabel = strings.chatWhatsapp,
                    onTelegram = { ShareUtils.openWebUrl(context, effBilling.telegramUrl) },
                    onWhatsapp = { ShareUtils.openWebUrl(context, effBilling.whatsappUrl) }
                )
            }

            // User's Order Status History
            if (isSignedIn && userOrders.isNotEmpty()) {
                item(key = "orders_header") {
                    Text(
                        text = strings.myOrdersTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }

                items(userOrders, key = { it.id }) { order ->
                    UserOrderStatusCard(order = order)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    val selectedPlanWire = planPendingCheckout
    if (selectedPlanWire != null) {
        val planObj = SubscriptionPlan.fromWire(selectedPlanWire)
        val usd = effBilling.priceUsdFor(planObj)
        val iqd = usd * effBilling.iqdPerUsd
        val planLabel = when (planObj) {
            SubscriptionPlan.STARTER -> strings.starterPlanTitle
            SubscriptionPlan.PRO -> strings.proPlanTitle
            SubscriptionPlan.ULTRA -> strings.ultraPlanTitle
            SubscriptionPlan.BUSINESS -> strings.businessPlanTitle
            SubscriptionPlan.FREE -> strings.freePlanTitle
        }

        CheckoutBottomSheet(
            planTitle = planLabel,
            amountUsd = usd,
            amountIqd = iqd,
            methods = enabledMethods,
            billingSettings = effBilling,
            isSubmitting = isSubmittingOrder,
            onDismiss = { planPendingCheckout = null },
            onSubmitOrder = { method, screenshotB64, note ->
                viewModel.submitPaymentOrder(
                    planId = planObj.wireValue,
                    amountUsd = usd,
                    amountIqd = iqd,
                    method = method,
                    screenshotBase64 = screenshotB64,
                    transferNote = note,
                    successMsg = strings.orderSubmittedMsg,
                    onSuccess = { planPendingCheckout = null }
                )
            }
        )
    }
}

@Composable
private fun PlanTierCard(
    title: String,
    usdPrice: Long,
    iqdPrice: Long,
    perMonthLabel: String,
    iqdCurrencyLabel: String,
    bullets: List<String>,
    isCurrent: Boolean,
    highlighted: Boolean,
    ctaLabel: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (highlighted || isCurrent) 1.5.dp else 0.5.dp,
            color = if (highlighted || isCurrent) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WorkspacePremium,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isCurrent) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Dual Currency Pricing: USD + IQD
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "$$usdPrice",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = perMonthLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${BillingImageUtils.formatIqd(iqdPrice)} $iqdCurrencyLabel",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                bullets.forEach { bullet ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(text = bullet, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (onClick != null) {
                if (highlighted) {
                    ApplePrimaryButton(
                        onClick = onClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    AppleTintedPillButton(
                        onClick = onClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(ctaLabel, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    planTitle: String,
    amountUsd: Long,
    amountIqd: Long,
    methods: List<PaymentMethodConfig>,
    billingSettings: BillingSettings,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitOrder: (method: PaymentMethodConfig, screenshotBase64: String, transferNote: String) -> Unit
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedMethodId by remember(methods) {
        mutableStateOf(methods.firstOrNull()?.methodId?.ifBlank { methods.firstOrNull()?.id } ?: "fib")
    }
    val selectedMethod = methods.firstOrNull {
        it.methodId.ifBlank { it.id } == selectedMethodId
    } ?: methods.firstOrNull()

    var screenshotBase64 by remember { mutableStateOf<String?>(null) }
    var screenshotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var transferNote by rememberSaveable { mutableStateOf("") }
    var showQrPreview by remember { mutableStateOf<Bitmap?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = BillingImageUtils.compressUriToBase64(context, uri)
            if (encoded != null) {
                screenshotBase64 = encoded
                screenshotBitmap = BillingImageUtils.decodeBase64ToBitmap(encoded)
            }
        }
    }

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
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .navigationBarsPadding()
                .imePadding(),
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = planTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$$amountUsd USD  •  ${BillingImageUtils.formatIqd(amountIqd)} ${strings.iqdCurrency}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
                }
            }

            Text(
                text = strings.selectPaymentMethod,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 5 Payment Method Selector Pills (with admin-uploaded real logos if set)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                methods.forEach { method ->
                    val id = method.methodId.ifBlank { method.id }
                    val isSelected = id == selectedMethodId
                    val iconBmp = remember(method.iconBase64) {
                        BillingImageUtils.decodeBase64ToBitmap(method.iconBase64)
                    }
                    Surface(
                        onClick = { selectedMethodId = id },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.testTag("checkout_method_$id")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp.asImageBitmap(),
                                    contentDescription = method.displayName,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = PaymentMethodId.fromWire(id)?.shortCode ?: id.take(4).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = method.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Selected Bank / Wallet Transfer Details
            selectedMethod?.let { method ->
                val methodIcon = remember(method.iconBase64) {
                    BillingImageUtils.decodeBase64ToBitmap(method.iconBase64)
                }
                val qrBmp = remember(method.qrCodeBase64) {
                    BillingImageUtils.decodeBase64ToBitmap(method.qrCodeBase64)
                }

                AppleGroupedSurface {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (methodIcon != null) {
                            Image(
                                bitmap = methodIcon.asImageBitmap(),
                                contentDescription = method.displayName,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Text(
                            text = "${strings.bankDetailsTitle} • ${method.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (method.accountName.isNotBlank()) {
                        Text(
                            text = "${strings.accountHolderLabel}: ${method.accountName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    if (method.accountNumber.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.accountNumberLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = method.accountNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(method.accountNumber))
                                        copiedNotice = true
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = strings.copyCode,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        if (copiedNotice) {
                            Text(
                                text = strings.copied,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (method.instructions.isNotBlank()) {
                        Text(
                            text = method.instructions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (qrBmp != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.qrCodeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Image(
                                bitmap = qrBmp.asImageBitmap(),
                                contentDescription = strings.qrCodeLabel,
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { showQrPreview = qrBmp },
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }
            }

            // Screenshot Upload Section
            AppleGroupedSurface {
                AppleTintedPillButton(
                    onClick = {
                        receiptPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("checkout_upload_screenshot_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (screenshotBitmap != null) strings.screenshotReady else strings.uploadScreenshot,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                screenshotBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = strings.screenshotReady,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                OutlinedTextField(
                    value = transferNote,
                    onValueChange = { transferNote = it },
                    label = { Text(strings.transferNoteHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Submit Order CTA
            ApplePrimaryButton(
                onClick = {
                    val m = selectedMethod
                    val b64 = screenshotBase64
                    if (m != null && !b64.isNullOrBlank()) {
                        onSubmitOrder(m, b64, transferNote)
                    }
                },
                enabled = selectedMethod != null && !screenshotBase64.isNullOrBlank() && !isSubmitting,
                isLoading = isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("checkout_submit_order_button")
            ) {
                Text(strings.submitOrder, style = MaterialTheme.typography.labelLarge)
            }

            // Also offer direct Contact Support option right in checkout
            SupportPurchaseCard(
                title = strings.contactSupportTitle,
                desc = strings.contactSupportDesc,
                telegramLabel = strings.chatTelegram,
                whatsappLabel = strings.chatWhatsapp,
                onTelegram = { ShareUtils.openWebUrl(context, billingSettings.telegramUrl) },
                onWhatsapp = { ShareUtils.openWebUrl(context, billingSettings.whatsappUrl) }
            )
        }
    }

    showQrPreview?.let { bmp ->
        Dialog(onDismissRequest = { showQrPreview = null }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = strings.qrCodeLabel,
                    modifier = Modifier
                        .size(280.dp)
                        .padding(16.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

@Composable
private fun SupportPurchaseCard(
    title: String,
    desc: String,
    telegramLabel: String,
    whatsappLabel: String,
    onTelegram: () -> Unit,
    onWhatsapp: () -> Unit
) {
    AppleGroupedSurface {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.SupportAgent,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        Text(
            text = desc,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppleTintedPillButton(
                onClick = onTelegram,
                modifier = Modifier
                    .weight(1f)
                    .testTag("support_telegram_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(telegramLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
            AppleTintedPillButton(
                onClick = onWhatsapp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("support_whatsapp_button")
            ) {
                Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(whatsappLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun UserOrderStatusCard(order: PaymentOrder) {
    val strings = LocalStrings.current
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
                    text = "${order.planId.uppercase()} • ${order.paymentMethodName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$${order.amountUsd} USD • ${BillingImageUtils.formatIqd(order.amountIqd)} ${strings.iqdCurrency}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
        if (!order.adminNote.isNullOrBlank()) {
            Text(
                text = order.adminNote.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
