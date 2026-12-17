package com.android.contacts.ui.interactions.callsubject.screen.model

internal sealed interface CallSubjectAction {
    data class SubjectChanged(
        val value: String,
    ) : CallSubjectAction

    data class HistorySubjectPicked(
        val subject: String,
    ) : CallSubjectAction

    data object CallClicked : CallSubjectAction

    data object Dismissed : CallSubjectAction
}
