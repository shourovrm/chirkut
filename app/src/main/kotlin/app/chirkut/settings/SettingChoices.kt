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

/** How old a downloaded photo or file must be before the Storage screen deletes it. */
enum class CleanupAge(val days: Int) {
    SevenDays(days = 7),
    ThirtyDays(days = 30),
    NinetyDays(days = 90)
}

/** Community choices that an admin makes. They belong to the community, not to the phone. */
enum class NewMembers { AdminApproves, AnyoneWithLink }

enum class WhoCan { Everyone, Admins }
