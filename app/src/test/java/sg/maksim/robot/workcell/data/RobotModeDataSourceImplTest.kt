package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode

class RobotModeDataSourceImplTest {
    @Test
    fun `mode is always manual`() =
        runBlocking {
            val dataSource = RobotModeDataSourceImpl()

            dataSource.setMode(OperationMode.AUTO)
            assertEquals(OperationMode.MANUAL, dataSource.mode.first())
        }
}
