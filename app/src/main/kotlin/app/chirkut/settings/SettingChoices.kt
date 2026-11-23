package app.chirkut.settings

enum class DisappearAfter { Off, OneHour, OneDay, SevenDays, ThirtyDays, NinetyDays, Other }

/** Photos use Always, OnWifi and Never; files and videos use Always, OnWifi and Ask. */
enum class DownloadWhen { Always, OnWifi, Never, Ask }

enum class PhotoQuality { Smaller, Original }

enum class LowData { Always, OnMobileData, Never }

enum class UnknownCallers { Ring, Silent }

enum class NotificationContent { NameAndMessage, NameOnly, Nothing }

enum class LockAfter { Immediately, OneMinute, FiveMinutes, ThirtyMinutes }

enum class ProfileVisibility { Everyone, Verified }

enum class AppLanguage { English, Bangla }

enum class ThemeChoice { SameAsPhone, Light, Dark }

/** The scale is applied on top of the phone's own text size. */
enum class TextSize(val scale: Float) {
    Small(scale = 0.85f),
    Default(scale = 1f),
    Large(scale = 1.15f),
    Larger(scale = 1.3f),
    Largest(scale = 1.5f)
}

/** How long a downloaded photo or file stays on the phone. Never keeps it. */
enum class RemoveMediaAfter(val days: Int?) {
    OneWeek(days = 7),
    OneMonth(days = 30),
    ThreeMonths(days = 90),
    Never(days = null)
}

/** Community choices that an admin makes. They belong to the community, not to the phone. */
enum class NewMembers { AdminApproves, AnyoneWithLink }

enum class WhoCan { Everyone, Admins }
