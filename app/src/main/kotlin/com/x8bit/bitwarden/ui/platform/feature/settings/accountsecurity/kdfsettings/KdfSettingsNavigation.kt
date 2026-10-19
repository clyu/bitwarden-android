package com.x8bit.bitwarden.ui.platform.feature.settings.accountsecurity.kdfsettings

import androidx.navigation3.runtime.EntryProviderScope
import com.bitwarden.ui.platform.navigation.NavigationController
import com.bitwarden.ui.platform.navigation.util.pushEntry
import com.x8bit.bitwarden.ui.platform.feature.settings.KdfSettingsRoute
import com.x8bit.bitwarden.ui.platform.feature.settings.SettingsGraph

/**
 * Add the screen that changes how the master key is derived to the navigation entries.
 */
fun EntryProviderScope<SettingsGraph>.kdfSettingsDestination(
    onNavigateBack: () -> Unit,
) {
    pushEntry<KdfSettingsRoute> {
        KdfSettingsScreen(onNavigateBack = onNavigateBack)
    }
}

/**
 * Navigate to the screen that changes how the master key is derived.
 */
fun NavigationController<SettingsGraph>.navigateToKdfSettings() {
    this.navigate(route = KdfSettingsRoute)
}
