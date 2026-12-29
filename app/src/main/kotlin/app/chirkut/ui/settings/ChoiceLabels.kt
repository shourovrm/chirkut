package app.chirkut.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import app.chirkut.R
import app.chirkut.settings.AppLanguage
import app.chirkut.settings.AppSettings
import app.chirkut.settings.DisappearAfter
import app.chirkut.settings.LockAfter
import app.chirkut.settings.LowData
import app.chirkut.settings.NotificationContent
import app.chirkut.settings.RemoveMediaAfter
import app.chirkut.settings.TextSize
import app.chirkut.settings.ThemeChoice

private val timeLabels = mapOf<Enum<*>, Int>(
    DisappearAfter.Off to R.string.settings_choice_off,
    DisappearAfter.OneHour to R.string.settings_choice_one_hour,
    DisappearAfter.OneDay to R.string.settings_choice_one_day,
    DisappearAfter.SevenDays to R.string.settings_choice_seven_days,
    DisappearAfter.ThirtyDays to R.string.settings_choice_thirty_days,
    DisappearAfter.NinetyDays to R.string.settings_choice_ninety_days,
    DisappearAfter.Other to R.string.settings_choice_other,
    RemoveMediaAfter.OneWeek to R.string.settings_choice_one_week,
    RemoveMediaAfter.OneMonth to R.string.settings_choice_one_month,
    RemoveMediaAfter.ThreeMonths to R.string.settings_choice_three_months,
    RemoveMediaAfter.Never to R.string.settings_choice_never,
    LockAfter.Immediately to R.string.settings_choice_at_once,
    LockAfter.OneMinute to R.string.settings_choice_one_minute,
    LockAfter.FiveMinutes to R.string.settings_choice_five_minutes,
    LockAfter.ThirtyMinutes to R.string.settings_choice_thirty_minutes
)

private val callLabels = mapOf<Enum<*>, Int>(
    LowData.Always to R.string.settings_choice_always,
    LowData.OnMobileData to R.string.settings_choice_on_mobile_data,
    LowData.Never to R.string.settings_choice_off,
    NotificationContent.NameAndMessage to R.string.settings_choice_name_and_message,
    NotificationContent.NameOnly to R.string.settings_choice_name_only,
    NotificationContent.Nothing to R.string.settings_choice_nothing
)

private val appearanceLabels = mapOf<Enum<*>, Int>(
    AppLanguage.English to R.string.settings_choice_english,
    AppLanguage.Bangla to R.string.settings_choice_bangla,
    ThemeChoice.SameAsPhone to R.string.settings_choice_same_as_phone,
    ThemeChoice.Light to R.string.settings_choice_light,
    ThemeChoice.Dark to R.string.settings_choice_dark,
    TextSize.Small to R.string.settings_choice_small,
    TextSize.Default to R.string.settings_choice_default,
    TextSize.Large to R.string.settings_choice_large,
    TextSize.Larger to R.string.settings_choice_larger,
    TextSize.Largest to R.string.settings_choice_largest
)

private val choiceLabels = timeLabels + callLabels + appearanceLabels

/** The words for one option of a setting. */
@Composable
fun labelOf(option: Enum<*>): String = stringResource(choiceLabels.getValue(option))

/** "Off", a fixed time, or the number of days a person typed for Other. */
@Composable
fun disappearLabel(settings: AppSettings): String {
    if (settings.disappearAfter != DisappearAfter.Other) return labelOf(settings.disappearAfter)
    val days = settings.otherDisappearDays
    return pluralStringResource(R.plurals.settings_days, days, days)
}
