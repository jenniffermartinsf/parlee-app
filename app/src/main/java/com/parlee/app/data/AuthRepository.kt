package com.parlee.app.data

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.parlee.app.data.house.HouseRepository
import com.parlee.app.data.model.UserProfile
import com.parlee.app.data.remote.toUserProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await

/** Em que ponto a pessoa está: sem conta, com conta e sem casa, ou pronta para usar o app. */
sealed interface SessionState {
    data object Loading : SessionState
    data object SignedOut : SessionState

    /** Com conta, mas o perfil ainda não veio do servidor e não há cache usável: sem internet. */
    data object Offline : SessionState
    data class NeedsHouse(val profile: UserProfile) : SessionState
    data class Ready(val profile: UserProfile, val houseId: String) : SessionState
}

/** Decide o estado da sessão a partir de um snapshot de `users/{uid}`. `null` = não emitir nada. */
internal object SessionStates {
    fun from(
        exists: Boolean,
        isFromCache: Boolean,
        hasPendingWrites: Boolean,
        profile: UserProfile?,
        fallback: UserProfile,
    ): SessionState? {
        // Escrita local ainda não confirmada (ex.: acabou de criar a casa): os listeners da casa
        // chegariam ao servidor antes do lote e seriam recusados para sempre. Espera a confirmação.
        if (hasPendingWrites) return null
        // Sem cache e sem rede: continua em Loading em vez de pedir uma casa.
        if (!exists && isFromCache) return null
        val resolved = profile ?: fallback
        val houseId = resolved.houseId
        return if (houseId != null) SessionState.Ready(resolved, houseId) else SessionState.NeedsHouse(resolved)
    }

    /** Sem resposta do servidor nesse prazo (e nada no cache), a tela mostra "Sem internet". */
    const val OFFLINE_AFTER_MILLIS = 10_000L

    /**
     * Transforma as decisões de [from] (`null` = esperando o servidor) em estados. Se nenhum estado
     * chegar em [timeoutMillis], emite [SessionState.Offline]; a casa continua sem abrir até o
     * servidor confirmar, e quando ele confirma o estado certo vem sozinho. Depois do primeiro
     * estado, uma espera (escrita pendente com rede) não vira Offline: a tela fica onde estava.
     */
    fun awaitServer(decisions: Flow<SessionState?>, timeoutMillis: Long = OFFLINE_AFTER_MILLIS): Flow<SessionState> =
        channelFlow {
            val lock = Mutex()
            var decided = false
            val timer = launch {
                delay(timeoutMillis)
                lock.withLock { if (!decided) send(SessionState.Offline) }
            }
            decisions.collect { decision ->
                if (decision == null) return@collect
                lock.withLock {
                    decided = true
                    timer.cancel()
                    send(decision)
                }
            }
        }
}

/** Resultado das ações de conta. O perfil chega pelo [AuthRepository.session], não aqui. */
sealed interface AuthResult {
    data object Success : AuthResult
    data class Error(val message: String) : AuthResult
}

