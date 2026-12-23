package sg.maksim.robot.workcell.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

private const val KEY_ALIAS = "robot_pairing_v1"
private const val CIPHER = "AES/GCM/NoPadding"
private const val NONCE_BYTES = 12
private const val TAG_BITS = 128
private const val TOKEN_BYTES = 32
private const val AES_KEY_BITS = 256

@Singleton
class RobotPairingStore internal constructor(
    private val file: AtomicFile,
    private val loadKey: () -> SecretKey?,
    private val createKey: () -> SecretKey,
) {
    @Inject
    constructor(context: Context) : this(
        AtomicFile(File(context.noBackupFilesDir, "robot-pairing")),
        ::loadAndroidKey,
        ::createAndroidKey,
    )

    suspend fun token(): String =
        withContext(Dispatchers.IO) {
            try {
                getOrCreateToken()
            } catch (exception: GeneralSecurityException) {
                throw IOException("Could not open robot pairing on this phone.", exception)
            }
        }

    suspend fun digest(): String {
        val bytes = token().encodeToByteArray()
        return MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
    }

    @Synchronized
    private fun getOrCreateToken(): String {
        val existingKey = loadKey()
        if (existingKey != null && file.baseFile.exists()) {
            val encrypted = file.readFully()
            val cipher = Cipher.getInstance(CIPHER)
            cipher.init(Cipher.DECRYPT_MODE, existingKey, GCMParameterSpec(TAG_BITS, encrypted, 0, NONCE_BYTES))
            return cipher.doFinal(encrypted, NONCE_BYTES, encrypted.size - NONCE_BYTES).decodeToString()
        }

        val key = existingKey ?: createKey()
        val randomBytes = ByteArray(TOKEN_BYTES).also(SecureRandom()::nextBytes)
        val token = randomBytes.toHexString()
        val cipher = Cipher.getInstance(CIPHER).apply { init(Cipher.ENCRYPT_MODE, key) }
        val encrypted = cipher.iv + cipher.doFinal(token.encodeToByteArray())
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
        } catch (exception: IOException) {
            file.failWrite(stream)
            throw exception
        }
        return token
    }
}

private fun loadAndroidKey(): SecretKey? {
    val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
}

private fun createAndroidKey(): SecretKey =
    KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
        val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, purposes)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_BITS)
                .build(),
        )
        generateKey()
    }
