package app.chirkut.ui.people

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.chirkut.R

/** A step on a member that asks once before it acts. The title takes the member's name. */
enum class MemberChange(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @StringRes val title: Int,
    @StringRes val body: Int,
    val destructive: Boolean = false
) {
    Block(
        label = R.string.people_block,
        icon = R.drawable.ic_block,
        title = R.string.people_block_title,
        body = R.string.people_block_body,
        destructive = true
    ),
    Report(
        label = R.string.people_report,
        icon = R.drawable.ic_flag,
        title = R.string.people_report_title,
        body = R.string.people_report_body
    ),
    MakeAdmin(
        label = R.string.people_make_admin,
        icon = R.drawable.ic_admin_panel_settings,
        title = R.string.people_make_admin_title,
        body = R.string.people_make_admin_body
    ),
    RemoveAdmin(
        label = R.string.people_remove_admin,
        icon = R.drawable.ic_admin_panel_settings,
        title = R.string.people_remove_admin_title,
        body = R.string.people_remove_admin_body
    ),
    RemoveFromCommunity(
        label = R.string.people_remove,
        icon = R.drawable.ic_person_remove,
        title = R.string.people_remove_title,
        body = R.string.people_remove_body,
        destructive = true
    )
}
