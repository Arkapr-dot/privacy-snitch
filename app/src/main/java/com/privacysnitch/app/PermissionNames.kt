package com.privacysnitch.app

// PackageManager reports permission IDs as strings, including on older Android versions.
internal object PermissionNames {
    const val ACCESS_BACKGROUND_LOCATION = "android.permission.ACCESS_BACKGROUND_LOCATION"
    const val READ_MEDIA_IMAGES = "android.permission.READ_MEDIA_IMAGES"
    const val READ_MEDIA_VIDEO = "android.permission.READ_MEDIA_VIDEO"
    const val READ_MEDIA_VISUAL_USER_SELECTED = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
    const val BLUETOOTH_SCAN = "android.permission.BLUETOOTH_SCAN"
    const val BLUETOOTH_CONNECT = "android.permission.BLUETOOTH_CONNECT"
    const val BLUETOOTH_ADVERTISE = "android.permission.BLUETOOTH_ADVERTISE"
    const val BODY_SENSORS_BACKGROUND = "android.permission.BODY_SENSORS_BACKGROUND"
    const val ACTIVITY_RECOGNITION = "android.permission.ACTIVITY_RECOGNITION"
    const val HEALTH_HEART_RATE = "android.permission.health.READ_HEART_RATE"
    const val HEALTH_OXYGEN_SATURATION = "android.permission.health.READ_OXYGEN_SATURATION"
    const val HEALTH_SKIN_TEMPERATURE = "android.permission.health.READ_SKIN_TEMPERATURE"
}
