package com.focusreminders.agent

import androidx.appfunctions.AppFunctionSerializable

@AppFunctionSerializable(isDescribedByKDoc = true)
data class CreatedReminder(
    val id: Long,
    val title: String,
    val triggerAtEpochMillis: Long,
)

@AppFunctionSerializable(isDescribedByKDoc = true)
data class CreatedNote(
    val id: Long,
    val title: String,
    val details: String,
)