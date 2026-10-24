package sg.maksim.robot.workcell.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JointAngleTest {
    @Test
    fun `inclusive limits and signed decimals are valid`() {
        val inputs =
            listOf(
                "-90",
                "90",
                "90.0",
                "-90.0",
                "0",
                "12.5",
                "-.5",
                ".5",
                "00090.000",
                "-00090.000",
                "000.5",
                "0000000000000000000000000000000",
            )
        for (text in inputs) {
            assertTrue(JointAngle.acceptsInput(text), text)
            assertEquals(text.toFloat(), JointAngle.parse(text))
        }
    }

    @Test
    fun `out of range and malformed inputs cannot be submitted`() {
        val inputs =
            listOf(
                "90.01",
                "-90.01",
                "90.000000000000001",
                "-90.000000000000001",
                "00090.000000000000001",
                "999999999999999999999999",
                "NaN",
                "Infinity",
                "1e1",
                "a",
                "1.2.3",
            )
        for (text in inputs) {
            assertFalse(JointAngle.acceptsInput(text), text)
            assertNull(JointAngle.parse(text), text)
        }
    }

    @Test
    fun `incomplete input allows typing but never submits`() {
        for (text in listOf("", "-", ".", "-.")) {
            assertTrue(JointAngle.acceptsInput(text), text)
            assertNull(JointAngle.parse(text), text)
        }
    }
}
