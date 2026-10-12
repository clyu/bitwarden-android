package com.x8bit.bitwarden.ui.platform.feature.settings.other

import android.net.Uri
import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.bitwarden.core.data.util.toFormattedDateTimeStyle
import com.bitwarden.ui.platform.base.BaseViewModel
import com.bitwarden.ui.platform.components.snackbar.model.BitwardenSnackbarData
import com.bitwarden.ui.platform.resource.BitwardenString
import com.bitwarden.ui.util.Text
import com.bitwarden.ui.util.asText
import com.x8bit.bitwarden.data.auth.repository.AuthRepository
import com.x8bit.bitwarden.data.platform.manager.localvault.LocalVaultStorageManager
import com.x8bit.bitwarden.data.platform.manager.localvault.model.SetVaultFolderResult
import com.x8bit.bitwarden.data.platform.manager.network.NetworkConnectionManager
import com.x8bit.bitwarden.data.platform.repository.SettingsRepository
import com.x8bit.bitwarden.data.platform.repository.model.ClearClipboardFrequency
import com.x8bit.bitwarden.data.vault.manager.model.SyncVaultDataResult
import com.x8bit.bitwarden.data.vault.repository.VaultRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.parcelize.Parcelize
import java.time.Clock
import java.time.Instant
import java.time.format.FormatStyle

private const val KEY_STATE = "state"

/**
 * View model for the other screen.
 */
