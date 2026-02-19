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
    fun `isValidIpv4 accepts 192 168 1 100`() {
        assertTrue(validator.isValidIpv4("192.168.1.100"))
    }

    @Test
    fun `isValidIpv4 accepts 0 0 0 0`() {
        assertTrue(validator.isValidIpv4("0.0.0.0"))
    }

    @Test
    fun `isValidIpv4 accepts 255 255 255 255`() {
        assertTrue(validator.isValidIpv4("255.255.255.255"))
    }

    @Test
    fun `isValidIpv4 accepts 1 2 3 4`() {
        assertTrue(validator.isValidIpv4("1.2.3.4"))
    }

    @Test
    fun `isValidIpv4 rejects empty`() {
        assertFalse(validator.isValidIpv4(""))
    }

    @Test
    fun `isValidIpv4 rejects three parts`() {
        assertFalse(validator.isValidIpv4("192.168.1"))
    }

    @Test
    fun `isValidIpv4 rejects five parts`() {
        assertFalse(validator.isValidIpv4("192.168.1.1.1"))
    }

    @Test
    fun `isValidIpv4 rejects out of range octet`() {
        assertFalse(validator.isValidIpv4("256.1.1.1"))
    }

    @Test
    fun `isValidIpv4 rejects empty octet`() {
        assertFalse(validator.isValidIpv4("1..1.1"))
    }

    @Test
    fun `isValidIpv4 rejects non numeric`() {
        assertFalse(validator.isValidIpv4("a.b.c.d"))
    }

    @Test
    fun `isValidIpv4 rejects leading zero first octet`() {
        assertFalse(validator.isValidIpv4("01.2.3.4"))
    }

    @Test
    fun `isValidIpv4 rejects leading zero second octet`() {
        assertFalse(validator.isValidIpv4("1.02.3.4"))
    }

    @Test
    fun `isValidIpv4 rejects leading zero third octet`() {
        assertFalse(validator.isValidIpv4("1.2.003.4"))
    }

    @Test
    fun `parsePort accepts 1`() {
        assertEquals(1, validator.parsePort("1"))
    }

    @Test
    fun `parsePort accepts 30002`() {
        assertEquals(DEFAULT_ROBOT_PORT, validator.parsePort(DEFAULT_ROBOT_PORT.toString()))
    }

    @Test
    fun `parsePort accepts 65535`() {
        assertEquals(MAX_PORT, validator.parsePort(MAX_PORT.toString()))
    }

    @Test
    fun `parsePort rejects empty`() {
        assertNull(validator.parsePort(""))
    }

    @Test
    fun `parsePort rejects 0`() {
        assertNull(validator.parsePort("0"))
    }

    @Test
    fun `parsePort rejects 65536`() {
        assertNull(validator.parsePort("65536"))
    }

    @Test
    fun `parsePort rejects negative`() {
        assertNull(validator.parsePort("-1"))
    }

    @Test
    fun `parsePort rejects non numeric`() {
        assertNull(validator.parsePort("abc"))
    }
}
