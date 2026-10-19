package com.x8bit.bitwarden.ui.platform.feature.settings

import kotlinx.serialization.Serializable

/**
 * The type-safe route for the screen that changes how the master key is derived.
 */
@Serializable
data object KdfSettingsRoute : SettingsGraph()
