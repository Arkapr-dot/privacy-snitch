package com.privacysnitch.app

import androidx.annotation.StringRes

internal enum class PermissionCategory(@get:StringRes val title: Int) {
    BLUETOOTH(R.string.permission_group_bluetooth),
    CAMERA(R.string.permission_group_camera),
    MICROPHONE(R.string.permission_group_microphone),
    LOCATION(R.string.permission_group_location),
    CONTACTS(R.string.permission_group_contacts),
    SMS(R.string.permission_group_sms),
    CALL_LOG(R.string.permission_group_call_log),
    PHONE(R.string.permission_group_phone),
    CALENDAR(R.string.permission_group_calendar),
    BODY(R.string.permission_group_body),
    HEALTH(R.string.permission_group_health),
    ACCOUNTS(R.string.permission_group_accounts),
    USAGE(R.string.permission_group_usage),
    ACCESSIBILITY(R.string.permission_group_accessibility),
    NOTIFICATION_ACCESS(R.string.permission_group_notification_access),
    NETWORK(R.string.permission_group_network),
    NOTIFICATIONS(R.string.permission_group_notifications),
    MEDIA(R.string.permission_group_media),
    AUDIO_FILES(R.string.permission_group_audio_files),
    ADS(R.string.permission_group_ads),
    KEYBOARD(R.string.permission_group_keyboard),
    SYNC(R.string.permission_sync_group),
    AUDIO(R.string.permission_audio_group),
    OPERATIONS(R.string.permission_operations_group),
    OTHER(R.string.permission_group_other)
}

internal data class PermissionExplanation(
    val category: PermissionCategory,
    @get:StringRes val title: Int,
    @get:StringRes val description: Int
)

