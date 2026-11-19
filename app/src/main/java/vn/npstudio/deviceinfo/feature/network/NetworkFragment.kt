package vn.npstudio.deviceinfo.feature.network

import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.StateFlow
import vn.npstudio.deviceinfo.ui.list.InfoListFragment
import vn.npstudio.deviceinfo.ui.list.InfoListUiState

@AndroidEntryPoint
class NetworkFragment : InfoListFragment() {

    private val viewModel: NetworkViewModel by viewModels()

    override val uiState: StateFlow<InfoListUiState> get() = viewModel.uiState
}
