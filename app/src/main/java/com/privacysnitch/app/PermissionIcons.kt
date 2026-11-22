package com.privacysnitch.app

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

internal val featuredAccessCategories = setOf(
    PermissionCategory.CAMERA, PermissionCategory.MICROPHONE, PermissionCategory.LOCATION,
    PermissionCategory.BLUETOOTH, PermissionCategory.CONTACTS, PermissionCategory.MEDIA
)

@Composable
internal fun AccessIcon(category: PermissionCategory, description: String?, modifier: Modifier = Modifier) {
    val icon = when (category) {
        PermissionCategory.CAMERA -> R.drawable.access_camera
        PermissionCategory.MICROPHONE -> R.drawable.access_microphone
        PermissionCategory.LOCATION -> R.drawable.access_location
        PermissionCategory.BLUETOOTH -> R.drawable.access_bluetooth
        PermissionCategory.CONTACTS -> R.drawable.access_contacts
        PermissionCategory.MEDIA -> R.drawable.access_media
        else -> R.drawable.access_other
    }
    Icon(
        painterResource(icon),
        contentDescription = description,
        modifier = modifier,
        tint = MaterialTheme.colorScheme.primary
    )
}
