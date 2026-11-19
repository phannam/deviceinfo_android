package vn.npstudio.deviceinfo.feature.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import vn.npstudio.deviceinfo.common.stateflow.LoadingMode
import vn.npstudio.deviceinfo.domain.repository.NetworkRepository
import vn.npstudio.deviceinfo.ui.list.InfoListUiState
import javax.inject.Inject

@HiltViewModel
class NetworkViewModel @Inject constructor(
    repository: NetworkRepository,
) : ViewModel() {

    // Polling runs only while subscribed, like the other live tabs.
    val uiState: StateFlow<InfoListUiState> = repository.observe()
        .map { info ->
            InfoListUiState(LoadingMode.IDLE, NetworkRowMapper.sections(info), NetworkRowMapper.hero(info))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InfoListUiState())
}