@HiltViewModel(assistedFactory = OtherViewModel.Factory::class)
class OtherViewModel @AssistedInject constructor(
    @Assisted isPreAuth: Boolean,
    private val clock: Clock,
    private val settingsRepo: SettingsRepository,
    private val vaultRepo: VaultRepository,
    private val networkConnectionManager: NetworkConnectionManager,
    private val authRepo: AuthRepository,
    private val localVaultStorageManager: LocalVaultStorageManager,
    savedStateHandle: SavedStateHandle,
) : BaseViewModel<OtherState, OtherEvent, OtherAction>(
    initialState = savedStateHandle[KEY_STATE]
        ?: OtherState(
            isPreAuth = isPreAuth,
            allowScreenCapture = settingsRepo.isScreenCaptureAllowed,
            allowSyncOnRefresh = settingsRepo.getPullToRefreshEnabledFlow().value,
            clearClipboardFrequency = settingsRepo.clearClipboardFrequency,
            lastSyncTime = settingsRepo
                .vaultLastSync
                ?.toFormattedDateTimeStyle(
                    dateStyle = FormatStyle.MEDIUM,
                    timeStyle = FormatStyle.SHORT,
                    clock = clock,
                )
                .orEmpty(),
            vaultFolderName = localVaultStorageManager.vaultFolderName,
            dialogState = null,
        ),
) {
    /**
     * Factory for creating an [OtherViewModel] for the given `isPreAuth` value.
     */
    @AssistedFactory
    interface Factory {
        /**
         * Creates an [OtherViewModel] for the given [isPreAuth].
         */
        fun create(isPreAuth: Boolean): OtherViewModel
    }

    init {
        settingsRepo
            .vaultLastSyncStateFlow
            .map { OtherAction.Internal.VaultLastSyncReceive(it) }
            .onEach(::sendAction)
            .launchIn(viewModelScope)
    }

    override fun handleAction(action: OtherAction): Unit = when (action) {
        is OtherAction.AllowScreenCaptureToggle -> handleAllowScreenCaptureToggled(action)
        is OtherAction.AllowSyncToggle -> handleAllowSyncToggled(action)
        OtherAction.BackClick -> handleBackClicked()
        is OtherAction.ClearClipboardFrequencyChange -> handleClearClipboardFrequencyChanged(action)
        OtherAction.SyncNowButtonClick -> handleSyncNowButtonClicked()
        OtherAction.VaultFolderClick -> handleVaultFolderClicked()
        is OtherAction.VaultFolderSelect -> handleVaultFolderSelected(action)
        is OtherAction.Internal -> handleInternalAction(action)
        OtherAction.DismissDialog -> handleDismissDialog()
    }

    private fun handleDismissDialog() {
        mutableStateFlow.update {
            it.copy(
                dialogState = null,
            )
        }
    }

    private fun handleAllowScreenCaptureToggled(action: OtherAction.AllowScreenCaptureToggle) {
        settingsRepo.isScreenCaptureAllowed = action.isScreenCaptureEnabled
        mutableStateFlow.update { it.copy(allowScreenCapture = action.isScreenCaptureEnabled) }
    }

    private fun handleAllowSyncToggled(action: OtherAction.AllowSyncToggle) {
        settingsRepo.storePullToRefreshEnabled(action.isSyncEnabled)
        mutableStateFlow.update { it.copy(allowSyncOnRefresh = action.isSyncEnabled) }
    }

    private fun handleBackClicked() {
        sendEvent(OtherEvent.NavigateBack)
    }

    private fun handleClearClipboardFrequencyChanged(
        action: OtherAction.ClearClipboardFrequencyChange,
    ) {
        mutableStateFlow.update {
            it.copy(clearClipboardFrequency = action.clearClipboardFrequency)
        }
        settingsRepo.clearClipboardFrequency = action.clearClipboardFrequency
    }

    private fun handleSyncNowButtonClicked() {
        if (networkConnectionManager.isNetworkConnected) {
            mutableStateFlow.update {
                it.copy(
                    dialogState = OtherState.DialogState.Loading(
                        BitwardenString.syncing.asText(),
                    ),
                )
            }
            viewModelScope.launch {
                sendAction(
                    OtherAction.Internal.SyncVaultResultReceive(
                        result = vaultRepo.syncForResult(forced = true),
                    ),
                )
            }
        } else {
            mutableStateFlow.update {
                it.copy(
                    dialogState = OtherState.DialogState.Error(
                        BitwardenString.internet_connection_required_title.asText(),
                        BitwardenString.internet_connection_required_message.asText(),
                    ),
                )
            }
        }
    }

    private fun handleVaultFolderClicked() {
        // An account that is logged in would not be in the folder that is chosen.
        if (authRepo.userStateFlow.value != null) {
            mutableStateFlow.update {
                it.copy(
                    dialogState = OtherState.DialogState.Error(
                        title = BitwardenString.vault_folder.asText(),
                        message = BitwardenString
                            .log_out_of_all_accounts_before_choosing_a_different_vault_folder
                            .asText(),
                    ),
                )
            }
            return
        }
        sendEvent(OtherEvent.NavigateToSelectVaultFolder)
    }

    private fun handleVaultFolderSelected(action: OtherAction.VaultFolderSelect) {
        mutableStateFlow.update {
            it.copy(
                dialogState = OtherState.DialogState.Loading(
                    BitwardenString.copying_your_vault.asText(),
                ),
            )
        }
        viewModelScope.launch {
            val result = localVaultStorageManager.setVaultFolder(uri = action.uri)
            sendAction(OtherAction.Internal.SetVaultFolderResultReceive(result = result))
        }
    }

    private fun handleInternalAction(action: OtherAction.Internal) {
        when (action) {
            is OtherAction.Internal.VaultLastSyncReceive -> handleVaultDataReceive(action)
            is OtherAction.Internal.SyncVaultResultReceive -> handleSyncVaultResultReceive(action)
            is OtherAction.Internal.SetVaultFolderResultReceive -> {
                handleSetVaultFolderResultReceive(action)
            }
        }
    }

    private fun handleSyncVaultResultReceive(
        action: OtherAction.Internal.SyncVaultResultReceive,
    ) {
        when (val result = action.result) {
            is SyncVaultDataResult.Success -> {
                mutableStateFlow.update { it.copy(dialogState = null) }
                sendEvent(OtherEvent.ShowSnackbar(BitwardenString.syncing_complete.asText()))
            }

            is SyncVaultDataResult.Error -> {
                mutableStateFlow.update {
                    it.copy(
                        dialogState = OtherState.DialogState.Error(
                            title = BitwardenString.vault_sync_unsuccessful.asText(),
                            message = BitwardenString.vault_sync_failed_description.asText(),
                        ),
                    )
                }
            }
        }
    }

    private fun handleSetVaultFolderResultReceive(
        action: OtherAction.Internal.SetVaultFolderResultReceive,
    ) {
        when (action.result) {
            SetVaultFolderResult.Success -> {
                mutableStateFlow.update {
                    it.copy(
                        vaultFolderName = localVaultStorageManager.vaultFolderName,
                        dialogState = null,
                    )
                }
            }

            is SetVaultFolderResult.Error -> {
                mutableStateFlow.update {
                    it.copy(
                        dialogState = OtherState.DialogState.Error(
                            title = BitwardenString.an_error_has_occurred.asText(),
                            message = BitwardenString
                                .the_folder_could_not_be_used_choose_a_different_folder
                                .asText(),
                        ),
                    )
                }
            }
        }
    }

    private fun handleVaultDataReceive(action: OtherAction.Internal.VaultLastSyncReceive) {
        mutableStateFlow.update {
            it.copy(
                lastSyncTime = action
                    .vaultLastSyncTime
                    ?.toFormattedDateTimeStyle(
                        dateStyle = FormatStyle.MEDIUM,
                        timeStyle = FormatStyle.SHORT,
                        clock = clock,
                    )
                    .orEmpty(),
            )
        }
    }
}

