package com.example.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.example.R

/**
 * Lean zero-dependency icon registry backed by local Material vector drawables.
 * Replaces both material-icons-core and material-icons-extended to minimize APK size.
 */
object OneDialIcons {
    @DrawableRes val Add = R.drawable.ic_add
    @DrawableRes val Alarm = R.drawable.ic_alarm
    @DrawableRes val Analytics = R.drawable.ic_analytics
    @DrawableRes val ArrowBack = R.drawable.ic_arrow_back
    @DrawableRes val ArrowDownward = R.drawable.ic_arrow_downward
    @DrawableRes val ArrowUpward = R.drawable.ic_arrow_upward
    @DrawableRes val AutoAwesome = R.drawable.ic_auto_awesome
    @DrawableRes val Backspace = R.drawable.ic_backspace
    @DrawableRes val Block = R.drawable.ic_block
    @DrawableRes val BluetoothAudio = R.drawable.ic_bluetooth_audio
    @DrawableRes val BugReport = R.drawable.ic_bug_report
    @DrawableRes val Call = R.drawable.ic_call
    @DrawableRes val CallEnd = R.drawable.ic_call_end
    @DrawableRes val CallMade = R.drawable.ic_call_made
    @DrawableRes val CallMissed = R.drawable.ic_call_missed
    @DrawableRes val CallReceived = R.drawable.ic_call_received
    @DrawableRes val Chat = R.drawable.ic_chat
    @DrawableRes val Check = R.drawable.ic_check
    @DrawableRes val ChevronRight = R.drawable.ic_chevron_right
    @DrawableRes val Close = R.drawable.ic_close
    @DrawableRes val Contacts = R.drawable.ic_contacts
    @DrawableRes val ContentCopy = R.drawable.ic_content_copy
    @DrawableRes val ContentPaste = R.drawable.ic_content_paste
    @DrawableRes val DeleteOutline = R.drawable.ic_delete_outline
    @DrawableRes val Dialpad = R.drawable.ic_dialpad
    @DrawableRes val Download = R.drawable.ic_download
    @DrawableRes val Edit = R.drawable.ic_edit
    @DrawableRes val EditNote = R.drawable.ic_edit_note
    @DrawableRes val Headset = R.drawable.ic_headset
    @DrawableRes val History = R.drawable.ic_history
    @DrawableRes val KeyboardArrowUp = R.drawable.ic_keyboard_arrow_up
    @DrawableRes val Mic = R.drawable.ic_mic
    @DrawableRes val MicOff = R.drawable.ic_mic_off
    @DrawableRes val MoreVert = R.drawable.ic_more_vert
    @DrawableRes val Palette = R.drawable.ic_palette
    @DrawableRes val Pause = R.drawable.ic_pause
    @DrawableRes val PersonAdd = R.drawable.ic_person_add
    @DrawableRes val PhoneInTalk = R.drawable.ic_phone_in_talk
    @DrawableRes val PhotoLibrary = R.drawable.ic_photo_library
    @DrawableRes val PlayArrow = R.drawable.ic_play_arrow
    @DrawableRes val RestartAlt = R.drawable.ic_restart_alt
    @DrawableRes val RingVolume = R.drawable.ic_ring_volume
    @DrawableRes val Save = R.drawable.ic_save
    @DrawableRes val Science = R.drawable.ic_science
    @DrawableRes val Search = R.drawable.ic_search
    @DrawableRes val Settings = R.drawable.ic_settings
    @DrawableRes val Share = R.drawable.ic_share
    @DrawableRes val Shield = R.drawable.ic_shield
    @DrawableRes val SimCard = R.drawable.ic_sim_card
    @DrawableRes val Speed = R.drawable.ic_speed
    @DrawableRes val Star = R.drawable.ic_star
    @DrawableRes val StarBorder = R.drawable.ic_star_border
    @DrawableRes val SwapCalls = R.drawable.ic_swap_calls
    @DrawableRes val Swipe = R.drawable.ic_swipe
    @DrawableRes val Tune = R.drawable.ic_tune
    @DrawableRes val Upload = R.drawable.ic_upload
    @DrawableRes val ViewCarousel = R.drawable.ic_view_carousel
    @DrawableRes val VolumeUp = R.drawable.ic_volume_up

    @Composable
    fun vector(@DrawableRes resId: Int): ImageVector = ImageVector.vectorResource(id = resId)
}
