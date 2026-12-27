package com.northfield.glossmark.data.cloud

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.glossmark.BuildConfig
import com.northfield.glossmark.data.local.InspectionRepository
import com.northfield.glossmark.data.local.PreferencesRepository
import com.northfield.glossmark.domain.VehicleInspection
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class CloudAccountState(
    val isFirebaseConfigured: Boolean = false,
    val isSignedIn: Boolean = false,
    val userUid: String? = null,
    val userEmail: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val statusMessage: String? = null,
)

interface CloudSyncRepository {
    val accountState: StateFlow<CloudAccountState>

    suspend fun signInWithGoogle(activity: Activity)

    suspend fun signOut()

    suspend fun syncNow()

    fun clearStatusMessage()
}

class FirebaseTenantCloudSyncRepository(
    context: Context,
    private val inspectionRepository: InspectionRepository,
    private val preferencesRepository: PreferencesRepository,
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _accountState = MutableStateFlow(CloudAccountState())
    override val accountState: StateFlow<CloudAccountState> = _accountState.asStateFlow()

    init {
        refreshConfigurationState()
    }

    private fun refreshConfigurationState() {
        val firebaseReady = runCatching { FirebaseApp.getApps(appContext).isNotEmpty() }.getOrDefault(false)
        val currentUser = if (firebaseReady) tenantAuthOrNull()?.currentUser else null
        _accountState.update {
            it.copy(
                isFirebaseConfigured = firebaseReady,
                isSignedIn = currentUser != null,
                userUid = currentUser?.uid,
                userEmail = currentUser?.email,
            )
        }
    }

    private fun tenantAuthOrNull(): FirebaseAuth? = runCatching {
        val app = FirebaseApp.getInstance()
        FirebaseAuth.getInstance(app).apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }
    }.getOrNull()

    private fun namedFirestoreOrNull(): FirebaseFirestore? = runCatching {
        val app = FirebaseApp.getInstance()
        FirebaseFirestore.getInstance(app, BuildConfig.FIRESTORE_DATABASE_ID)
    }.getOrNull()

    override suspend fun signInWithGoogle(activity: Activity) {
        val auth = tenantAuthOrNull()
        val webClientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (auth == null || webClientIdRes == 0) {
            _accountState.update {
                it.copy(
                    statusMessage = "Cloud sync is disabled in offline/unprovisioned builds. Local storage remains 100% active.",
                )
            }
            return
        }

        _accountState.update { it.copy(isSyncing = true, statusMessage = null) }
        try {
            val webClientId = appContext.getString(webClientIdRes)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                _accountState.update {
                    it.copy(
                        isSyncing = false,
                        isSignedIn = user != null,
                        userUid = user?.uid,
                        userEmail = user?.email,
                        statusMessage = "Signed in to tenant ${BuildConfig.FIREBASE_TENANT_ID}.",
                    )
                }
            } else {
                _accountState.update {
                    it.copy(isSyncing = false, statusMessage = "Unsupported Google credential type.")
                }
            }
        } catch (e: NoCredentialException) {
            setSignInError("No Google account available: ${e.message ?: "sign in on device"}.")
        } catch (e: GoogleIdTokenParsingException) {
            setSignInError("Invalid Google ID token: ${e.message ?: "retry"}.")
        } catch (e: GetCredentialException) {
            setSignInError("Google Sign-In cancelled: ${e.message ?: "offline"}.")
        } catch (e: FirebaseException) {
            setSignInError("Firebase sign-in failed: ${e.message ?: "offline"}.")
        } catch (e: IOException) {
            setSignInError("Network unavailable: ${e.message ?: "offline"}.")
        }
    }

    private fun setSignInError(message: String) {
        _accountState.update { it.copy(isSyncing = false, statusMessage = message) }
    }

    override suspend fun signOut() {
        runCatching {
            tenantAuthOrNull()?.signOut()
            CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
        }
        _accountState.update {
            it.copy(
                isSignedIn = false,
                userUid = null,
                userEmail = null,
                statusMessage = "Signed out of cloud sync.",
            )
        }
    }

    override suspend fun syncNow() {
        val auth = tenantAuthOrNull()
        val firestore = namedFirestoreOrNull()
        val uid = auth?.currentUser?.uid
        if (auth == null || firestore == null || uid == null) {
            _accountState.update {
                it.copy(statusMessage = "Sign in with Google first to sync to Firestore (${BuildConfig.FIRESTORE_DATABASE_ID}).")
            }
            return
        }

        _accountState.update { it.copy(isSyncing = true, statusMessage = null) }
        withContext(Dispatchers.IO) {
            runCatching {
                val localRecords = inspectionRepository.inspections.first()
                val prefs = preferencesRepository.getSnapshot()
                val userRoot = firestore.collection("users").document(uid)

                userRoot.collection("preferences").document("studio").set(
                    mapOf(
                        "shopName" to prefs.shopName,
                        "techName" to prefs.techName,
                        "depthUnit" to prefs.depthUnit.name,
                        "defaultHourlyRateUsd" to prefs.defaultHourlyRateUsd,
                        "updatedEpochMs" to System.currentTimeMillis(),
                    ),
                ).await()

                val inspectionsCol = userRoot
                    .collection("records")
                    .document("vehicle_inspections")
                    .collection("items")

                localRecords.forEach { inspection ->
                    inspectionsCol.document(inspection.id).set(
                        mapOf(
                            "id" to inspection.id,
                            "vehicleTitle" to inspection.vehicleTitle,
                            "bodyStyle" to inspection.bodyStyle.name,
                            "updatedEpochMs" to inspection.updatedEpochMs,
                            "payloadJson" to json.encodeToString(inspection),
                        ),
                    ).await()
                }

                val remoteSnapshot = inspectionsCol.get().await()
                val merged = mutableMapOf<String, VehicleInspection>()
                localRecords.forEach { merged[it.id] = it }
                remoteSnapshot.documents.forEach { doc ->
                    val raw = doc.getString("payloadJson") ?: return@forEach
                    val remote = runCatching { json.decodeFromString<VehicleInspection>(raw) }.getOrNull() ?: return@forEach
                    val existing = merged[remote.id]
                    if (existing == null || remote.updatedEpochMs > existing.updatedEpochMs) {
                        merged[remote.id] = remote
                    }
                }
                inspectionRepository.saveAll(merged.values.toList())
                val syncTime = System.currentTimeMillis()
                preferencesRepository.setLastSyncedEpochMs(syncTime)
                syncTime
            }.onSuccess { syncTime ->
                _accountState.update {
                    it.copy(
                        isSyncing = false,
                        lastSyncedEpochMs = syncTime,
                        statusMessage = "Synced cleanly with Firestore (${BuildConfig.FIRESTORE_DATABASE_ID}).",
                    )
                }
            }.onFailure { err ->
                _accountState.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = "Cloud sync paused (offline or permission): ${err.message ?: "retry later"}.",
                    )
                }
            }
        }
    }

    override fun clearStatusMessage() {
        _accountState.update { it.copy(statusMessage = null) }
    }
}
