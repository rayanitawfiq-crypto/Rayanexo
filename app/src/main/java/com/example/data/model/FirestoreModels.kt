package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val FREE_DAILY_CHAT_LIMIT = 30L
const val FREE_DAILY_IMAGE_LIMIT = 5L
const val FREE_DAILY_VIDEO_LIMIT = 50L
const val REQUEST_COOLDOWN_MS = 2000L
const val ADMIN_PRIMARY_EMAIL = "rayanitawfiq@gmail.com"
const val DEFAULT_TELEGRAM_URL = "https://t.me/+9647504852195"
const val DEFAULT_WHATSAPP_URL = "https://wa.me/9647504852195"
const val DEFAULT_WEB_PORTAL_URL = "https://gen-lang-client-0573799413.web.app"

enum class SubscriptionPlan(
    val wireValue: String,
    val chatLimit: Long,
    val imageLimit: Long,
    val videoLimit: Long,
    val defaultUsd: Long
) {
    FREE("free", 30L, 5L, 50L, 0L),
    STARTER("starter", 500L, 80L, 1000L, 20L),
    PRO("pro", 1500L, 250L, 3000L, 45L),
    ULTRA("ultra", 4000L, 600L, 7500L, 99L),
    BUSINESS("business", 10000L, 1500L, 20000L, 200L);

    companion object {
        fun fromWire(value: String?): SubscriptionPlan =
            entries.firstOrNull { it.wireValue == value } ?: FREE
    }
}

fun chatLimitForPlan(plan: String?): Long = SubscriptionPlan.fromWire(plan).chatLimit
fun imageLimitForPlan(plan: String?): Long = SubscriptionPlan.fromWire(plan).imageLimit
fun videoLimitForPlan(plan: String?): Long = SubscriptionPlan.fromWire(plan).videoLimit

fun isAdminAccount(email: String?, role: String?): Boolean =
    email?.trim().equals(ADMIN_PRIMARY_EMAIL, ignoreCase = true) || role == "admin"

fun videoCreditCostFor(duration: String): Long = when (duration) {
    "5s" -> 10L
    "10s" -> 15L
    "15s" -> 25L
    else -> 15L
}

enum class AiModelOption(
    val modelId: String,
    val displayName: String,
    val tag: String
) {
    GEMINI_4_HYDROGEN("gemini-4-hydrogen", "Pro Chat", "Flagship"),
    GEMINI_38_FLASH("gemini-3.8-flash", "Balanced Chat", "Balanced"),
    GEMINI_35_FLASH_LITE("gemini-3.5-flash-lite", "Fast Chat", "Instant");

    companion object {
        fun fromId(id: String?): AiModelOption =
            entries.firstOrNull { it.modelId == id } ?: GEMINI_4_HYDROGEN
    }
}

enum class CreditKind {
    CHAT,
    IMAGE,
    VIDEO
}

enum class CreationKind(val wireValue: String) {
    WEBSITE("website"),
    IMAGE("image"),
    VIDEO("video");

    companion object {
        fun fromWire(value: String?): CreationKind =
            entries.firstOrNull { it.wireValue == value } ?: WEBSITE
    }
}

enum class PaymentMethodId(
    val wireValue: String,
    val defaultName: String,
    val shortCode: String,
    val defaultOrder: Long
) {
    FIB("fib", "First Iraq Bank (FIB)", "FIB", 1L),
    ZAIN_CASH("zain_cash", "Zain Cash", "Zain", 2L),
    SUPER_QI("super_qi", "SuperQi", "Qi", 3L),
    FASTPAY("fastpay", "FastPay", "FastPay", 4L),
    USDT_TRC20("usdt_trc20", "USDT (TRC20)", "USDT", 5L);

    companion object {
        fun fromWire(value: String?): PaymentMethodId? =
            entries.firstOrNull { it.wireValue == value }
    }
}

