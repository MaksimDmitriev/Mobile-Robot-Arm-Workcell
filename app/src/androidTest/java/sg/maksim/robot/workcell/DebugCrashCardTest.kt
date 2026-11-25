package sg.maksim.robot.workcell

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import sg.maksim.robot.workcell.data.CrashReportStore
import sg.maksim.robot.workcell.data.CrashReportStoreImpl
import sg.maksim.robot.workcell.ui.theme.WorkcellTheme
import sg.maksim.robot.workcell.ui.view.main.screens.DebugCrashCard
import java.io.File

class DebugCrashCardTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun handledCoroutineExceptionSavesReportAndKeepsUiResponsive() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = CrashReportStoreImpl(File(context.filesDir, CrashReportStore.DIRECTORY_NAME).path)
        val existingReportIds = store.loadAll().map { it.clientReportId }.toSet()
        val message = mutableStateOf("Before crash")
        composeRule.setContent {
            WorkcellTheme {
                Column {
                    DebugCrashCard()
                    Text(message.value)
                }
            }
        }

        fun newTestReports() =
            store.loadAll().filter {
                it.clientReportId !in existingReportIds &&
                    it.stackTrace.contains("Test handled coroutine exception")
            }

        try {
            composeRule.onNodeWithText(context.getString(R.string.settings_handled_coroutine_exception)).performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) { newTestReports().isNotEmpty() }
            assertFalse(newTestReports().single().thread.startsWith("main "))
            composeRule.runOnIdle { message.value = "After crash" }
            composeRule.onNodeWithText("After crash").assertExists()
        } finally {
            store.delete(newTestReports())
        }
    }
}
