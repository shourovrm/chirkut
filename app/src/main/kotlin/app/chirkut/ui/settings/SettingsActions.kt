package app.chirkut.ui.settings

import app.chirkut.settings.CleanupAge

/** Rows that lead to a screen outside the settings. */
data class PeopleActions(
    val onOpenProfile: () -> Unit = {},
    val onOpenSecurityCode: () -> Unit = {},
    val onOpenBlocked: () -> Unit = {}
)

data class CommunityActions(
    val onJoin: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onLeave: (communityName: String) -> Unit = {}
)

/** Rows that need the phone itself: its tones, its files and the move to a new phone. */
data class PhoneActions(
    val onMoveToNewPhone: () -> Unit = {},
    val onPickRingtone: () -> Unit = {},
    val onPickNotificationSound: () -> Unit = {},
    val onDeleteDownloads: (olderThan: CleanupAge) -> Unit = {},
    val onTestCall: () -> Unit = {}
)

data class AboutActions(val onOpenLicences: () -> Unit = {}, val onOpenSource: () -> Unit = {})

data class ReportActions(val onShowLastReport: () -> Unit = {}, val onSendNow: () -> Unit = {})

/** Everything the settings screens hand back to the rest of the app. */
data class SettingsActions(
    val people: PeopleActions = PeopleActions(),
    val communities: CommunityActions = CommunityActions(),
    val phone: PhoneActions = PhoneActions(),
    val about: AboutActions = AboutActions(),
    val reports: ReportActions = ReportActions()
)
