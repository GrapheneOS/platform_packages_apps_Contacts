package com.android.contacts.ui.home.screen

import androidx.lifecycle.SavedStateHandle
import com.android.contacts.ui.common.state.ScreenStateHolder
import com.android.contacts.ui.home.screen.model.HomeEffect
import com.android.contacts.ui.home.screen.model.HomeState
import dagger.hilt.android.scopes.ViewModelScoped
import javax.inject.Inject

@ViewModelScoped
internal class HomeStateHolder @Inject constructor(
    savedStateHandle: SavedStateHandle,
) : ScreenStateHolder<HomeState, HomeEffect>(
    savedStateHandle.getMutableStateFlow(KEY_STATE, HomeState()),
) {

    private companion object {
        const val KEY_STATE = "state"
    }
}
