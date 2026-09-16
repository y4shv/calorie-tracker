package com.personal.calorietracker.data.datastore

import java.time.LocalTime

enum class ReminderType(val label: String, val defaultHour: Int, val defaultMinute: Int) {
    BREAKFAST("Breakfast reminder", 9, 0),
    LUNCH("Lunch reminder", 13, 30),
    DINNER("Dinner reminder", 20, 0),
    WEIGH_IN("Morning weigh-in", 7, 30),
    EVENING_SUMMARY("Evening summary", 21, 0),
    PROTEIN_NUDGE("Protein nudge", 17, 0),
}

data class Reminder(
    val type: ReminderType,
    val enabled: Boolean = false,
    val hour: Int = type.defaultHour,
    val minute: Int = type.defaultMinute,
) {
    val time: LocalTime get() = LocalTime.of(hour, minute)
}

data class ReminderSettings(
    val reminders: List<Reminder> = ReminderType.entries.map { Reminder(it) },
) {
    fun of(type: ReminderType): Reminder = reminders.first { it.type == type }
}
