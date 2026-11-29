package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.GameRoom
import com.example.model.RoomTake
import com.example.model.RoomVote
import com.example.model.SavedDub
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class FirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation" }
        val docRef = db.collection("users").document(uid)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<UserProfile> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val profile = existing.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(id = uid, userId = uid, displayName = displayName)
                Result.success(profile)
            } else {
                val safeName = displayName.trim().ifBlank { "Dub Star" }.take(40)
                val colors = listOf("#FF3D68", "#00E5FF", "#FFB800", "#10B981", "#A855F7")
                val avatarColor = colors[(uid.hashCode() and 0x7FFFFFFF) % colors.size]
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredLang" to "ar",
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "avatarColor" to avatarColor,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        displayName = safeName,
                        preferredLang = "ar",
                        gamesPlayed = 0L,
                        wins = 0L,
                        avatarColor = avatarColor
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLang(lang: String): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            require(lang == "ar" || lang == "en") { "Invalid lang" }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "preferredLang" to lang,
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

    suspend fun incrementUserStats(won: Boolean): Result<Unit> {
        var docPath = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "gamesPlayed" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (won) {
                updates["wins"] = FieldValue.increment(1L)
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Saved Dubs ---

    fun observeSavedDubs(userId: String): Flow<List<SavedDub>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user savedDubs query" }
        val colRef = db.collection("users").document(uid).collection("savedDubs")
        emitAll(
            colRef.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedDub::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, colRef.path, uid)
                    throw error
                }
        )
    }

    suspend fun saveDub(
        title: String,
        sceneId: String,
        sceneTitle: String,
        mode: String,
        effectSummary: String,
        durationMs: Long,
        audioChunks: List<String>,
        lineLabels: List<String>,
        lineEffects: List<String>
    ): Result<Unit> {
        var docPath = "users/unauthenticated/savedDubs"
        return try {
            val uid = requireUserId()
            require(audioChunks.isNotEmpty() && audioChunks.size <= 6)
            require(lineLabels.size == audioChunks.size && lineEffects.size == audioChunks.size)
            val docRef = db.collection("users").document(uid).collection("savedDubs").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { sceneTitle }.take(60),
                "sceneId" to sceneId.take(64),
                "sceneTitle" to sceneTitle.take(80),
                "mode" to mode,
                "effectSummary" to effectSummary.take(60),
                "durationMs" to durationMs.coerceIn(200L, 180000L),
                "audioChunks" to audioChunks,
                "lineLabels" to lineLabels.map { it.take(80) },
                "lineEffects" to lineEffects.map { it.take(24) },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameSavedDub(dubId: String, newTitle: String): Result<Unit> {
        var docPath = "users/unauthenticated/savedDubs/$dubId"
        return try {
            val uid = requireUserId()
            val clean = newTitle.trim().take(60)
            require(clean.isNotEmpty() && dubId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("savedDubs").document(dubId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to clean,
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

    suspend fun deleteSavedDub(dubId: String): Result<Unit> {
        var docPath = "users/unauthenticated/savedDubs/$dubId"
        return try {
            val uid = requireUserId()
            require(dubId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("savedDubs").document(dubId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Multiplayer Rooms ---

    fun observeActiveRooms(userId: String): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val query = db.collection("rooms").whereArrayContains("memberUids", uid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameRoom::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: com.google.firebase.Timestamp(0, 0) }
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, "rooms", uid)
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<GameRoom?> = flow {
        val uid = requireUserId()
        val cleanCode = roomCode.trim().uppercase()
        require(cleanCode.isNotBlank())
        val docRef = db.collection("rooms").document(cleanCode)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.GET, docRef.path, uid)
                    throw error
                }
        )
    }

    fun observeRoomTakes(roomCode: String, userId: String): Flow<List<RoomTake>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val cleanCode = roomCode.trim().uppercase()
        val path = "rooms/$cleanCode/takes"
        val query = db.collection("rooms").document(cleanCode)
            .collection("takes")
            .whereArrayContains("memberUids", uid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoomTake::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRoomVotes(roomCode: String, userId: String): Flow<List<RoomVote>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val cleanCode = roomCode.trim().uppercase()
        val path = "rooms/$cleanCode/votes"
        val query = db.collection("rooms").document(cleanCode)
            .collection("votes")
            .whereArrayContains("memberUids", uid)
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RoomVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    unwrapAndLog(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createRoom(
        mode: String,
        sceneId: String,
        roundSeconds: Long,
        displayName: String
    ): Result<String> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            val code = (1..6).map { chars.random() }.joinToString("")
            val docRef = db.collection("rooms").document(code)
            docPath = docRef.path
            val payload = mapOf(
                "code" to code,
                "hostId" to uid,
                "mode" to mode,
                "sceneId" to sceneId.take(64),
                "status" to "LOBBY",
                "roundSeconds" to roundSeconds.coerceIn(30L, 180L),
                "showcaseIndex" to 0L,
                "winnerUid" to "",
                "memberUids" to listOf(uid),
                "memberNames" to listOf(displayName.trim().ifBlank { "Host" }.take(40)),
                "memberRoles" to listOf(0L),
                "memberSubmitted" to listOf(false),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(roomCode: String, displayName: String): Result<String> {
        val cleanCode = roomCode.trim().uppercase().filter { it.isLetterOrDigit() }
        var docPath = "rooms/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.length in 4..12) { "Invalid room code" }
            val docRef = db.collection("rooms").document(cleanCode)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalArgumentException("Room $cleanCode not found"))
            }
            val room = snapshot.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Invalid room data"))

            if (uid in room.memberUids) {
                return Result.success(cleanCode)
            }
            if (room.status != "LOBBY") {
                return Result.failure(IllegalStateException("Game already started"))
            }
            if (room.memberUids.size >= 8) {
                return Result.failure(IllegalStateException("Room is full (max 8 players)"))
            }

            val nextUids = room.memberUids + uid
            val nextNames = room.memberNames + displayName.trim().ifBlank { "Player" }.take(40)
            val nextRoles = room.memberRoles + (room.memberUids.size % 2).toLong()
            val nextSubmitted = room.memberSubmitted + false

            docRef.update(
                mapOf(
                    "memberUids" to nextUids,
                    "memberNames" to nextNames,
                    "memberRoles" to nextRoles,
                    "memberSubmitted" to nextSubmitted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomCode: String,
        mode: String,
        sceneId: String,
        roundSeconds: Long
    ): Result<Unit> {
        val cleanCode = roomCode.trim().uppercase()
        val docPath = "rooms/$cleanCode"
        return try {
            requireUserId()
            db.collection("rooms").document(cleanCode).update(
                mapOf(
                    "mode" to mode,
                    "sceneId" to sceneId,
                    "roundSeconds" to roundSeconds.coerceIn(30L, 180L),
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

    suspend fun selectPlayerRole(room: GameRoom, roleIndex: Long): Result<Unit> {
        val docPath = "rooms/${room.code}"
        return try {
            val uid = requireUserId()
            val idx = room.memberUids.indexOf(uid)
            require(idx >= 0) { "Not in room" }
            val nextRoles = room.memberRoles.toMutableList()
            nextRoles[idx] = roleIndex.coerceIn(0L, 3L)
            db.collection("rooms").document(room.code).update(
                mapOf(
                    "memberRoles" to nextRoles,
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

    suspend fun startRoomRecording(room: GameRoom): Result<Unit> {
        val docPath = "rooms/${room.code}"
        return try {
            val uid = requireUserId()
            require(room.hostId == uid)
            db.collection("rooms").document(room.code).update(
                mapOf(
                    "status" to "RECORDING",
                    "showcaseIndex" to 0L,
                    "memberSubmitted" to List(room.memberUids.size) { false },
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

    suspend fun uploadRoomTake(
        room: GameRoom,
        displayName: String,
        lineIndex: Long,
        roleIndex: Long,
        effect: String,
        audioB64: String,
        durationMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val takeId = "${uid}_$lineIndex"
        val docPath = "rooms/${room.code}/takes/$takeId"
        return try {
            val realUid = requireUserId()
            require(audioB64.isNotEmpty() && audioB64.length <= 180000)
            val docRef = db.collection("rooms").document(room.code).collection("takes").document(takeId)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "effect" to effect,
                        "audioB64" to audioB64,
                        "durationMs" to durationMs.coerceIn(200L, 30000L),
                        "roleIndex" to roleIndex.coerceIn(0L, 3L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "roomId" to room.code,
                        "userId" to realUid,
                        "displayName" to displayName.trim().ifBlank { "Player" }.take(40),
                        "lineIndex" to lineIndex.coerceIn(0L, 5L),
                        "roleIndex" to roleIndex.coerceIn(0L, 3L),
                        "effect" to effect,
                        "audioB64" to audioB64,
                        "durationMs" to durationMs.coerceIn(200L, 30000L),
                        "memberUids" to room.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markPlayerSubmitted(room: GameRoom): Result<Unit> {
        val docPath = "rooms/${room.code}"
        return try {
            val uid = requireUserId()
            val idx = room.memberUids.indexOf(uid)
            require(idx >= 0)
            val nextSubmitted = room.memberSubmitted.toMutableList()
            nextSubmitted[idx] = true
            db.collection("rooms").document(room.code).update(
                mapOf(
                    "memberSubmitted" to nextSubmitted,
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

    suspend fun advanceRoomStatus(
        roomCode: String,
        newStatus: String,
        showcaseIndex: Long = 0L,
        winnerUid: String = ""
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to newStatus,
                    "showcaseIndex" to showcaseIndex,
                    "winnerUid" to winnerUid,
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

    suspend fun castRoomVote(
        room: GameRoom,
        targetUid: String,
        reaction: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: "unauthenticated"
        val docPath = "rooms/${room.code}/votes/$uid"
        return try {
            val realUid = requireUserId()
            require(targetUid != realUid && targetUid.isNotBlank()) { "Cannot vote for yourself" }
            val docRef = db.collection("rooms").document(room.code).collection("votes").document(realUid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "targetUid" to targetUid,
                        "reaction" to reaction,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "roomId" to room.code,
                        "userId" to realUid,
                        "targetUid" to targetUid,
                        "reaction" to reaction,
                        "memberUids" to room.memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
