package sg.maksim.robot.workcell

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

@Suppress("MagicNumber")
class RobotJointHttpTest {
    @Test
    fun sendsAngleBatchWithEmptyAcknowledgmentThenReadsCombinedState() =
        runBlocking {
            TestRobotServer().use { robot ->
                robot.acknowledge()
                robot.reply()

                val state = robot.source.setJointAngles(robot.settings, mapOf("J6" to 12.5f, "J3" to 23.5f))

                val command = robot.awaitRequest("POST", "/joints/angles")
                assertEquals("""{"J6":12.5,"J3":23.5}""", command.body.readUtf8())
                robot.awaitRequest("GET", "/state")
                assertEquals(12.51f, state.jointAnglesDegrees["J6"])
            }
        }
}
