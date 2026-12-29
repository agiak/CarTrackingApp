package com.agcoding.cartrackingapp.presentation.onboarding

import android.Manifest
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons

/**
 * Data class representing a permission that the app needs.
 * Data-driven and extensible for future permissions.
 */
data class PermissionItem(
    val permission: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val isRequired: Boolean = false, // true = app won't work properly without it
    /** Concrete app features that rely on this permission (shown in the settings screen). */
    val featureRes: List<Int> = emptyList(),
    /** What the phone is asked for, when that is more than [permission] itself. */
    val alongside: List<String> = emptyList(),
) {
    val all: List<String> get() = listOf(permission) + alongside
}

/**
 * List of permissions the app needs - easily extensible.
 * Add new permissions here when needed.
 */
object AppPermissions {
    val permissions = listOf(
        PermissionItem(
            permission = Manifest.permission.ACCESS_FINE_LOCATION,
            titleRes = R.string.permission_location_title,
            descriptionRes = R.string.permission_location_desc,
            icon = AppIcons.MapPin,
            isRequired = false,
            featureRes = listOf(
                R.string.permission_location_feature_refill_location,
                R.string.permission_location_feature_widget
            ),
            // Android 12 ignores a request for the exact location on its own:
            // the person must be able to answer "approximate", which is enough
            // to find the station.
            alongside = listOf(Manifest.permission.ACCESS_COARSE_LOCATION),
        ),
        PermissionItem(
            permission = Manifest.permission.POST_NOTIFICATIONS,
            titleRes = R.string.permission_notifications_title,
            descriptionRes = R.string.permission_notifications_desc,
            icon = AppIcons.Bell,
            isRequired = false,
            featureRes = listOf(
                R.string.permission_notifications_feature_service,
                R.string.permission_notifications_feature_renewals
            )
        ),
        PermissionItem(
            permission = Manifest.permission.RECORD_AUDIO,
            titleRes = R.string.permission_microphone_title,
            descriptionRes = R.string.permission_microphone_desc,
            icon = AppIcons.Microphone,
            isRequired = false,
            featureRes = listOf(
                R.string.permission_microphone_feature_voice_entry
            )
        )
    )

    /** Before Android 13 notifications are simply on, and there is nothing to ask. */
    val onThisPhone: List<PermissionItem>
        get() = permissions.filter {
            it.permission != Manifest.permission.POST_NOTIFICATIONS ||
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        }

    // Get just the permission strings for requesting
    val permissionStrings: List<String>
        get() = permissions.map { it.permission }
}
