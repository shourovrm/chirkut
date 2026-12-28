package app.chirkut.settings

import java.time.LocalTime
import java.time.format.DateTimeParseException

/**
 * Every setting that belongs to the phone, with the defaults of docs/settings.md.
 * An empty ownSkin follows the skin of each chat and the community; else it is a ChatSkin id.
 * A ringtone or sound is empty for the app's own tone, otherwise the address of a phone
 * tone. Quiet hours are stored as text such as 23:00.
 */
data class AppSettings(
    val disappearAfter: DisappearAfter = DisappearAfter.Off,
    val otherDisappearDays: Int = 1,
    val readMarks: Boolean = true,
    val sendWithEnter: Boolean = false,
    val linkPreviews: Boolean = true,
    val askBeforeOpeningLinks: Boolean = true,
    val downloadPhotos: DownloadWhen = DownloadWhen.OnWifi,
    val downloadFiles: DownloadWhen = DownloadWhen.Ask,
    val photoQuality: PhotoQuality = PhotoQuality.Smaller,
    val saveToGallery: Boolean = false,
    val removeMediaAfter: RemoveMediaAfter = RemoveMediaAfter.Never,
    val lowData: LowData = LowData.Never,
    val startVideoCameraOff: Boolean = false,
    val hideInternetAddress: Boolean = false,
    val ringtone: String = "",
    val vibrate: Boolean = true,
    val unknownCallers: UnknownCallers = UnknownCallers.Ring,
    val notifyMessages: Boolean = true,
    val notifyGroups: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    val notifyCalls: Boolean = true,
    val notificationSound: String = "",
    val notificationContent: NotificationContent = NotificationContent.NameAndMessage,
    val quietHours: Boolean = false,
    val quietFrom: LocalTime = LocalTime.parse("23:00"),
    val quietUntil: LocalTime = LocalTime.parse("07:00"),
    val ringInQuietHours: Boolean = true,
    val autostartGuideShown: Boolean = false,
    val lockScreenCallGuideShown: Boolean = false,
    val stayConnected: Boolean = false,
    val appLock: Boolean = false,
    val lockAfter: LockAfter = LockAfter.OneMinute,
    val blockScreenshots: Boolean = false,
    val profileVisibility: ProfileVisibility = ProfileVisibility.Everyone,
    val securityCodeAlerts: Boolean = true,
    val language: AppLanguage = AppLanguage.English,
    val theme: ThemeChoice = ThemeChoice.SameAsPhone,
    val textSize: TextSize = TextSize.Default,
    val ownSkin: String = "",
    val sendReports: Boolean = false,
    val askAfterCall: Boolean = true
) {
    fun toStored(): Map<String, String> =
        chatsStored() + callsStored() + notificationsStored() + privacyStored() +
            appearanceStored() + reportsStored()

    private fun chatsStored() = mapOf(
        "disappearAfter" to disappearAfter.name,
        "otherDisappearDays" to otherDisappearDays.toString(),
        "readMarks" to readMarks.toString(),
        "sendWithEnter" to sendWithEnter.toString(),
        "linkPreviews" to linkPreviews.toString(),
        "askBeforeOpeningLinks" to askBeforeOpeningLinks.toString(),
        "downloadPhotos" to downloadPhotos.name,
        "downloadFiles" to downloadFiles.name,
        "photoQuality" to photoQuality.name,
        "saveToGallery" to saveToGallery.toString(),
        "removeMediaAfter" to removeMediaAfter.name
    )

    private fun callsStored() = mapOf(
        "lowData" to lowData.name,
        "startVideoCameraOff" to startVideoCameraOff.toString(),
        "hideInternetAddress" to hideInternetAddress.toString(),
        "ringtone" to ringtone,
        "vibrate" to vibrate.toString(),
        "unknownCallers" to unknownCallers.name
    )

    private fun notificationsStored() = mapOf(
        "notifyMessages" to notifyMessages.toString(),
        "notifyGroups" to notifyGroups.toString(),
        "notifyAnnouncements" to notifyAnnouncements.toString(),
        "notifyCalls" to notifyCalls.toString(),
        "notificationSound" to notificationSound,
        "notificationContent" to notificationContent.name,
        "quietHours" to quietHours.toString(),
        "quietFrom" to quietFrom.toString(),
        "quietUntil" to quietUntil.toString(),
        "ringInQuietHours" to ringInQuietHours.toString(),
        "autostartGuideShown" to autostartGuideShown.toString(),
        "lockScreenCallGuideShown" to lockScreenCallGuideShown.toString(),
        "stayConnected" to stayConnected.toString()
    )

    private fun privacyStored() = mapOf(
        "appLock" to appLock.toString(),
        "lockAfter" to lockAfter.name,
        "blockScreenshots" to blockScreenshots.toString(),
        "profileVisibility" to profileVisibility.name,
        "securityCodeAlerts" to securityCodeAlerts.toString()
    )

    private fun appearanceStored() = mapOf(
        "language" to language.name,
        "theme" to theme.name,
        "textSize" to textSize.name,
        "ownSkin" to ownSkin
    )

    private fun reportsStored() = mapOf(
        "sendReports" to sendReports.toString(),
        "askAfterCall" to askAfterCall.toString()
    )

    companion object {
        /** A name that is not stored keeps its default. A stored value that is no choice fails. */
        fun fromStored(stored: Map<String, String>): AppSettings = AppSettings()
            .readChats(stored)
            .readCalls(stored)
            .readNotifications(stored)
            .readPrivacy(stored)
            .readAppearance(stored)
            .readReports(stored)
    }
}

