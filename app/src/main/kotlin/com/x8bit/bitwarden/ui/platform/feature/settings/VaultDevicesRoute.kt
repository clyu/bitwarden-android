package com.x8bit.bitwarden.ui.platform.feature.settings

import kotlinx.serialization.Serializable

/**
 * The type-safe route for the screen with the devices that share the vault folder.
 */
@Serializable
data object VaultDevicesRoute : SettingsGraph()
