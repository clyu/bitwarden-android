package com.x8bit.bitwarden.ui.platform.feature.settings.accountsecurity.vaultdevices

import androidx.navigation3.runtime.EntryProviderScope
import com.bitwarden.ui.platform.navigation.NavigationController
import com.bitwarden.ui.platform.navigation.util.pushEntry
import com.x8bit.bitwarden.ui.platform.feature.settings.SettingsGraph
import com.x8bit.bitwarden.ui.platform.feature.settings.VaultDevicesRoute

/**
 * Add the screen with the devices that share the vault folder to the navigation entries.
 */
fun EntryProviderScope<SettingsGraph>.vaultDevicesDestination(
    onNavigateBack: () -> Unit,
) {
    pushEntry<VaultDevicesRoute> {
        VaultDevicesScreen(onNavigateBack = onNavigateBack)
    }
}

/**
 * Navigate to the screen with the devices that share the vault folder.
 */
fun NavigationController<SettingsGraph>.navigateToVaultDevices() {
    this.navigate(route = VaultDevicesRoute)
}
