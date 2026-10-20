package com.x8bit.bitwarden.ui.platform.feature.settings.accountsecurity.changemasterpassword

import androidx.navigation3.runtime.EntryProviderScope
import com.bitwarden.ui.platform.navigation.NavigationController
import com.bitwarden.ui.platform.navigation.util.pushEntry
import com.x8bit.bitwarden.ui.platform.feature.settings.ChangeMasterPasswordRoute
import com.x8bit.bitwarden.ui.platform.feature.settings.SettingsGraph

/**
 * Add the screen that changes the master password to the navigation entries.
 */
fun EntryProviderScope<SettingsGraph>.changeMasterPasswordDestination(
    onNavigateBack: () -> Unit,
) {
    pushEntry<ChangeMasterPasswordRoute> {
        ChangeMasterPasswordScreen(onNavigateBack = onNavigateBack)
    }
}

/**
 * Navigate to the screen that changes the master password.
 */
fun NavigationController<SettingsGraph>.navigateToChangeMasterPassword() {
    this.navigate(route = ChangeMasterPasswordRoute)
}
