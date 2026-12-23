package sg.maksim.robot.workcell.data

import android.util.AtomicFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class RobotPairingStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val backingFile by lazy { File(temp.root, "robot-pairing") }
    private val file by lazy {
        mock(AtomicFile::class.java).also { atomicFile ->
            `when`(atomicFile.baseFile).thenReturn(backingFile)
            `when`(atomicFile.readFully()).thenAnswer { backingFile.readBytes() }
            `when`(atomicFile.startWrite()).thenAnswer { backingFile.outputStream() }
            doAnswer { invocation -> invocation.getArgument<FileOutputStream>(0).close() }
                .`when`(atomicFile).finishWrite(any(FileOutputStream::class.java))
        }
    }

    private var key: SecretKey? = null

    @Test
    fun tokenIsEncryptedAndReusedAcrossStoreInstances() =
        runBlocking {
            val token = newStore().token()
            assertTrue(token.matches(Regex("[0-9a-f]{64}")))
            assertTrue(backingFile.readBytes().isNotEmpty())
            assertTrue(!backingFile.readBytes().decodeToString().contains(token))
            assertEquals(token, newStore().token())
            val expectedDigest = MessageDigest.getInstance("SHA-256").digest(token.encodeToByteArray()).toHexString()
            assertEquals(expectedDigest, newStore().digest())
        }

    @Test
    fun missingKeyCreatesNewPairingEvenWhenOldCiphertextExists() =
        runBlocking {
            val previousToken = newStore().token()
            key = null
            val replacement = newStore().token()
            assertNotEquals(previousToken, replacement)
            assertEquals(replacement, newStore().token())
        }

    @Test
    fun alteredCiphertextFailsAuthentication() {
        runBlocking { newStore().token() }
        val encrypted = backingFile.readBytes()
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        backingFile.writeBytes(encrypted)

        val failure = assertThrows(IOException::class.java) { runBlocking { newStore().token() } }
        assertEquals("Could not open robot pairing on this phone.", failure.message)
    }

    private fun newStore() =
        RobotPairingStore(file, { key }) {
            KeyGenerator.getInstance("AES").generateKey().also { key = it }
        }
}