fun defaultPaymentConfigs(): List<PaymentMethodConfig> = PaymentMethodId.entries.map { m ->
    PaymentMethodConfig(
        id = m.wireValue,
        methodId = m.wireValue,
        displayName = m.defaultName,
        accountName = "Rayanexo Official",
        accountNumber = "",
        instructions = "",
        enabled = true,
        sortOrder = m.defaultOrder
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val plan: String = "free",
    val role: String? = null,
    val dailyDate: String = "",
    val chatUsedToday: Long = 0L,
    val imageUsedToday: Long = 0L,
    val videoUsedToday: Long = 0L,
    val preferredLanguage: String = "en",
    val preferredTheme: String = "dark",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Chat",
    val modelName: String = AiModelOption.GEMINI_4_HYDROGEN.modelId,
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val content: String = "",
    val hasAttachment: Boolean = false,
    val attachmentLabel: String? = null,
    val modelName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = CreationKind.WEBSITE.wireValue,
    val title: String = "",
    val prompt: String = "",
    val content: String = "",
    val thumbnailBase64: String? = null,
    val aspectRatio: String? = null,
    val style: String? = null,
    val duration: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublishedSite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val prompt: String = "",
    val html: String = "",
    val usesDatabase: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WebsiteProject(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "Website",
    val prompt: String = "",
    val html: String = "",
    val messagesJson: String = "[]",
    val usesDatabase: Boolean = false,
    val publishedSiteId: String? = null,
    val publishedUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentMethodConfig(
    @DocumentId val id: String = "",
    val methodId: String = "",
    val displayName: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val instructions: String = "",
    val iconBase64: String? = null,
    val qrCodeBase64: String? = null,
    val enabled: Boolean = true,
    val sortOrder: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BillingSettings(
    val iqdPerUsd: Long = 1690L,
    val starterPriceUsd: Long? = null,
    val proPriceUsd: Long = 45L,
    val ultraPriceUsd: Long = 99L,
    val businessPriceUsd: Long? = null,
    val telegramUrl: String = DEFAULT_TELEGRAM_URL,
    val whatsappUrl: String = DEFAULT_WHATSAPP_URL,
    val webPortalUrl: String = DEFAULT_WEB_PORTAL_URL,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effective(): BillingSettings {
        val isLegacy = starterPriceUsd == null
        val tg = if (telegramUrl.isBlank() || telegramUrl.contains("rayanexo_support")) {
            DEFAULT_TELEGRAM_URL
        } else {
            telegramUrl
        }
        val wa = if (whatsappUrl.isBlank() || whatsappUrl.contains("9647500000000")) {
            DEFAULT_WHATSAPP_URL
        } else {
            whatsappUrl
        }
        val portal = webPortalUrl.trim().ifBlank { DEFAULT_WEB_PORTAL_URL }
        return copy(
            iqdPerUsd = iqdPerUsd.takeIf { it > 0L } ?: 1690L,
            starterPriceUsd = if (isLegacy) 20L else (starterPriceUsd ?: 20L),
            proPriceUsd = if (isLegacy) 45L else proPriceUsd,
            ultraPriceUsd = if (isLegacy) 99L else ultraPriceUsd,
            businessPriceUsd = if (isLegacy) 200L else (businessPriceUsd ?: 200L),
            telegramUrl = tg,
            whatsappUrl = wa,
            webPortalUrl = portal
        )
    }

    fun priceUsdFor(plan: SubscriptionPlan): Long {
        val eff = effective()
        return when (plan) {
            SubscriptionPlan.FREE -> 0L
            SubscriptionPlan.STARTER -> eff.starterPriceUsd ?: 20L
            SubscriptionPlan.PRO -> eff.proPriceUsd
            SubscriptionPlan.ULTRA -> eff.ultraPriceUsd
            SubscriptionPlan.BUSINESS -> eff.businessPriceUsd ?: 200L
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val planId: String = "pro",
    val amountUsd: Long = 45L,
    val amountIqd: Long = 76050L,
    val paymentMethodId: String = "fib",
    val paymentMethodName: String = "",
    val screenshotBase64: String = "",
    val transferNote: String = "",
    val status: String = "pending",
    val adminNote: String? = null,
    val reviewedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class VideoSceneItem(
    val timeRange: String,
    val visualDescription: String,
    val cameraMovement: String,
    val audioCue: String
)

data class VideoStoryboardPlan(
    val title: String,
    val veoPrompt: String,
    val visualMood: String,
    val scenes: List<VideoSceneItem>
)