/**
 * Conta no Firebase Auth (e-mail e senha ou Google) com o perfil em `users/{uid}`.
 * Substitui a conta local antiga (só neste aparelho).
 */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val houses: HouseRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private fun userDoc(uid: String) = firestore.collection("users").document(uid)

    /** Cada valor novo reinicia a espera pelo perfil ("Tentar de novo" na tela Sem internet). */
    private val retries = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val session: Flow<SessionState> = authUser()
        .distinctUntilChanged { old, new -> old?.uid == new?.uid }
        .combine(retries) { user, _ -> user }
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(SessionState.SignedOut)
            } else {
                SessionStates.awaitServer(profileState(user)).onStart { emit(SessionState.Loading) }
            }
        }
        .onStart { emit(SessionState.Loading) }
        .distinctUntilChanged()

    /** Volta a carregar e espera o servidor de novo. */
    fun retrySession() {
        retries.update { it + 1 }
    }

    suspend fun signUp(name: String, email: String, password: String): AuthResult {
        val cleanName = name.trim()
        val cleanEmail = email.trim().lowercase()
        validate(cleanEmail, password)?.let { return AuthResult.Error(it) }
        if (cleanName.isEmpty()) return AuthResult.Error("Conta pra gente como você se chama.")
        return runAuth {
            val user = auth.createUserWithEmailAndPassword(cleanEmail, password).await().user
                ?: return@runAuth AuthResult.Error(AuthErrors.GENERIC)
            user.updateProfile(userProfileChangeRequest { displayName = cleanName }).await()
            writeProfile(user.uid, cleanName, cleanEmail)
            AuthResult.Success
        }
    }

    suspend fun signIn(email: String, password: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) return AuthResult.Error("Esse e-mail não parece válido.")
        if (password.isEmpty()) return AuthResult.Error("Digite a sua senha.")
        return runAuth {
            val user = auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                ?: return@runAuth AuthResult.Error(AuthErrors.GENERIC)
            ensureProfile(user)
            AuthResult.Success
        }
    }

    /**
     * Login com Google pelo Credential Manager. O ID do cliente web vem do `google-services.json`
     * (`default_web_client_id`), que só existe depois de ativar o Google no console do Firebase.
     */
    suspend fun signInWithGoogle(activity: Activity): AuthResult {
        val clientIdRes = activity.resources.getIdentifier("default_web_client_id", "string", activity.packageName)
        if (clientIdRes == 0) return AuthResult.Error(GOOGLE_UNAVAILABLE)
        val googleOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(activity.getString(clientIdRes))
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleOption).build()

        val credential = try {
            CredentialManager.create(activity).getCredential(activity, request).credential
        } catch (e: GetCredentialCancellationException) {
            return AuthResult.Error("Login com Google cancelado.")
        } catch (e: NoCredentialException) {
            return AuthResult.Error("Nenhuma conta Google neste aparelho.")
        } catch (e: GetCredentialException) {
            return AuthResult.Error("Não deu para entrar com o Google agora. Tente de novo.")
        }
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return AuthResult.Error("Não deu para entrar com o Google agora. Tente de novo.")
        }
        val idToken = try {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } catch (e: GoogleIdTokenParsingException) {
            return AuthResult.Error("Não deu para entrar com o Google agora. Tente de novo.")
        }
        return runAuth {
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await().user
                ?: return@runAuth AuthResult.Error(AuthErrors.GENERIC)
            ensureProfile(user)
            AuthResult.Success
        }
    }

    suspend fun sendPasswordReset(email: String): AuthResult {
        val cleanEmail = email.trim().lowercase()
        if (!isValidEmail(cleanEmail)) return AuthResult.Error("Esse e-mail não parece válido.")
        return runAuth {
            auth.sendPasswordResetEmail(cleanEmail).await()
            AuthResult.Success
        }
    }

    fun signOut() = auth.signOut()

    /**
     * Sai da casa (apagando-a se for a última pessoa), apaga `users/{uid}` e a conta do Auth.
     * O Firebase só exclui com login recente; sem ele, nada é apagado e pede para entrar de novo.
     */
    suspend fun deleteAccount(): AuthResult {
        val user = auth.currentUser ?: return AuthResult.Error("Entre na sua conta para excluí-la.")
        val lastSignIn = user.metadata?.lastSignInTimestamp ?: 0L
        if (clock() - lastSignIn > RECENT_LOGIN_MILLIS) return AuthResult.Error(AuthErrors.RECENT_LOGIN)
        return runAuth {
            ServerCalls.withServer {
                // Do servidor: sem internet falha logo ("Sem internet") e nada é apagado.
                val houseId = userDoc(user.uid).get(Source.SERVER).await().getString("houseId")
                if (houseId != null) houses.leaveHouse(user.uid, houseId)
                userDoc(user.uid).delete().await()
                try {
                    user.delete().await()
                    AuthResult.Success
                } catch (e: FirebaseAuthRecentLoginRequiredException) {
                    AuthResult.Error(AuthErrors.RECENT_LOGIN)
                }
            }
        }
    }

    private fun authUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Observa `users/{uid}`, incluindo mudanças só de metadados, para saber quando o servidor
     * confirmou uma escrita local (ver [SessionStates]).
     */
    private fun profileState(user: FirebaseUser): Flow<SessionState?> = callbackFlow {
        val fallback = UserProfile(uid = user.uid, name = user.displayName.orEmpty(), email = user.email.orEmpty())
        val registration = userDoc(user.uid).addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> trySend(SessionState.NeedsHouse(fallback))
                snapshot == null -> Unit
                else -> trySend(
                    SessionStates.from(
                        exists = snapshot.exists(),
                        isFromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites(),
                        profile = snapshot.toUserProfile(),
                        fallback = fallback,
                    ),
                )
            }
        }
        awaitClose { registration.remove() }
    }

    private suspend fun ensureProfile(user: FirebaseUser) {
        if (userDoc(user.uid).get().await().exists()) return
        val email = user.email.orEmpty()
        val name = user.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
        writeProfile(user.uid, name, email)
    }

    private suspend fun writeProfile(uid: String, name: String, email: String) {
        userDoc(uid).set(
            mapOf("name" to name, "email" to email, "houseId" to null, "createdAt" to FieldValue.serverTimestamp()),
        ).await()
    }

    private fun validate(email: String, password: String): String? = when {
        !isValidEmail(email) -> "Esse e-mail não parece válido."
        password.length < MIN_PASSWORD -> "A senha precisa ter no mínimo $MIN_PASSWORD caracteres."
        else -> null
    }

    private suspend fun runAuth(block: suspend () -> AuthResult): AuthResult = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AuthResult.Error(AuthErrors.from(e))
    }

    companion object {
        const val MIN_PASSWORD = 8
        const val GOOGLE_UNAVAILABLE = "Login com Google ainda não está disponível."

        /** O Firebase pede login recente (cerca de 5 min) para excluir a conta. */
        private const val RECENT_LOGIN_MILLIS = 5 * 60 * 1000L

        fun isValidEmail(email: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())
    }
}
