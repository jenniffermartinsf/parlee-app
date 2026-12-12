package com.parlee.app.data

import android.content.Context
import androidx.core.content.edit
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class Account(val name: String, val houseName: String, val email: String)

sealed interface LocalAuthResult {
    data class Success(val account: Account) : LocalAuthResult
    data class Error(val message: String) : LocalAuthResult
}

/**
 * Conta local (offline-first): fica só neste aparelho, com a senha guardada como hash
 * PBKDF2 + sal aleatório — nunca em texto puro. Quando houver backend, esta é a classe a trocar.
 */
class AccountRepository(context: Context) {

    private val prefs = context.getSharedPreferences("parlee_account", Context.MODE_PRIVATE)

    val currentAccount: Account?
        get() = if (prefs.getBoolean(KEY_LOGGED_IN, false)) storedAccount() else null

    val hasAccount: Boolean get() = prefs.contains(KEY_EMAIL)

    fun signUp(name: String, houseName: String, email: String, password: String): LocalAuthResult {
        val cleanName = name.trim()
        val cleanHouse = houseName.trim()
        val cleanEmail = email.trim().lowercase()
        when {
            cleanName.isEmpty() -> return LocalAuthResult.Error("Conta pra gente como você se chama.")
            cleanHouse.isEmpty() -> return LocalAuthResult.Error("Dê um nome para a sua casa.")
            !isValidEmail(cleanEmail) -> return LocalAuthResult.Error("Esse e-mail não parece válido.")
            password.length < MIN_PASSWORD -> return LocalAuthResult.Error("A senha precisa ter no mínimo $MIN_PASSWORD caracteres.")
        }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit {
            putString(KEY_NAME, cleanName)
            putString(KEY_HOUSE, cleanHouse)
            putString(KEY_EMAIL, cleanEmail)
            putString(KEY_SALT, salt.b64())
            putString(KEY_HASH, hash(password, salt).b64())
            putBoolean(KEY_LOGGED_IN, true)
        }
        return LocalAuthResult.Success(storedAccount()!!)
    }

    fun signIn(email: String, password: String): LocalAuthResult {
        val account = storedAccount() ?: return LocalAuthResult.Error("Nenhuma conta neste aparelho. Toque em Criar conta.")
        val salt = prefs.getString(KEY_SALT, null)?.unb64()
        val expected = prefs.getString(KEY_HASH, null)?.unb64()
        val ok = salt != null && expected != null &&
            email.trim().lowercase() == account.email &&
            java.security.MessageDigest.isEqual(hash(password, salt), expected)
        if (!ok) return LocalAuthResult.Error("E-mail ou senha não conferem.")
        prefs.edit { putBoolean(KEY_LOGGED_IN, true) }
        return LocalAuthResult.Success(account)
    }

    fun signOut() = prefs.edit { putBoolean(KEY_LOGGED_IN, false) }

    fun isRegisteredEmail(email: String): Boolean = storedAccount()?.email == email.trim().lowercase()

    private fun storedAccount(): Account? {
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        return Account(prefs.getString(KEY_NAME, "").orEmpty(), prefs.getString(KEY_HOUSE, "").orEmpty(), email)
    }

    private fun hash(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.b64(): String = Base64.getEncoder().encodeToString(this)
    private fun String.unb64(): ByteArray = Base64.getDecoder().decode(this)

    companion object {
        const val MIN_PASSWORD = 8
        private const val ITERATIONS = 120_000
        private const val KEY_NAME = "name"
        private const val KEY_HOUSE = "house"
        private const val KEY_EMAIL = "email"
        private const val KEY_SALT = "salt"
        private const val KEY_HASH = "hash"
        private const val KEY_LOGGED_IN = "logged_in"

        fun isValidEmail(email: String) = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(email.trim())
    }
}
