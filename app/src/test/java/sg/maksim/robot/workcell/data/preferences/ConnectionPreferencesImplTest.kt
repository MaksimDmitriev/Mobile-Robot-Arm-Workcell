package sg.maksim.robot.workcell.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.RobotConnectionSettings
import java.io.File
import kotlin.io.path.createTempDirectory

class ConnectionPreferencesImplTest {
    @Test
    fun connection_defaultsToConfiguredDefault() =
        runBlocking {
            val prefs = ConnectionPreferencesImpl(newDataStore("connection-default"))

            val connection = prefs.connection.first()

            assertEquals(RobotConnectionSettings.DEFAULT, connection)
        }

    @Test
    fun setConnection_persistsAndEmitsStoredConnection() =
        runBlocking {
            val prefs = ConnectionPreferencesImpl(newDataStore("connection-set"))
            val updated = RobotConnectionSettings(ipAddress = "10.0.0.9", port = 32001)

            prefs.setConnection(updated)

            assertEquals(updated, prefs.connection.first())
        }

    private fun newDataStore(name: String): DataStore<Preferences> {
        val dir = createTempDirectory("robot-workcell-tests").toFile().apply { deleteOnExit() }
        val file = File(dir, "$name.preferences_pb").apply { deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }
}
