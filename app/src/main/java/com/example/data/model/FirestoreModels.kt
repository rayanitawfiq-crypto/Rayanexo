package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val FREE_DAILY_CHAT_LIMIT = 20L
const val FREE_DAILY_IMAGE_LIMIT = 3L
const val FREE_DAILY_VIDEO_LIMIT = 50L
const val REQUEST_COOLDOWN_MS = 2000L
const val ADMIN_PRIMARY_EMAIL = "rayanitawfiq@gmail.com"

enum class SubscriptionPlan(
    val wireValue: String,
    val chatLimit: Long,
    val imageLimit: Long,
    val videoLimit: Long,
    val defaultUsd: Long
) {
    FREE("free", 20L, 3L, 50L, 0L),
    PRO("pro", 250L, 35L, 350L, 20L),
    ULTRA("ultra", 2000L, 200L, 2000L, 100L);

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
    val proPriceUsd: Long = 20L,
    val ultraPriceUsd: Long = 100L,
    val telegramUrl: String = "https://t.me/rayanexo_support",
    val whatsappUrl: String = "https://wa.me/9647500000000",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val planId: String = "pro",
    val amountUsd: Long = 20L,
    val amountIqd: Long = 33800L,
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
