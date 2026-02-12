package sg.maksim.robot.workcell.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultConnectionSettingsValidatorTest {
    private companion object {
        private const val DEFAULT_ROBOT_PORT = 30_002
        private const val MAX_PORT = DefaultConnectionSettingsValidator.PORT_MAX
    }

    private val validator: ConnectionSettingsValidator = DefaultConnectionSettingsValidator()

    @Test
    fun isValidIpv4_accepts_192_168_1_100() {
        assertTrue(validator.isValidIpv4("192.168.1.100"))
    }

    @Test
    fun isValidIpv4_accepts_0_0_0_0() {
        assertTrue(validator.isValidIpv4("0.0.0.0"))
    }

    @Test
    fun isValidIpv4_accepts_255_255_255_255() {
        assertTrue(validator.isValidIpv4("255.255.255.255"))
    }

    @Test
    fun isValidIpv4_accepts_1_2_3_4() {
        assertTrue(validator.isValidIpv4("1.2.3.4"))
    }

    @Test
    fun isValidIpv4_rejects_empty() {
        assertFalse(validator.isValidIpv4(""))
    }

    @Test
    fun isValidIpv4_rejects_threeParts() {
        assertFalse(validator.isValidIpv4("192.168.1"))
    }

    @Test
    fun isValidIpv4_rejects_fiveParts() {
        assertFalse(validator.isValidIpv4("192.168.1.1.1"))
    }

    @Test
    fun isValidIpv4_rejects_outOfRangeOctet() {
        assertFalse(validator.isValidIpv4("256.1.1.1"))
    }

    @Test
    fun isValidIpv4_rejects_emptyOctet() {
        assertFalse(validator.isValidIpv4("1..1.1"))
    }

    @Test
    fun isValidIpv4_rejects_nonNumeric() {
        assertFalse(validator.isValidIpv4("a.b.c.d"))
    }

    @Test
    fun isValidIpv4_rejects_leadingZero_firstOctet() {
        assertFalse(validator.isValidIpv4("01.2.3.4"))
    }

    @Test
    fun isValidIpv4_rejects_leadingZero_secondOctet() {
        assertFalse(validator.isValidIpv4("1.02.3.4"))
    }

    @Test
    fun isValidIpv4_rejects_leadingZero_thirdOctet() {
        assertFalse(validator.isValidIpv4("1.2.003.4"))
    }

    @Test
    fun parsePort_accepts_1() {
        assertEquals(1, validator.parsePort("1"))
    }

    @Test
    fun parsePort_accepts_30002() {
        assertEquals(DEFAULT_ROBOT_PORT, validator.parsePort(DEFAULT_ROBOT_PORT.toString()))
    }

    @Test
    fun parsePort_accepts_65535() {
        assertEquals(MAX_PORT, validator.parsePort(MAX_PORT.toString()))
    }

    @Test
    fun parsePort_rejects_empty() {
        assertNull(validator.parsePort(""))
    }

    @Test
    fun parsePort_rejects_0() {
        assertNull(validator.parsePort("0"))
    }

    @Test
    fun parsePort_rejects_65536() {
        assertNull(validator.parsePort("65536"))
    }

    @Test
    fun parsePort_rejects_negative() {
        assertNull(validator.parsePort("-1"))
    }

    @Test
    fun parsePort_rejects_nonNumeric() {
        assertNull(validator.parsePort("abc"))
    }
}
