package vn.npstudio.deviceinfo.feature.storage.analysis

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.GridLayout
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import dagger.hilt.android.AndroidEntryPoint
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.extension.applySystemBarPadding
import vn.npstudio.deviceinfo.common.extension.collectWithLifecycle
import vn.npstudio.deviceinfo.data.source.AllFilesDataSourceImpl
import vn.npstudio.deviceinfo.data.source.DocumentTreeDataSourceImpl
import vn.npstudio.deviceinfo.data.source.MediaStoreFileDataSourceImpl
import vn.npstudio.deviceinfo.databinding.ActivityStorageAnalysisBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageFindingBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageLegendBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageTreeBinding
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.MediaAccess
import vn.npstudio.deviceinfo.feature.storage.colorRes
import vn.npstudio.deviceinfo.feature.storage.detail.StorageDetailActivity
import vn.npstudio.deviceinfo.feature.storage.detail.StorageDetailKind
import vn.npstudio.deviceinfo.feature.storage.labelRes
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

@AndroidEntryPoint
class StorageAnalysisActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStorageAnalysisBinding
    private val viewModel: StorageAnalysisViewModel by viewModels()

    private val mediaPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.onResumed()
    }

    private val openTree = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.onTreeGranted(it.toString()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityStorageAnalysisBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar) { appBar, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            appBar.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            insets
        }
        binding.scrollView.applySystemBarPadding()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.grantMediaButton.setOnClickListener {
            if (viewModel.uiState.value.allFilesAccess) requestAllFilesAccess()
            else mediaPermissions.launch(MediaStoreFileDataSourceImpl.requestPermissions)
        }
        binding.addFolderButton.setOnClickListener { runCatching { openTree.launch(null) } }

        viewModel.uiState.collectWithLifecycle(this) { render(it) }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }

    private fun render(state: StorageAnalysisUiState) {
        binding.scanProgress.isVisible = state.scanning || state.duplicates == null
        renderChart(state)
        binding.foldersHint.isVisible = !state.allFilesAccess
        binding.treeList.isVisible = !state.allFilesAccess
        binding.addFolderButton.isVisible = !state.allFilesAccess
        binding.grantMediaButton.setText(
            if (state.allFilesAccess) R.string.storage_access_all_files_grant else R.string.storage_access_media_grant,
        )
        binding.mediaAccessText.setText(
            when {
                state.allFilesAccess && state.mediaAccess == MediaAccess.FULL -> R.string.storage_access_all_files_full
                state.allFilesAccess -> R.string.storage_access_all_files_none
                else -> mediaAccessText(state.mediaAccess)
            },
        )
        binding.grantMediaButton.isVisible = state.mediaAccess != MediaAccess.FULL
        binding.treeList.removeAllViews()
        if (!state.allFilesAccess) state.trees.forEach { tree ->
            val row = ItemStorageTreeBinding.inflate(layoutInflater, binding.treeList, true)
            row.treePath.text = treePath(tree)
            row.treeRemove.setOnClickListener { viewModel.onTreeRemoved(tree) }
        }
        renderFindings(state)
    }

    private fun mediaAccessText(access: MediaAccess) = when (access) {
        MediaAccess.FULL -> R.string.storage_access_media_full
        MediaAccess.PARTIAL -> if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            R.string.storage_access_media_read_only
        } else {
            R.string.storage_access_media_partial
        }
        MediaAccess.NONE -> R.string.storage_access_media_none
    }

    // Android 11+: the system settings page; older versions use the plain storage runtime permissions.
    private fun requestAllFilesAccess() {
        val intents = AllFilesDataSourceImpl.settingsIntents(this)
        if (intents.isEmpty()) {
            mediaPermissions.launch(AllFilesDataSourceImpl.LEGACY_PERMISSIONS)
            return
        }
        intents.firstOrNull { runCatching { startActivity(it) }.isSuccess }
    }

    private fun renderChart(state: StorageAnalysisUiState) {
        val scanned = state.categories.values.sum()
        // Percentages are of the scanned bytes so the ring is always complete.
        val whole = scanned.coerceAtLeast(1)
        binding.scannedTotal.text = ValueFormatter.bytes(scanned).asString(this)
        binding.donut.setSegments(
            state.categories.map { (category, bytes) -> bytes.toFloat() / whole to color(category) },
        )
        val legend = binding.categoryLegend
        legend.removeAllViews()
        state.categories.forEach { (category, bytes) ->
            val item = ItemStorageLegendBinding.inflate(layoutInflater, legend, false)
            item.legendDot.background.mutate().setTint(color(category))
            item.legendLabel.setText(category.labelRes)
            item.legendValue.text = getString(
                R.string.value_storage_category,
                ValueFormatter.bytes(bytes).asString(this),
                bytes * 100.0 / whole,
            )
            val params = GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f))
            params.width = 0
            params.marginEnd = resources.getDimensionPixelSize(R.dimen.smallGap)
            legend.addView(item.root, params)
        }
    }

    private fun renderFindings(state: StorageAnalysisUiState) {
        val container = binding.findings
        container.removeAllViews()
        listOf(
            Triple(StorageDetailKind.REDUNDANT, state.redundant, R.string.storage_redundant_description),
            Triple(StorageDetailKind.LARGE, state.large, R.string.storage_large_description),
            Triple(StorageDetailKind.RECENT, state.recent, R.string.storage_recent_description),
            Triple(StorageDetailKind.DUPLICATE, state.duplicates, R.string.storage_duplicate_description),
        ).forEach { (kind, summary, description) ->
            val card = ItemStorageFindingBinding.inflate(layoutInflater, container, true)
            card.findingTitle.setText(kind.titleRes)
            card.findingAmount.text = summary?.let { ValueFormatter.bytes(it.bytes).asString(this) } ?: "…"
            card.findingDescription.text = getString(description, summary?.count ?: 0)
            card.findingDetails.isEnabled = summary != null && !state.scanning
            card.findingDetails.setOnClickListener { startActivity(StorageDetailActivity.intent(this, kind)) }
        }
    }

    private fun color(category: FileCategory) = ContextCompat.getColor(this, category.colorRes)

    private fun treePath(tree: String): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(Uri.parse(tree)) }.getOrNull()
        return docId?.let { DocumentTreeDataSourceImpl.displayPath(it) } ?: docId ?: tree
    }

    companion object {
        fun intent(context: Context) = Intent(context, StorageAnalysisActivity::class.java)
    }
}
