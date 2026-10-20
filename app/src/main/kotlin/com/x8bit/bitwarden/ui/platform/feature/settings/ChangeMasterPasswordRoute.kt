package com.x8bit.bitwarden.ui.platform.feature.settings

import kotlinx.serialization.Serializable

/**
 * The type-safe route for the screen that changes the master password.
 */
@Serializable
data object ChangeMasterPasswordRoute : SettingsGraph()
