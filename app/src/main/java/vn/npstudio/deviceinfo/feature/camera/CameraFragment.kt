package vn.npstudio.deviceinfo.feature.camera

import androidx.fragment.app.viewModels
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.StateFlow
import vn.npstudio.deviceinfo.ui.list.InfoListFragment
import vn.npstudio.deviceinfo.ui.list.InfoListUiState

@AndroidEntryPoint
class CameraFragment : InfoListFragment() {

    private val viewModel: CameraViewModel by viewModels()

    override val uiState: StateFlow<InfoListUiState> get() = viewModel.uiState

    override fun onOptionSelected(index: Int) = viewModel.selectCamera(index)
}
