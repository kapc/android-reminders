package com.focusreminders

import android.app.Application
import com.focusreminders.agent.AgentDataGateway
import com.focusreminders.alert.ReminderNotifications

class FocusRemindersApp : Application() {
    val agentGateway: AgentDataGateway by lazy { AgentDataGateway(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.ensureChannel(this)
    }
}