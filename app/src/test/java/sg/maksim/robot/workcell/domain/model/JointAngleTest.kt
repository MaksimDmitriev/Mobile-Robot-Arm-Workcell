package sg.maksim.robot.workcell.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JointAngleTest {
    @Test
    fun `inclusive limits and signed decimals are valid`() {
        for (text in listOf("-90", "90", "90.0", "-90.0", "0", "12.5", "-.5", ".5")) {
            assertTrue(text, JointAngle.acceptsInput(text))
            assertEquals(text.toFloat(), JointAngle.parse(text))
        }
    }

    @Test
    fun `out of range and malformed inputs cannot be submitted`() {
        for (text in listOf("90.01", "-90.01", "90.000000000000001", "NaN", "Infinity", "1e1", "a", "1.2.3")) {
            assertFalse(text, JointAngle.acceptsInput(text))
            assertNull(text, JointAngle.parse(text))
        }
    }

    @Test
    fun `incomplete input allows typing but never submits`() {
        for (text in listOf("", "-", ".", "-.")) {
            assertTrue(text, JointAngle.acceptsInput(text))
            assertNull(text, JointAngle.parse(text))
        }
    }
}
