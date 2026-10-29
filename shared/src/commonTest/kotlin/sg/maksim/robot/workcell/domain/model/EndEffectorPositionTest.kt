package sg.maksim.robot.workcell.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class EndEffectorPositionTest {
    @Test
    fun parsesSignedDecimalsAndZero() {
        assertEquals(
            expected = EndEffectorPosition(-5.5f, 0f, 18.25f),
            actual = EndEffectorPosition.parse("-5.5", "0", "18.25"),
        )
    }

    @Test
    fun leavesWorkspaceReachabilityToRobot() {
        assertEquals(
            expected = EndEffectorPosition(1000f, -1000f, 0f),
            actual = EndEffectorPosition.parse(x = "1000", y = "-1000", z = "0"),
        )
    }

    @Test
    fun incompleteInputCannotBeSubmitted() {
        assertNull(EndEffectorPosition.parse(x = "-", y = "0", z = "18"))
    }

    @Test
    fun nonFiniteInputCannotBeSubmitted() {
        assertNull(EndEffectorPosition.parse(x = "NaN", y = "0", z = "18"))
    }

    @Test
    fun constructionRejectsInfiniteCoordinates() {
        assertFailsWith<IllegalArgumentException> {
            EndEffectorPosition(
                x = 0f,
                y = Float.POSITIVE_INFINITY,
                z = 0f,
            )
        }
    }
}
