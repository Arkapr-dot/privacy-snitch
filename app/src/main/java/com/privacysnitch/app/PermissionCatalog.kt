package com.privacysnitch.app

import androidx.annotation.StringRes

internal enum class PermissionCategory(@get:StringRes val title: Int) {
    BLUETOOTH(R.string.permission_group_bluetooth),
    CAMERA(R.string.permission_group_camera),
    MICROPHONE(R.string.permission_group_microphone),
    LOCATION(R.string.permission_group_location),
    CONTACTS(R.string.permission_group_contacts),
    NETWORK(R.string.permission_group_network),
    NOTIFICATIONS(R.string.permission_group_notifications),
    MEDIA(R.string.permission_group_media),
    ADS(R.string.permission_group_ads),
    KEYBOARD(R.string.permission_group_keyboard),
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
        PermissionCategory.CONTACTS,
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
        PermissionCategory.MEDIA,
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
    )
)

internal fun explainPermission(name: String): PermissionExplanation? = permissionExplanations[name]