private fun AppSettings.readChats(stored: Map<String, String>) = copy(
    disappearAfter = stored.choice("disappearAfter", disappearAfter),
    otherDisappearDays = stored.number("otherDisappearDays", otherDisappearDays),
    readMarks = stored.flag("readMarks", readMarks),
    sendWithEnter = stored.flag("sendWithEnter", sendWithEnter),
    linkPreviews = stored.flag("linkPreviews", linkPreviews),
    askBeforeOpeningLinks = stored.flag("askBeforeOpeningLinks", askBeforeOpeningLinks),
    downloadPhotos = stored.choice("downloadPhotos", downloadPhotos),
    downloadFiles = stored.choice("downloadFiles", downloadFiles),
    photoQuality = stored.choice("photoQuality", photoQuality),
    saveToGallery = stored.flag("saveToGallery", saveToGallery),
    removeMediaAfter = stored.choice("removeMediaAfter", removeMediaAfter)
)

private fun AppSettings.readCalls(stored: Map<String, String>) = copy(
    lowData = stored.choice("lowData", lowData),
    startVideoCameraOff = stored.flag("startVideoCameraOff", startVideoCameraOff),
    hideInternetAddress = stored.flag("hideInternetAddress", hideInternetAddress),
    ringtone = stored["ringtone"] ?: ringtone,
    vibrate = stored.flag("vibrate", vibrate),
    unknownCallers = stored.choice("unknownCallers", unknownCallers)
)

private fun AppSettings.readNotifications(stored: Map<String, String>) = copy(
    notifyMessages = stored.flag("notifyMessages", notifyMessages),
    notifyGroups = stored.flag("notifyGroups", notifyGroups),
    notifyAnnouncements = stored.flag("notifyAnnouncements", notifyAnnouncements),
    notifyCalls = stored.flag("notifyCalls", notifyCalls),
    notificationSound = stored["notificationSound"] ?: notificationSound,
    notificationContent = stored.choice("notificationContent", notificationContent),
    quietHours = stored.flag("quietHours", quietHours),
    quietFrom = stored.time("quietFrom", quietFrom),
    quietUntil = stored.time("quietUntil", quietUntil),
    ringInQuietHours = stored.flag("ringInQuietHours", ringInQuietHours),
    autostartGuideShown = stored.flag("autostartGuideShown", autostartGuideShown),
    lockScreenCallGuideShown = stored.flag("lockScreenCallGuideShown", lockScreenCallGuideShown),
    stayConnected = stored.flag("stayConnected", stayConnected)
)

private fun AppSettings.readPrivacy(stored: Map<String, String>) = copy(
    appLock = stored.flag("appLock", appLock),
    lockAfter = stored.choice("lockAfter", lockAfter),
    blockScreenshots = stored.flag("blockScreenshots", blockScreenshots),
    profileVisibility = stored.choice("profileVisibility", profileVisibility),
    securityCodeAlerts = stored.flag("securityCodeAlerts", securityCodeAlerts)
)

private fun AppSettings.readAppearance(stored: Map<String, String>) = copy(
    language = stored.choice("language", language),
    theme = stored.choice("theme", theme),
    textSize = stored.choice("textSize", textSize),
    ownSkin = stored["ownSkin"] ?: ownSkin
)

private fun AppSettings.readReports(stored: Map<String, String>) = copy(
    sendReports = stored.flag("sendReports", sendReports),
    askAfterCall = stored.flag("askAfterCall", askAfterCall)
)

private inline fun <reified T : Enum<T>> Map<String, String>.choice(name: String, default: T): T =
    this[name]?.let { enumValueOf<T>(it) } ?: default

private fun Map<String, String>.flag(name: String, default: Boolean): Boolean =
    this[name]?.toBooleanStrict() ?: default

private fun Map<String, String>.number(name: String, default: Int): Int =
    this[name]?.toInt() ?: default

private fun Map<String, String>.time(name: String, default: LocalTime): LocalTime {
    val text = this[name] ?: return default
    try {
        return LocalTime.parse(text)
    } catch (failure: DateTimeParseException) {
        throw IllegalArgumentException("Setting $name is not a time: $text", failure)
    }
}
