package com.focusreminders.agent

import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionInvalidArgumentException
import com.focusreminders.FocusRemindersApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@RequiresApi(36)
@AppFunctionServiceEntryPoint(
    serviceName = "FocusAgentAppFunctionService",
    appFunctionXmlFileName = "focus_agent_app_functions",
)
abstract class BaseFocusAgentAppFunctionService : AppFunctionService() {

    private val gateway: AgentDataGateway
        get() = (application as FocusRemindersApp).agentGateway

    /**
     * Creates a timed reminder with a loud alarm at the scheduled moment.
     * Use when the user wants to be notified at a specific time.
     *
     * @param title Short label for the reminder (required).
     * @param triggerAtEpochMillis When the alarm should fire, as UTC epoch milliseconds.
     *   Omit or pass 0 to schedule 30 minutes from now. If the time is in the past, the next day
     *   at the same clock time is used.
     * @return The saved reminder id, title, and trigger time.
     * @throws AppFunctionInvalidArgumentException When the title is blank.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addReminder(
        title: String,
        triggerAtEpochMillis: Long? = null,
    ): CreatedReminder = withContext(Dispatchers.IO) {
        runCatching {
            gateway.addReminder(title, triggerAtEpochMillis)
        }.getOrElse { error ->
            val message = error.message ?: "Could not save reminder."
            if (message.contains("required", ignoreCase = true)) {
                throw AppFunctionInvalidArgumentException(message)
            }
            throw error
        }
    }

    /**
     * Saves a note in the Notes tab (no alarm).
     * Use for lists, bullets, or text the user wants to keep without a notification.
     *
     * @param title Optional heading.
     * @param details Optional body; supports multiple lines and bullet lists.
     * @return The saved note id, title, and details.
     * @throws AppFunctionInvalidArgumentException When both title and details are empty.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun addNote(
        title: String? = null,
        details: String? = null,
    ): CreatedNote = withContext(Dispatchers.IO) {
        runCatching {
            gateway.addNote(title, details)
        }.getOrElse { error ->
            val message = error.message ?: "Could not save note."
            if (message.contains("Provide", ignoreCase = true) ||
                message.contains("empty", ignoreCase = true)
            ) {
                throw AppFunctionInvalidArgumentException(message)
            }
            throw error
        }
    }
}