package com.android.contacts.ui.settings.screen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.contacts.data.profile.model.ProfileData
import com.android.contacts.data.profile.repository.ProfileRepository
import com.android.contacts.data.settings.model.DisplayOrder
import com.android.contacts.data.settings.model.PhoneticNameDisplay
import com.android.contacts.data.settings.model.SortOrder
import com.android.contacts.data.settings.repository.DisplaySettingsRepository
import com.android.contacts.data.simimport.model.SimImportResult
import com.android.contacts.data.simimport.repository.SimImportResultRepository
import com.android.contacts.domain.debug.usecase.ClearSeededTestData
import com.android.contacts.domain.debug.usecase.ExportDatabase
import com.android.contacts.domain.debug.usecase.SeedTestData
import com.android.contacts.domain.settings.model.SettingsData
import com.android.contacts.domain.settings.usecase.GetSettingsData
import com.android.contacts.ui.settings.debug.model.DebugOption
import com.android.contacts.ui.settings.screen.mapper.SettingsUiStateMapper
import com.android.contacts.ui.settings.screen.model.SettingsAction as Action
import com.android.contacts.ui.settings.screen.model.SettingsEffect as Effect
import com.android.contacts.ui.settings.screen.model.SettingsItemId
import com.android.contacts.ui.settings.screen.model.SettingsUiState as State
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal interface SettingsScreenModel {
    val effects: Flow<Effect>
    val uiState: StateFlow<State>

    fun refreshState()
    fun onAction(action: Action)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class SettingsViewModel @Inject constructor(
    private val getSettingsData: GetSettingsData,
    private val displaySettingsRepository: DisplaySettingsRepository,
    private val settingsUiStateMapper: SettingsUiStateMapper,
    private val exportDatabase: ExportDatabase,
    private val seedTestData: SeedTestData,
    private val clearSeededTestData: ClearSeededTestData,
    simImportResultRepository: SimImportResultRepository,
    profileRepository: ProfileRepository,
) : ViewModel(),
    SettingsScreenModel {

    private val _effects = Channel<Effect>(Channel.BUFFERED)
    override val effects: Flow<Effect> = _effects.receiveAsFlow()

    private val refreshTriggers = Channel<Unit>(Channel.CONFLATED)

    private val settingsData: Flow<SettingsData> = refreshTriggers.receiveAsFlow()
        .onStart { emit(Unit) }
        .flatMapLatest { getSettingsData() }

    private val profile: StateFlow<ProfileData?> = profileRepository.observeProfile()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    override val uiState: StateFlow<State> = combine(
        settingsData,
        profile,
    ) { settingsData, profile ->
        settingsUiStateMapper.map(
            settingsData = settingsData,
            profile = profile,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STATE_STOP_TIMEOUT_MILLIS),
        initialValue = State(),
    )

    init {
        simImportResultRepository.observeSimImportResults()
            .onEach { result -> emitEffect(toEffect(result)) }
            .launchIn(viewModelScope)
    }

    override fun refreshState() {
        refreshTriggers.trySend(Unit)
    }

    override fun onAction(action: Action) {
        when (action) {
            is Action.BuildVersionLongClicked -> {
                copyBuildVersion()
            }

            is Action.ItemClicked -> {
                onItemClicked(action.id)
            }

            is Action.SortOrderSelected -> {
                selectSortOrder(action.sortOrder)
            }

            is Action.DisplayOrderSelected -> {
                selectDisplayOrder(action.displayOrder)
            }

            is Action.PhoneticNameDisplaySelected -> {
                selectPhoneticNameDisplay(action.phoneticNameDisplay)
            }

            is Action.DebugOptionClicked -> {
                runDebugOption(action.option)
            }
        }
    }

    private fun onItemClicked(id: SettingsItemId) {
        when (id) {
            SettingsItemId.MY_INFO -> openProfile()
            SettingsItemId.ACCOUNTS -> emitEffect(Effect.OpenAddAccount)
            SettingsItemId.DEFAULT_ACCOUNT -> emitEffect(Effect.OpenDefaultAccountPicker)
            SettingsItemId.IMPORT -> emitEffect(Effect.ShowImportDialog)
            SettingsItemId.EXPORT -> emitEffect(Effect.ShowExportDialog)
            SettingsItemId.BLOCKED_NUMBERS -> emitEffect(Effect.OpenBlockedNumbers)
            SettingsItemId.CALL_LOG_PERMISSION -> emitEffect(Effect.OpenAppPermissions)

            SettingsItemId.SORT_ORDER,
            SettingsItemId.DISPLAY_ORDER,
            SettingsItemId.PHONETIC_NAME_DISPLAY,
            SettingsItemId.ABOUT,
            SettingsItemId.DEBUG,
            -> Unit
        }
    }

    private fun copyBuildVersion() {
        val buildVersion = uiState.value.buildVersion ?: return

        emitEffect(Effect.CopyBuildVersion(buildVersion))
    }

    private fun openProfile() {
        viewModelScope.launch {
            val contactId = profile.filterNotNull().first()
                .takeIf { it.hasProfile }
                ?.contactId

            val effect = when (contactId) {
                null -> Effect.CreateProfile
                else -> Effect.OpenProfile(contactId)
            }

            emitEffect(effect)
        }
    }

    private fun selectSortOrder(sortOrder: SortOrder) {
        viewModelScope.launch {
            displaySettingsRepository.setSortOrder(sortOrder)
        }
    }

    private fun selectDisplayOrder(displayOrder: DisplayOrder) {
        viewModelScope.launch {
            displaySettingsRepository.setDisplayOrder(displayOrder)
        }
    }

    private fun selectPhoneticNameDisplay(phoneticNameDisplay: PhoneticNameDisplay) {
        viewModelScope.launch {
            displaySettingsRepository.setPhoneticNameDisplay(phoneticNameDisplay)
        }
    }

    private fun runDebugOption(option: DebugOption) {
        viewModelScope.launch {
            when (option) {
                DebugOption.ExportDatabase -> exportDatabase()
                DebugOption.SeedTestData -> seedTestData()
                DebugOption.ClearSeededTestData -> clearSeededTestData()
                DebugOption.SimulateNfcVCard -> emitEffect(Effect.ShowNfcVCardSamples)
            }
        }
    }

    private fun toEffect(result: SimImportResult): Effect {
        return when (result) {
            is SimImportResult.Success -> Effect.ShowSimImportSuccess(result.importedCount)
            is SimImportResult.Failure -> Effect.ShowSimImportFailure
        }
    }

    private fun emitEffect(effect: Effect) {
        _effects.trySend(effect)
    }

    private companion object {
        const val STATE_STOP_TIMEOUT_MILLIS = 5_000L
    }
}
