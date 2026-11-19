package vn.npstudio.deviceinfo.feature.storage

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import dagger.hilt.android.AndroidEntryPoint
import vn.npstudio.deviceinfo.common.extension.applySystemBarPadding
import vn.npstudio.deviceinfo.common.extension.collectWithLifecycle
import vn.npstudio.deviceinfo.databinding.FragmentStorageBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageLegendBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageVolumeBinding
import vn.npstudio.deviceinfo.feature.storage.analysis.StorageAnalysisActivity
import vn.npstudio.deviceinfo.feature.storage.clean.StorageCleanActivity

@AndroidEntryPoint
class StorageFragment : Fragment() {

    private var _binding: FragmentStorageBinding? = null
    private val binding get() = checkNotNull(_binding)
    private val viewModel: StorageViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentStorageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.storageScroll.applySystemBarPadding()
        viewModel.uiState.collectWithLifecycle(viewLifecycleOwner, Lifecycle.State.STARTED) { state ->
            binding.loadingIndicator.isVisible = state.loading
            bindVolumes(listOfNotNull(state.ram) + state.volumes)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun bindVolumes(volumes: List<StorageVolumeUiModel>) {
        val container = binding.volumes
        container.removeAllViews()
        volumes.forEach { model ->
            val card = ItemStorageVolumeBinding.inflate(layoutInflater, container, true)
            val context = card.root.context
            card.volumeIcon.setImageResource(model.icon)
            card.volumeTitle.text = model.title.asString(context)
            card.volumeType.text = model.type
            card.volumeType.isVisible = model.type != null
            card.volumePercent.text = model.usedPercent.asString(context)
            card.volumeSummary.text = model.summary.asString(context)
            card.volumeBar.setSegments(model.segments.map { it.fraction to ContextCompat.getColor(context, it.color) })
            model.segments.forEach { segment ->
                val legend = ItemStorageLegendBinding.inflate(layoutInflater, card.volumeLegend, true)
                legend.legendDot.background.mutate().setTint(ContextCompat.getColor(context, segment.color))
                legend.legendLabel.setText(segment.label)
                legend.legendValue.text = segment.value.asString(context)
            }
            card.volumeActions.isVisible = model.showActions
            card.cleanButton.isVisible = CLEAN_ENABLED
            card.cleanButton.setOnClickListener { startActivity(StorageCleanActivity.intent(requireContext())) }
            if (!CLEAN_ENABLED) card.analyzeButton.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginStart = 0 }
            card.analyzeButton.setOnClickListener { startActivity(StorageAnalysisActivity.intent(requireContext())) }
        }
    }

    private companion object {
        // Clean needs all-files access to find data; kept but hidden while the app uses MediaStore + SAF only.
        const val CLEAN_ENABLED = false
    }
}
