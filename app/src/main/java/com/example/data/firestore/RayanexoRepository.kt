package com.example.data.firestore

import android.content.Context
import com.example.R
import com.example.data.model.BillingSettings
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.CreationKind
import com.example.data.model.CreditKind
import com.example.data.model.PaymentMethodConfig
import com.example.data.model.PaymentOrder
import com.example.data.model.SavedCreation
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UserProfile
import com.example.data.model.WebsiteProject
import com.example.data.model.chatLimitForPlan
import com.example.data.model.defaultPaymentConfigs
import com.example.data.model.imageLimitForPlan
import com.example.data.model.videoLimitForPlan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class DailyLimitExceededException(val kind: CreditKind) :
    Exception("Daily free limit reached for ${kind.name.lowercase()}")

class RayanexoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    fun currentUtcDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val docPath = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Signed-in user changed." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val today = currentUtcDateString()

            if (!snap.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "Creator")
                    .take(100)
                val safeEmail = (user.email ?: "").take(160)
                val safePhoto = user.photoUrl?.toString()?.take(500)?.takeIf { it.isNotBlank() }

                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "plan" to "free",
                    "dailyDate" to today,
                    "chatUsedToday" to 0L,
                    "imageUsedToday" to 0L,
                    "videoUsedToday" to 0L,
                    "preferredLanguage" to "en",
                    "preferredTheme" to "dark",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                docRef.set(payload).await()
            } else {
                val existingDate = snap.getString("dailyDate") ?: ""
                if (existingDate != today) {
                    docRef.update(
                        mapOf(
                            "dailyDate" to today,
                            "chatUsedToday" to 0L,
                            "imageUsedToday" to 0L,
                            "videoUsedToday" to 0L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updatePreferences(
        userId: String,
        languageCode: String,
        themeCode: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLang = if (languageCode in listOf("en", "ku", "ar")) languageCode else "en"
            val safeTheme = if (themeCode in listOf("system", "dark", "light")) themeCode else "dark"

            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to safeLang,
                    "preferredTheme" to safeTheme,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun consumeCredit(userId: String, kind: CreditKind, amount: Long = 1L): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeAmount = amount.coerceAtLeast(1L)
            val docRef = db.collection("users").document(uid)
            val today = currentUtcDateString()

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) {
                    throw IllegalStateException("Profile not initialized yet.")
                }
                val userPlan = snap.getString("plan") ?: "free"
                val chatLimit = chatLimitForPlan(userPlan)
                val imageLimit = imageLimitForPlan(userPlan)
                val videoLimit = videoLimitForPlan(userPlan)

                val currentDate = snap.getString("dailyDate") ?: ""
                val isNewDay = currentDate != today
                val chatCount = if (isNewDay) 0L else (snap.getLong("chatUsedToday") ?: 0L)
                val imageCount = if (isNewDay) 0L else (snap.getLong("imageUsedToday") ?: 0L)
                val videoCount = if (isNewDay) 0L else (snap.getLong("videoUsedToday") ?: 0L)

                val (nextChat, nextImage, nextVideo) = when (kind) {
                    CreditKind.CHAT -> {
                        if (chatCount + safeAmount > chatLimit) throw DailyLimitExceededException(kind)
                        Triple(chatCount + safeAmount, imageCount, videoCount)
                    }
                    CreditKind.IMAGE -> {
                        if (imageCount + safeAmount > imageLimit) throw DailyLimitExceededException(kind)
                        Triple(chatCount, imageCount + safeAmount, videoCount)
                    }
                    CreditKind.VIDEO -> {
                        if (videoCount + safeAmount > videoLimit) throw DailyLimitExceededException(kind)
                        Triple(chatCount, imageCount, videoCount + safeAmount)
                    }
                }

                tx.update(
                    docRef,
                    mapOf(
                        "dailyDate" to today,
                        "chatUsedToday" to nextChat,
                        "imageUsedToday" to nextImage,
                        "videoUsedToday" to nextVideo,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: DailyLimitExceededException) {
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeChats(userId: String): Flow<List<ChatSession>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/chats"
        emitAll(
            db.collection("users").document(uid).collection("chats")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChat(
        userId: String,
        title: String,
        modelName: String
    ): Result<String> {
        val path = "users/$userId/chats"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("chats").document()
            val safeTitle = title.trim().ifBlank { "New Chat" }.take(120)
            val safeModel = modelName.trim().ifBlank { "gemini-4-hydrogen" }.take(60)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "modelName" to safeModel,
                    "lastMessagePreview" to "",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renameChat(userId: String, chatId: String, newTitle: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = newTitle.trim().ifBlank { "Untitled Chat" }.take(120)
            db.collection("users").document(uid).collection("chats").document(chatId)
                .update(
                    mapOf(
                        "title" to safeTitle,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChat(userId: String, chatId: String): Result<Unit> {
        val path = "users/$userId/chats/$chatId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val msgsSnap = chatRef.collection("messages").get().await()
            val batch = db.batch()
            msgsSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(chatRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("chats").document(chatId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMessageAndUpdateChat(
        userId: String,
        chatId: String,
        role: String,
        content: String,
        hasAttachment: Boolean = false,
        attachmentLabel: String? = null,
        modelName: String? = null,
        updatedTitle: String? = null
    ): Result<Unit> {
        val path = "users/$userId/chats/$chatId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val chatRef = db.collection("users").document(uid).collection("chats").document(chatId)
            val msgRef = chatRef.collection("messages").document()

            val safeContent = content.trim().ifEmpty { "..." }.take(50000)
            val msgPayload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "role" to if (role == "model") "model" else "user",
                "content" to safeContent,
                "hasAttachment" to hasAttachment,
                "attachmentLabel" to attachmentLabel?.take(120)?.takeIf { it.isNotBlank() },
                "modelName" to modelName?.take(60)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val preview = safeContent.replace("\n", " ").take(200)
            val chatUpdates = mutableMapOf<String, Any?>(
                "lastMessagePreview" to preview,
                "messageCount" to FieldValue.increment(1L),
                "modelName" to modelName?.take(60)?.takeIf { it.isNotBlank() },
                "title" to updatedTitle?.trim()?.take(120)?.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(chatRef, chatUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeCreations(userId: String): Flow<List<SavedCreation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/creations"
        emitAll(
            db.collection("users").document(uid).collection("creations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedCreation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveCreation(
        userId: String,
        kind: CreationKind,
        title: String,
        prompt: String,
        content: String,
        thumbnailBase64: String? = null,
        aspectRatio: String? = null,
        style: String? = null,
        duration: String? = null
    ): Result<String> {
        val path = "users/$userId/creations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("creations").document()
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "kind" to kind.wireValue,
                "title" to title.trim().ifBlank { "Untitled" }.take(140),
                "prompt" to prompt.trim().ifBlank { "Prompt" }.take(4000),
                "content" to content.take(250000),
                "thumbnailBase64" to thumbnailBase64?.take(350000)?.takeIf { it.isNotBlank() },
                "aspectRatio" to aspectRatio?.take(16)?.takeIf { it.isNotBlank() },
                "style" to style?.take(60)?.takeIf { it.isNotBlank() },
                "duration" to duration?.take(16)?.takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCreation(userId: String, creationId: String): Result<Unit> {
        val path = "users/$userId/creations/$creationId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("creations").document(creationId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeWebsiteProjects(userId: String): Flow<List<WebsiteProject>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/websiteProjects"
        emitAll(
            db.collection("users").document(uid).collection("websiteProjects")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(40L)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WebsiteProject::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveWebsiteProject(
        userId: String,
        existingProjectId: String?,
        title: String,
        prompt: String,
        html: String,
        messagesJson: String,
        usesDatabase: Boolean,
        publishedSiteId: String? = null,
        publishedUrl: String? = null
    ): Result<String> {
        val colPath = "users/$userId/websiteProjects"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().ifBlank { "Rayanexo Site" }.take(140)
            val safePrompt = prompt.trim().ifBlank { safeTitle }.take(4000)
            val safeHtml = html.take(350000)
            val safeMessagesJson = messagesJson.ifBlank { "[]" }.take(100000)
            val safePubId = publishedSiteId?.trim()?.take(128)?.takeIf { it.isNotBlank() }
            val safePubUrl = publishedUrl?.trim()?.take(400)?.takeIf { it.isNotBlank() }

            val colRef = db.collection("users").document(uid).collection("websiteProjects")
            val docRef = if (!existingProjectId.isNullOrBlank()) {
                colRef.document(existingProjectId)
            } else {
                colRef.document()
            }

            if (!existingProjectId.isNullOrBlank()) {
                val updatePayload = mutableMapOf<String, Any?>(
                    "title" to safeTitle,
                    "prompt" to safePrompt,
                    "html" to safeHtml,
                    "messagesJson" to safeMessagesJson,
                    "usesDatabase" to usesDatabase,
                    "publishedSiteId" to safePubId,
                    "publishedUrl" to safePubUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                val updated = runCatching { docRef.update(updatePayload).await() }
                if (updated.isFailure) {
                    val fullPayload = mutableMapOf<String, Any?>(
                        "userId" to uid,
                        "title" to safeTitle,
                        "prompt" to safePrompt,
                        "html" to safeHtml,
                        "messagesJson" to safeMessagesJson,
                        "usesDatabase" to usesDatabase,
                        "publishedSiteId" to safePubId,
                        "publishedUrl" to safePubUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null } as Map<String, Any>
                    docRef.set(fullPayload).await()
                }
            } else {
                val fullPayload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "title" to safeTitle,
                    "prompt" to safePrompt,
                    "html" to safeHtml,
                    "messagesJson" to safeMessagesJson,
                    "usesDatabase" to usesDatabase,
                    "publishedSiteId" to safePubId,
                    "publishedUrl" to safePubUrl,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(fullPayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWebsiteProject(userId: String, projectId: String): Result<Unit> {
        val path = "users/$userId/websiteProjects/$projectId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("websiteProjects").document(projectId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Billing, Payment Configs, Payment Orders & Admin Operations ---

    fun observePaymentConfigs(): Flow<List<PaymentMethodConfig>> =
        db.collection("paymentConfigs")
            .snapshots()
            .map { snapshot ->
                val remoteById = snapshot.toObjects(
                    PaymentMethodConfig::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).associateBy { it.methodId.ifBlank { it.id } }

                defaultPaymentConfigs().map { base ->
                    remoteById[base.methodId] ?: base
                }.sortedBy { it.sortOrder }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(defaultPaymentConfigs())
            }

    fun observeBillingSettings(): Flow<BillingSettings> =
        db.collection("appConfig").document("billing")
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(BillingSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: BillingSettings()
                } else {
                    BillingSettings()
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(BillingSettings())
            }

    fun observeUserPaymentOrders(userId: String): Flow<List<PaymentOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "paymentOrders"
        emitAll(
            db.collection("paymentOrders")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllPaymentOrders(): Flow<List<PaymentOrder>> = flow {
        requireUserId()
        val path = "paymentOrders"
        emitAll(
            db.collection("paymentOrders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PaymentOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitPaymentOrder(
        userId: String,
        userName: String,
        userEmail: String,
        planId: String,
        amountUsd: Long,
        amountIqd: Long,
        paymentMethodId: String,
        paymentMethodName: String,
        screenshotBase64: String,
        transferNote: String
    ): Result<String> {
        val path = "paymentOrders"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safePlan = SubscriptionPlan.fromWire(planId)
                .takeIf { it != SubscriptionPlan.FREE }
                ?.wireValue ?: "pro"
            val docRef = db.collection("paymentOrders").document()
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "userName" to userName.trim().ifBlank { "Creator" }.take(100),
                "userEmail" to userEmail.trim().take(160),
                "planId" to safePlan,
                "amountUsd" to amountUsd.coerceIn(1L, 10000L),
                "amountIqd" to amountIqd.coerceIn(1000L, 50000000L),
                "paymentMethodId" to paymentMethodId,
                "paymentMethodName" to paymentMethodName.trim().ifBlank { paymentMethodId }.take(80),
                "screenshotBase64" to screenshotBase64.take(450000),
                "transferNote" to transferNote.trim().take(300),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePaymentOrder(order: PaymentOrder, adminNote: String = ""): Result<Unit> {
        val path = "paymentOrders/${order.id}"
        return try {
            val uid = requireUserId()
            val reviewer = (auth.currentUser?.email ?: uid).take(160)
            val orderRef = db.collection("paymentOrders").document(order.id)
            val userRef = db.collection("users").document(order.userId)
            val approvedPlan = SubscriptionPlan.fromWire(order.planId)
                .takeIf { it != SubscriptionPlan.FREE }
                ?.wireValue ?: "pro"

            val batch = db.batch()
            batch.update(
                orderRef,
                mapOf(
                    "status" to "approved",
                    "adminNote" to adminNote.trim().take(300),
                    "reviewedBy" to reviewer,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "plan" to approvedPlan,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPaymentOrder(orderId: String, adminNote: String = ""): Result<Unit> {
        val path = "paymentOrders/$orderId"
        return try {
            val uid = requireUserId()
            val reviewer = (auth.currentUser?.email ?: uid).take(160)
            db.collection("paymentOrders").document(orderId)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "adminNote" to adminNote.trim().take(300),
                        "reviewedBy" to reviewer,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentMethodConfig(config: PaymentMethodConfig): Result<Unit> {
        val methodId = config.methodId.ifBlank { config.id }
        val path = "paymentConfigs/$methodId"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any?>(
                "methodId" to methodId,
                "displayName" to config.displayName.trim().ifBlank { methodId }.take(80),
                "accountName" to config.accountName.trim().take(120),
                "accountNumber" to config.accountNumber.trim().take(160),
                "instructions" to config.instructions.trim().take(500),
                "iconBase64" to config.iconBase64?.take(350000)?.takeIf { it.isNotBlank() },
                "qrCodeBase64" to config.qrCodeBase64?.take(350000)?.takeIf { it.isNotBlank() },
                "enabled" to config.enabled,
                "sortOrder" to config.sortOrder.coerceIn(1L, 20L),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            db.collection("paymentConfigs").document(methodId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBillingSettings(settings: BillingSettings): Result<Unit> {
        val path = "appConfig/billing"
        return try {
            requireUserId()
            val eff = settings.effective()
            val payload = mapOf<String, Any>(
                "iqdPerUsd" to eff.iqdPerUsd.coerceIn(100L, 100000L),
                "starterPriceUsd" to (eff.starterPriceUsd ?: 20L).coerceIn(1L, 10000L),
                "proPriceUsd" to eff.proPriceUsd.coerceIn(1L, 10000L),
                "ultraPriceUsd" to eff.ultraPriceUsd.coerceIn(1L, 10000L),
                "businessPriceUsd" to (eff.businessPriceUsd ?: 200L).coerceIn(1L, 10000L),
                "telegramUrl" to eff.telegramUrl.trim().take(250),
                "whatsappUrl" to eff.whatsappUrl.trim().take(250),
                "webPortalUrl" to eff.webPortalUrl.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("appConfig").document("billing").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishWebsite(
        userId: String,
        existingSiteId: String?,
        title: String,
        prompt: String,
        html: String,
        usesDatabase: Boolean
    ): Result<String> {
        val colPath = "publishedSites"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().ifBlank { "Rayanexo Site" }.take(140)
            val safePrompt = prompt.trim().ifBlank { "Website" }.take(4000)
            val safeHtml = html.take(450000)

            val docRef = if (!existingSiteId.isNullOrBlank()) {
                db.collection(colPath).document(existingSiteId)
            } else {
                db.collection(colPath).document()
            }

            if (!existingSiteId.isNullOrBlank()) {
                val updated = runCatching {
                    docRef.update(
                        mapOf(
                            "title" to safeTitle,
                            "prompt" to safePrompt,
                            "html" to safeHtml,
                            "usesDatabase" to usesDatabase,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (updated.isFailure) {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "title" to safeTitle,
                            "prompt" to safePrompt,
                            "html" to safeHtml,
                            "usesDatabase" to usesDatabase,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "prompt" to safePrompt,
                        "html" to safeHtml,
                        "usesDatabase" to usesDatabase,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, colPath)
            Result.failure(e)
        }
    }

    suspend fun querySiteData(siteId: String, colName: String): List<Pair<String, String>> {
        val col = colName.trim().ifBlank { "items" }.take(64)
        val snap = db.collection("publishedSites")
            .document(siteId)
            .collection("data")
            .whereEqualTo("col", col)
            .limit(100)
            .get()
            .await()
        return snap.documents
            .sortedByDescending { it.getTimestamp("createdAt")?.seconds ?: 0L }
            .mapNotNull { doc ->
                val payload = doc.getString("payload") ?: return@mapNotNull null
                doc.id to payload
            }
    }

    suspend fun addSiteData(siteId: String, colName: String, payloadJson: String): String {
        val col = colName.trim().ifBlank { "items" }.take(64)
        val docRef = db.collection("publishedSites").document(siteId).collection("data").document()
        docRef.set(
            mapOf(
                "col" to col,
                "payload" to payloadJson.take(50000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        return docRef.id
    }

    suspend fun updateSiteData(siteId: String, docId: String, colName: String, payloadJson: String) {
        val col = colName.trim().ifBlank { "items" }.take(64)
        val docRef = db.collection("publishedSites").document(siteId).collection("data").document(docId)
        val mergedJson = try {
            val snap = docRef.get().await()
            val prev = snap.getString("payload")?.let { org.json.JSONObject(it) } ?: org.json.JSONObject()
            val patch = org.json.JSONObject(payloadJson)
            val keys = patch.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                prev.put(k, patch.get(k))
            }
            prev.toString()
        } catch (_: Exception) {
            payloadJson
        }
        docRef.update(
            mapOf(
                "col" to col,
                "payload" to mergedJson.take(50000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteSiteData(siteId: String, docId: String) {
        db.collection("publishedSites").document(siteId).collection("data").document(docId)
            .delete()
            .await()
    }
}