// Map exact permission IDs so custom permissions cannot inherit an Android explanation.
private val permissionExplanations = mapOf(
    "android.permission.BLUETOOTH" to PermissionExplanation(
        PermissionCategory.BLUETOOTH,
        R.string.permission_title_bluetooth,
        R.string.permission_description_bluetooth
    ),
    "android.permission.BLUETOOTH_ADMIN" to PermissionExplanation(
        PermissionCategory.BLUETOOTH,
        R.string.permission_title_bluetooth_admin,
        R.string.permission_description_bluetooth_admin
    ),
    "android.permission.BLUETOOTH_SCAN" to PermissionExplanation(
        PermissionCategory.BLUETOOTH,
        R.string.permission_title_bluetooth_scan,
        R.string.permission_description_bluetooth_scan
    ),
    "android.permission.BLUETOOTH_CONNECT" to PermissionExplanation(
        PermissionCategory.BLUETOOTH,
        R.string.permission_title_bluetooth_connect,
        R.string.permission_description_bluetooth_connect
    ),
    "android.permission.BLUETOOTH_ADVERTISE" to PermissionExplanation(
        PermissionCategory.BLUETOOTH,
        R.string.permission_title_bluetooth_advertise,
        R.string.permission_description_bluetooth_advertise
    ),
    "android.permission.CAMERA" to PermissionExplanation(
        PermissionCategory.CAMERA,
        R.string.permission_title_camera,
        R.string.permission_camera
    ),
    "android.permission.RECORD_AUDIO" to PermissionExplanation(
        PermissionCategory.MICROPHONE,
        R.string.permission_title_record_audio,
        R.string.permission_microphone
    ),
    "android.permission.ACCESS_COARSE_LOCATION" to PermissionExplanation(
        PermissionCategory.LOCATION,
        R.string.permission_title_access_coarse_location,
        R.string.permission_coarse_location
    ),
    "android.permission.ACCESS_FINE_LOCATION" to PermissionExplanation(
        PermissionCategory.LOCATION,
        R.string.permission_title_access_fine_location,
        R.string.permission_fine_location
    ),
    "android.permission.ACCESS_BACKGROUND_LOCATION" to PermissionExplanation(
        PermissionCategory.LOCATION,
        R.string.permission_title_access_background_location,
        R.string.permission_background_location
    ),
    "android.permission.READ_CONTACTS" to PermissionExplanation(
        PermissionCategory.CONTACTS,
        R.string.permission_title_read_contacts,
        R.string.permission_contacts
    ),
    "android.permission.WRITE_CONTACTS" to PermissionExplanation(
        PermissionCategory.CONTACTS,
        R.string.permission_title_write_contacts,
        R.string.permission_description_write_contacts
    ),
    "android.permission.GET_ACCOUNTS" to PermissionExplanation(
        PermissionCategory.ACCOUNTS,
        R.string.permission_title_get_accounts,
        R.string.permission_description_get_accounts
    ),
    "android.permission.INTERNET" to PermissionExplanation(
        PermissionCategory.NETWORK,
        R.string.permission_title_internet,
        R.string.permission_internet
    ),
    "android.permission.ACCESS_NETWORK_STATE" to PermissionExplanation(
        PermissionCategory.NETWORK,
        R.string.permission_title_access_network_state,
        R.string.permission_description_access_network_state
    ),
    "android.permission.ACCESS_WIFI_STATE" to PermissionExplanation(
        PermissionCategory.NETWORK,
        R.string.permission_title_access_wifi_state,
        R.string.permission_description_access_wifi_state
    ),
    "android.permission.ACCESS_LOCAL_NETWORK" to PermissionExplanation(
        PermissionCategory.NETWORK,
        R.string.permission_title_access_local_network,
        R.string.permission_description_access_local_network
    ),
    "android.permission.POST_NOTIFICATIONS" to PermissionExplanation(
        PermissionCategory.NOTIFICATIONS,
        R.string.permission_title_post_notifications,
        R.string.permission_notifications
    ),
    "android.permission.READ_EXTERNAL_STORAGE" to PermissionExplanation(
        PermissionCategory.MEDIA,
        R.string.permission_title_read_external_storage,
        R.string.permission_description_read_external_storage
    ),
    "android.permission.READ_MEDIA_IMAGES" to PermissionExplanation(
        PermissionCategory.MEDIA,
        R.string.permission_title_read_media_images,
        R.string.permission_description_read_media_images
    ),
    "android.permission.READ_MEDIA_VIDEO" to PermissionExplanation(
        PermissionCategory.MEDIA,
        R.string.permission_title_read_media_video,
        R.string.permission_description_read_media_video
    ),
    "android.permission.READ_MEDIA_AUDIO" to PermissionExplanation(
        PermissionCategory.AUDIO_FILES,
        R.string.permission_title_read_media_audio,
        R.string.permission_description_read_media_audio
    ),
    "android.permission.READ_MEDIA_VISUAL_USER_SELECTED" to PermissionExplanation(
        PermissionCategory.MEDIA,
        R.string.permission_title_read_media_visual_user_selected,
        R.string.permission_description_read_media_visual_user_selected
    ),
    "android.permission.CAPTURE_KEYBOARD" to PermissionExplanation(
        PermissionCategory.KEYBOARD,
        R.string.permission_title_capture_keyboard,
        R.string.permission_description_capture_keyboard
    ),
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION" to PermissionExplanation(
        PermissionCategory.ADS,
        R.string.permission_title_access_adservices_attribution,
        R.string.permission_description_access_adservices_attribution
    ),
    "android.permission.ACCESS_ADSERVICES_AD_ID" to PermissionExplanation(
        PermissionCategory.ADS, R.string.group_ad_ad_id_title, R.string.group_ad_ad_id_description
    ),
    "android.permission.ACCESS_ADSERVICES_CUSTOM_AUDIENCE" to PermissionExplanation(
        PermissionCategory.ADS, R.string.group_ad_custom_audience_title, R.string.group_ad_custom_audience_description
    ),
    "android.permission.ACCESS_ADSERVICES_TOPICS" to PermissionExplanation(
        PermissionCategory.ADS, R.string.group_ad_topics_title, R.string.group_ad_topics_description
    ),
    "android.permission.ACCESS_ADSERVICES_AD_SELECTION" to PermissionExplanation(
        PermissionCategory.ADS, R.string.group_ad_ad_selection_title, R.string.group_ad_ad_selection_description
    ),
    "android.permission.ACCESS_ADSERVICES_PROTECTED_SIGNALS" to PermissionExplanation(
        PermissionCategory.ADS, R.string.group_ad_protected_signals_title, R.string.group_ad_protected_signals_description
    ),
    "android.permission.FOREGROUND_SERVICE" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_title, R.string.perm_extra_foreground_service_description
    ),
    "android.permission.FOREGROUND_SERVICE_DATA_SYNC" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_data_sync_title, R.string.perm_extra_foreground_service_data_sync_description
    ),
    "android.permission.FOREGROUND_SERVICE_LOCATION" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_location_title, R.string.perm_extra_foreground_service_location_description
    ),
    "android.permission.FOREGROUND_SERVICE_MICROPHONE" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_microphone_title, R.string.perm_extra_foreground_service_microphone_description
    ),
    "android.permission.FOREGROUND_SERVICE_CAMERA" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_camera_title, R.string.perm_extra_foreground_service_camera_description
    ),
    "android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_media_playback_title, R.string.perm_extra_foreground_service_media_playback_description
    ),
    "android.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_connected_device_title, R.string.perm_extra_foreground_service_connected_device_description
    ),
    "android.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_media_projection_title, R.string.perm_extra_foreground_service_media_projection_description
    ),
    "android.permission.FOREGROUND_SERVICE_PHONE_CALL" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_phone_call_title, R.string.perm_extra_foreground_service_phone_call_description
    ),
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_special_use_title, R.string.perm_extra_foreground_service_special_use_description
    ),
    "android.permission.FOREGROUND_SERVICE_MEDIA_PROCESSING" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_foreground_service_media_processing_title, R.string.perm_extra_foreground_service_media_processing_description
    ),
    "android.permission.WAKE_LOCK" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_wake_lock_title, R.string.perm_extra_wake_lock_description
    ),
    "android.permission.RECEIVE_BOOT_COMPLETED" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_receive_boot_completed_title, R.string.perm_extra_receive_boot_completed_description
    ),
    "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_request_ignore_battery_optimizations_title, R.string.perm_extra_request_ignore_battery_optimizations_description
    ),
    "android.permission.VIBRATE" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_vibrate_title, R.string.perm_extra_vibrate_description
    ),
    "android.permission.MODIFY_AUDIO_SETTINGS" to PermissionExplanation(
        PermissionCategory.AUDIO, R.string.perm_extra_modify_audio_settings_title, R.string.perm_extra_modify_audio_settings_description
    ),
    "android.permission.ACCESS_NOTIFICATION_POLICY" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_access_notification_policy_title, R.string.perm_extra_access_notification_policy_description
    ),
    "android.permission.CHANGE_NETWORK_STATE" to PermissionExplanation(
        PermissionCategory.NETWORK, R.string.perm_extra_change_network_state_title, R.string.perm_extra_change_network_state_description
    ),
    "android.permission.CHANGE_WIFI_STATE" to PermissionExplanation(
        PermissionCategory.NETWORK, R.string.perm_extra_change_wifi_state_title, R.string.perm_extra_change_wifi_state_description
    ),
    "android.permission.READ_SYNC_SETTINGS" to PermissionExplanation(
        PermissionCategory.SYNC, R.string.perm_extra_read_sync_settings_title, R.string.perm_extra_read_sync_settings_description
    ),
    "android.permission.WRITE_SYNC_SETTINGS" to PermissionExplanation(
        PermissionCategory.SYNC, R.string.perm_extra_write_sync_settings_title, R.string.perm_extra_write_sync_settings_description
    ),
    "android.permission.READ_SYNC_STATS" to PermissionExplanation(
        PermissionCategory.SYNC, R.string.perm_extra_read_sync_stats_title, R.string.perm_extra_read_sync_stats_description
    ),
    "android.permission.ACCESS_LOCATION_EXTRA_COMMANDS" to PermissionExplanation(
        PermissionCategory.LOCATION, R.string.perm_extra_access_location_extra_commands_title, R.string.perm_extra_access_location_extra_commands_description
    ),
    "android.permission.SCHEDULE_EXACT_ALARM" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_schedule_exact_alarm_title, R.string.perm_extra_schedule_exact_alarm_description
    ),
    "android.permission.SYSTEM_ALERT_WINDOW" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_extra_system_alert_window_title, R.string.perm_extra_system_alert_window_description
    ),
    "android.permission.READ_SMS" to PermissionExplanation(
        PermissionCategory.SMS, R.string.perm_personal_read_sms_title, R.string.perm_personal_read_sms_description
    ),
    "android.permission.RECEIVE_SMS" to PermissionExplanation(
        PermissionCategory.SMS, R.string.perm_personal_receive_sms_title, R.string.perm_personal_receive_sms_description
    ),
    "android.permission.RECEIVE_MMS" to PermissionExplanation(
        PermissionCategory.SMS, R.string.perm_personal_receive_mms_title, R.string.perm_personal_receive_mms_description
    ),
    "android.permission.RECEIVE_WAP_PUSH" to PermissionExplanation(
        PermissionCategory.SMS, R.string.perm_personal_receive_wap_push_title, R.string.perm_personal_receive_wap_push_description
    ),
    "android.permission.SEND_SMS" to PermissionExplanation(
        PermissionCategory.SMS, R.string.perm_personal_send_sms_title, R.string.perm_personal_send_sms_description
    ),
    "android.permission.READ_CALL_LOG" to PermissionExplanation(
        PermissionCategory.CALL_LOG, R.string.perm_personal_read_call_log_title, R.string.perm_personal_read_call_log_description
    ),
    "android.permission.WRITE_CALL_LOG" to PermissionExplanation(
        PermissionCategory.CALL_LOG, R.string.perm_personal_write_call_log_title, R.string.perm_personal_write_call_log_description
    ),
    "android.permission.PROCESS_OUTGOING_CALLS" to PermissionExplanation(
        PermissionCategory.CALL_LOG, R.string.perm_personal_process_outgoing_calls_title, R.string.perm_personal_process_outgoing_calls_description
    ),
    "android.permission.READ_PHONE_STATE" to PermissionExplanation(
        PermissionCategory.PHONE, R.string.perm_personal_read_phone_state_title, R.string.perm_personal_read_phone_state_description
    ),
    "android.permission.READ_PHONE_NUMBERS" to PermissionExplanation(
        PermissionCategory.PHONE, R.string.perm_personal_read_phone_numbers_title, R.string.perm_personal_read_phone_numbers_description
    ),
    "android.permission.CALL_PHONE" to PermissionExplanation(
        PermissionCategory.PHONE, R.string.perm_personal_call_phone_title, R.string.perm_personal_call_phone_description
    ),
    "android.permission.ANSWER_PHONE_CALLS" to PermissionExplanation(
        PermissionCategory.PHONE, R.string.perm_personal_answer_phone_calls_title, R.string.perm_personal_answer_phone_calls_description
    ),
    "android.permission.READ_CALENDAR" to PermissionExplanation(
        PermissionCategory.CALENDAR, R.string.perm_personal_read_calendar_title, R.string.perm_personal_read_calendar_description
    ),
    "android.permission.WRITE_CALENDAR" to PermissionExplanation(
        PermissionCategory.CALENDAR, R.string.perm_personal_write_calendar_title, R.string.perm_personal_write_calendar_description
    ),
    "android.permission.BODY_SENSORS" to PermissionExplanation(
        PermissionCategory.BODY, R.string.perm_personal_body_sensors_title, R.string.perm_personal_body_sensors_description
    ),
    "android.permission.BODY_SENSORS_BACKGROUND" to PermissionExplanation(
        PermissionCategory.BODY, R.string.perm_personal_body_sensors_background_title, R.string.perm_personal_body_sensors_background_description
    ),
    "android.permission.ACTIVITY_RECOGNITION" to PermissionExplanation(
        PermissionCategory.BODY, R.string.perm_personal_activity_recognition_title, R.string.perm_personal_activity_recognition_description
    ),
    "android.permission.health.READ_HEART_RATE" to PermissionExplanation(
        PermissionCategory.HEALTH, R.string.perm_personal_health_read_heart_rate_title, R.string.perm_personal_health_read_heart_rate_description
    ),
    "android.permission.health.READ_OXYGEN_SATURATION" to PermissionExplanation(
        PermissionCategory.HEALTH, R.string.perm_personal_health_read_oxygen_saturation_title, R.string.perm_personal_health_read_oxygen_saturation_description
    ),
    "android.permission.health.READ_SKIN_TEMPERATURE" to PermissionExplanation(
        PermissionCategory.HEALTH, R.string.perm_personal_health_read_skin_temperature_title, R.string.perm_personal_health_read_skin_temperature_description
    ),
    "android.permission.MANAGE_EXTERNAL_STORAGE" to PermissionExplanation(
        PermissionCategory.MEDIA, R.string.perm_personal_manage_external_storage_title, R.string.perm_personal_manage_external_storage_description
    ),
    "android.permission.PACKAGE_USAGE_STATS" to PermissionExplanation(
        PermissionCategory.USAGE, R.string.perm_personal_package_usage_stats_title, R.string.perm_personal_package_usage_stats_description
    ),
    "android.permission.QUERY_ALL_PACKAGES" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_personal_query_all_packages_title, R.string.perm_personal_query_all_packages_description
    ),
    "android.permission.REQUEST_INSTALL_PACKAGES" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_personal_request_install_packages_title, R.string.perm_personal_request_install_packages_description
    ),
    "android.permission.WRITE_SETTINGS" to PermissionExplanation(
        PermissionCategory.OPERATIONS, R.string.perm_personal_write_settings_title, R.string.perm_personal_write_settings_description
    ),
    "com.google.android.gms.permission.AD_ID" to PermissionExplanation(
        PermissionCategory.ADS, R.string.perm_ad_id_title, R.string.perm_ad_id_description
    ),
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE" to PermissionExplanation(
        PermissionCategory.ADS, R.string.perm_install_referrer_title, R.string.perm_install_referrer_description
    ),
)

// Health Connect defines dozens of these and adds more with each version.
internal fun isHealthPermission(name: String): Boolean =
    name.startsWith("android.permission.health.READ_") || name.startsWith("android.permission.health.WRITE_")

internal fun explainPermission(name: String): PermissionExplanation? = permissionExplanations[name]
