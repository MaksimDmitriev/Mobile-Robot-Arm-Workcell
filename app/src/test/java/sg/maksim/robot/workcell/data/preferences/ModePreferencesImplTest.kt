package sg.maksim.robot.workcell.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sg.maksim.robot.workcell.domain.model.OperationMode
import java.io.File
import kotlin.io.path.createTempDirectory

class ModePreferencesImplTest {
    @Test
    fun mode_defaultsToManual() =
        runBlocking {
            val prefs = ModePreferencesImpl(newDataStore("mode-default"))

            val mode = prefs.mode.first()

            assertEquals(OperationMode.MANUAL, mode)
        }

    @Test
    fun setMode_persistsAndEmitsStoredMode() =
        runBlocking {
            val prefs = ModePreferencesImpl(newDataStore("mode-set"))

            prefs.setMode(OperationMode.AUTO)

            assertEquals(OperationMode.AUTO, prefs.mode.first())
        }

    private fun newDataStore(name: String): DataStore<Preferences> {
        val dir = createTempDirectory("robot-workcell-tests").toFile().apply { deleteOnExit() }
        val file = File(dir, "$name.preferences_pb").apply { deleteOnExit() }
        return PreferenceDataStoreFactory.create(produceFile = { file })
    }
}
