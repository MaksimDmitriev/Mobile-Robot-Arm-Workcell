package sg.maksim.robot.workcell.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.DashboardSettings
import java.io.File
import kotlin.io.path.createTempDirectory

class DashboardPreferencesImplTest {
    @Test
    fun `dashboard defaults to configured default`() =
        runBlocking {
            val prefs = DashboardPreferencesImpl(newDataStore("dashboard-default"))

            assertEquals(DashboardSettings.DEFAULT, prefs.dashboard.first())
        }

    @Test
    fun `setDashboard persists and emits stored settings`() =
        runBlocking {
            val prefs = DashboardPreferencesImpl(newDataStore("dashboard-set"))
            val updated = DashboardSettings(ipAddress = "192.168.1.20", port = 3002)

            prefs.setDashboard(updated)

            assertEquals(updated, prefs.dashboard.first())
        }

    @Test
    fun `baseUrl combines address and port`() {
        assertEquals("https://192.168.1.100:8443", DashboardSettings.DEFAULT.baseUrl)
    }

    private fun newDataStore(name: String): DataStore<Preferences> {
        val dir = createTempDirectory("robot-workcell-tests").toFile().apply { deleteOnExit() }
        val file = File(dir, "$name.preferences_pb").apply { deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }
}