/**
 * Models the state of the Other screen.
 */
@Parcelize
data class OtherState(
    val isPreAuth: Boolean,
    val allowScreenCapture: Boolean,
    val allowSyncOnRefresh: Boolean,
    val clearClipboardFrequency: ClearClipboardFrequency,
    val lastSyncTime: String,
    val vaultFolderName: String?,
    val dialogState: DialogState?,
) : Parcelable {
    /**
     * Represents the current state of any dialogs on the screen.
     */
    sealed class DialogState : Parcelable {
        /**
         * Represents a loading dialog with the given [message].
         */
        @Parcelize
        data class Loading(
            val message: Text,
        ) : DialogState()

        /**
         * Represents an error dialog with the given [title] and [message].
         */
        @Parcelize
        data class Error(
            val title: Text,
            val message: Text,
        ) : DialogState()
    }
}

/**
 * Models events for the other screen.
 */
sealed class OtherEvent {
    /**
     * Navigate back.
     */
    data object NavigateBack : OtherEvent()

    /**
     * Navigate to the system folder picker to choose the folder that the vault is kept in.
     */
    data object NavigateToSelectVaultFolder : OtherEvent()

    /**
     * Show a toast with the given message.
     */
    data class ShowSnackbar(
        val data: BitwardenSnackbarData,
    ) : OtherEvent() {
        constructor(
            message: Text,
            messageHeader: Text? = null,
            actionLabel: Text? = null,
            withDismissAction: Boolean = false,
        ) : this(
            data = BitwardenSnackbarData(
                message = message,
                messageHeader = messageHeader,
                actionLabel = actionLabel,
                withDismissAction = withDismissAction,
            ),
        )
    }
}

/**
 * Models actions for the other screen.
 */
sealed class OtherAction {
    /**
     * Indicates that the user toggled the Allow screen capture switch to [isScreenCaptureEnabled].
     */
    data class AllowScreenCaptureToggle(
        val isScreenCaptureEnabled: Boolean,
    ) : OtherAction()

    /**
     * Indicates that the user toggled the Allow sync on refresh switch to [isSyncEnabled].
     */
    data class AllowSyncToggle(
        val isSyncEnabled: Boolean,
    ) : OtherAction()

    /**
     * User clicked back button.
     */
    data object BackClick : OtherAction()

    /**
     * Indicates that the user changed the clear clipboard frequency.
     */
    data class ClearClipboardFrequencyChange(
        val clearClipboardFrequency: ClearClipboardFrequency,
    ) : OtherAction()

    /**
     * Indicates that the user clicked the Sync Now button.
     */
    data object SyncNowButtonClick : OtherAction()

    /**
     * Indicates that the user clicked the vault folder row.
     */
    data object VaultFolderClick : OtherAction()

    /**
     * Indicates that the user chose the folder with the given [uri] to keep the vault in.
     */
    data class VaultFolderSelect(
        val uri: Uri,
    ) : OtherAction()

    /**
     * Indicates that the dialog should be dismissed.
     */
    data object DismissDialog : OtherAction()

    /**
     * Models actions that the [OtherViewModel] itself might send.
     */
    sealed class Internal : OtherAction() {
        /**
         * Indicates last sync time of the vault has been received.
         */
        data class VaultLastSyncReceive(
            val vaultLastSyncTime: Instant?,
        ) : Internal()

        /**
         * Indicates a vault sync result has been received.
         */
        data class SyncVaultResultReceive(
            val result: SyncVaultDataResult,
        ) : Internal()

        /**
         * Indicates that the result of choosing the vault folder has been received.
         */
        data class SetVaultFolderResultReceive(
            val result: SetVaultFolderResult,
        ) : Internal()
    }
}
