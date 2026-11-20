package sg.maksim.robot.workcell.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import sg.maksim.robot.workcell.domain.model.OperationMode
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings

class AppRepositoryImplTest {
    private val modeDataSource = mock(RobotModeDataSource::class.java)
    private val connectionPreferences = mock(ConnectionPreferences::class.java)
    private val dashboardPreferences = mock(DashboardPreferences::class.java)
    private val repository = AppRepositoryImpl(modeDataSource, connectionPreferences, dashboardPreferences)

    @Test
    fun `observeMode reflects changes from the mode data source`() =
        runBlocking {
            val mode = MutableStateFlow(OperationMode.MANUAL)
            `when`(modeDataSource.mode).thenReturn(mode)
            val observed = repository.observeMode()

            assertEquals(OperationMode.MANUAL, observed.first())
            mode.value = OperationMode.AUTO
            assertEquals(OperationMode.AUTO, observed.first())
        }

    @Test
    fun `observeConnectionSettings reflects changes from preferences`() =
        runBlocking {
            val settings = MutableStateFlow(RobotConnectionSettings.DEFAULT)
            `when`(connectionPreferences.connection).thenReturn(settings)
            val observed = repository.observeConnectionSettings()

            assertEquals(RobotConnectionSettings.DEFAULT, observed.first())
            settings.value = UPDATED_CONNECTION
            assertEquals(UPDATED_CONNECTION, observed.first())
        }

    @Test
    fun `setMode delegates to mode data source`() =
        runBlocking {
            repository.setMode(OperationMode.AUTO)

            verify(modeDataSource).setMode(OperationMode.AUTO)
        }

    @Test
    fun `setConnectionSettings delegates to connection preferences`() =
        runBlocking {
            repository.setConnectionSettings(UPDATED_CONNECTION)

            verify(connectionPreferences).setConnection(UPDATED_CONNECTION)
        }

    private companion object {
        val UPDATED_CONNECTION = RobotConnectionSettings(ipAddress = "10.0.0.2", port = 31000)
    }
}
