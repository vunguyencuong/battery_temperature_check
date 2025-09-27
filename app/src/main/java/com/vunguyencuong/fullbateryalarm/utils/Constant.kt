package com.vunguyencuong.fullbateryalarm.utils

object Constant {
    const val KEY_SP_CURRENT_LANGUAGE = "KEY_SP_CURRENT_LANGUAGE"
    const val KEY_SP_LANGUAGE_CHOSEN = "KEY_SP_LANGUAGE_CHOSEN"

    const val KEY_INTENT_FROM_SPLASH = "KEY_INTENT_FROM_SPLASH"
    const val KEY_SP_CURRENT_CA_ID = "KEY_SP_CURRENT_CA_ID"
    const val KEY_SP_CLOSING_METHOD = "KEY_SP_CLOSING_METHOD"

//    settings
    const val KEY_FLOATING_WIDGET = "floating_widget_enabled"
    const val KEY_VIBRATION = "vibration_enabled"
    const val KEY_ALARM_SILENT_MODE = "alarm_silent_mode_enabled"
    const val KEY_VIBRATE_SILENT_MODE = "vibrate_silent_mode_enabled"
    const val KEY_TEMPERATURE_UNIT = "KEY_TEMPERATURE_UNIT"

    const val KEY_SP_IS_SHOW_UMP_SETTING = "KEY_SP_IS_SHOW_UMP_SETTING"
    const val URL_PRIVACY_POLICY = "https://sites.google.com/view/lowbatteryalarm/"
//Alert
    const val  KEY_SP_ENABLE_BATTERY_FULL = "KEY_SP_ENABLE_BATTERY_FULL"
    const val  KEY_SP_ENABLE_BATTERY_LOW = "KEY_SP_ENABLE_BATTERY_LOW"
    const val  KEY_SP_ENABLE_BATTERY_TEMPERATURE_ALERT = "KEY_SP_ENABLE_BATTERY_TEMPERATURE_ALERT"
    const val  KEY_SP_ENABLE_UNPLUGGED_NOTIFICATION = "KEY_SP_ENABLE_UNPLUGGED_NOTIFICATION"
    const val  KEY_SP_ENABLE_CHARGING_ANIMATION = "KEY_SP_ENABLE_CHARGING_ANIMATION"
    const val KEY_SP_MUSIC_PATH = "music_path"
    const val KEY_SP_SELECTED_MUSIC = "selected_music" // New key for Music object

    const val KEY_SP_BATTERY_FULL_VALUE ="KEY_SP_BATTERY_FULL_VALUE"
    const val KEY_SP_BATTERY_LOW_VALUE ="KEY_SP_BATTERY_LOW_VALUE"
    const val KEY_SP_BATTERY_TEMP_VALUE = "KEY_SP_BATTERY_TEMP_VALUE"
    const val EXTRA_MSG = "extra_msg"
    const val KEY_SP_OPTIMIZE_POWER_USAGE ="KEY_SP_OPTIMIZE_POWER_USAGE"
    const val KEY_SP_ENABLE_ORIENTATION ="KEY_SP_ENABLE_ORIENTATION"
    const val KEY_SP_ENABLE_MASTER_SYNC ="KEY_SP_ENABLE_MASTER_SYNC"
    const val KEY_SP_BRIGHTNESS ="KEY_SP_BRIGHTNESS"
    const val KEY_SP_SCREEN_TIMEOUT ="KEY_SP_SCREEN_TIMEOUT"
    const val KEY_SP_RING_MODE ="KEY_SP_RING_MODE"

    //Temperature
    const val BATTERY_TEMPERATURE_HIGH = 38 // hiện ở 2 thẻ màn HOME

    //alerts
    const val TEMPERATURE_DEFAULT = 35 // alert temperature Overlay view chỉ xảy ra khi lớn hơn nhiệt độ này hoặc nhỏ hơn TEMPERATURE_EXTREME_LOW
    const val TEMPERATURE_HIGH = 40
    const val TEMPERATURE_VERY_HIGH = 45
    const val TEMPERATURE_EXTREME_HIGH = 50
    const val TEMPERATURE_EXTREME_LOW = 10 // đối với nhiệt độ Low này nếu thấp hơn giá trị này thì sẽ thêm dấu nhỏ hơn


    const val FLOATING_TEMPERATURE_HIGH = 40
    const val FLOATING_TEMPERATURE_VERY_HIGH = 45

    val allowedTempValues = listOf(-10, -5, 0, 35, 40, 45, 50)

    const val KEY_SP_ENABLE_NOTIFICATION = "key_enable_notification" // New key for persistent notification
    const val KEY_LAST_NOTIFICATION_TIME = "key_last_notification_time"

    //closing method
    const val  KEY_SP_TIME_DURATION = "KEY_SP_TIME_DURATION"
    const val KEY_SP_ASKED_AUTOSTART = "key_sp_asked_autostart"
    const val KEY_SP_ASKED_OPTIMIZE_PIN = "KEY_SP_ASKED_OPTIMIZE_PIN"
    const val KEY_SP_ASKED_NOTIFICATION = "key_asked_notification"

}