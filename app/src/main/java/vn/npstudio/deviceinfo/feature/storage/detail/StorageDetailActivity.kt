package vn.npstudio.deviceinfo.feature.storage.detail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.common.extension.applySystemBarPadding
import vn.npstudio.deviceinfo.common.extension.collectWithLifecycle
import vn.npstudio.deviceinfo.databinding.ActivityStorageDetailBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageLegendBinding
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

@AndroidEntryPoint
class StorageDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStorageDetailBinding
    private val viewModel: StorageDetailViewModel by viewModels()
    private var pendingConsent: Set<String> = emptySet()

    private val consent = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onConsentResult(pendingConsent, result.resultCode == Activity.RESULT_OK)
        pendingConsent = emptySet()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityStorageDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        pendingConsent = savedInstanceState?.getStringArrayList(KEY_PENDING)?.toSet().orEmpty()
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar) { appBar, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            appBar.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            insets
        }
        binding.bottomBar.applySystemBarPadding()
        binding.toolbar.setTitle(viewModel.kind.titleRes)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val adapter = StorageDetailAdapter(
            scope = lifecycleScope,
            onFileToggled = viewModel::onFileToggled,
            onGroupToggled = { viewModel.onGroupToggled(it.group) },
            onGroupExpanded = viewModel::onGroupExpanded,
        )
        binding.fileList.adapter = adapter
        binding.fileList.itemAnimator = null
        val isList = viewModel.kind != StorageDetailKind.REDUNDANT
        binding.fileList.isVisible = isList
        binding.redundantCounts.isVisible = !isList
        binding.sortButton.isVisible = viewModel.kind == StorageDetailKind.DUPLICATE
        binding.sortButton.setOnClickListener { showSortDialog() }
        binding.cleanButton.setOnClickListener { confirmClean() }

        viewModel.uiState.collectWithLifecycle(this) { state ->
            binding.loading.isVisible = state.loading
            binding.headerAmount.text = ValueFormatter.bytes(state.totalBytes).asString(this)
            binding.headerCount.text = resources.getQuantityString(R.plurals.storage_items_found, state.count, state.count)
            binding.empty.isVisible = !state.loading && state.count == 0
            state.redundant?.let(::bindRedundant)
            adapter.submitList(state.items)
            binding.cleanButton.isEnabled = state.selectedCount > 0 && !state.deleting
            binding.cleanButton.text = if (state.selectedCount > 0) {
                getString(R.string.storage_clean_amount, ValueFormatter.bytes(state.selectedBytes).asString(this))
            } else {
                getString(R.string.storage_action_clean)
            }
        }
        viewModel.effect.collectWithLifecycle(this) { effect ->
            when (effect) {
                is StorageDetailEffect.RequestConsent -> {
                    pendingConsent = effect.uris
                    consent.launch(IntentSenderRequest.Builder(effect.sender).build())
                }
                is StorageDetailEffect.Deleted -> {
                    val message = if (effect.failed == 0) {
                        resources.getQuantityString(R.plurals.storage_deleted, effect.count, effect.count)
                    } else {
                        getString(R.string.storage_deleted_partial, effect.count, effect.failed)
                    }
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_PENDING, ArrayList(pendingConsent))
    }

    private fun bindRedundant(counts: RedundantCounts) {
        val container = binding.redundantCounts
        container.removeAllViews()
        listOf(
            R.string.storage_redundant_empty_files to counts.emptyFiles,
            R.string.storage_redundant_empty_dirs to counts.emptyDirectories,
            R.string.storage_redundant_logs to counts.logs,
            R.string.storage_redundant_temps to counts.temps,
        ).forEach { (label, count) ->
            val row = ItemStorageLegendBinding.inflate(layoutInflater, container, true)
            row.legendDot.isVisible = false
            row.legendLabel.setText(label)
            row.legendValue.text = count.toString()
        }
    }

    private fun showSortDialog() {
        val sorts = DuplicateSort.entries
        val labels = arrayOf(getString(R.string.storage_sort_size), getString(R.string.storage_sort_count))
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.storage_sort)
            .setSingleChoiceItems(labels, sorts.indexOf(viewModel.uiState.value.sort)) { dialog, which ->
                viewModel.onSortChanged(sorts[which])
                dialog.dismiss()
            }
            .show()
    }

    private fun confirmClean() {
        val state = viewModel.uiState.value
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.storage_clean_confirm_title)
            .setMessage(
                resources.getQuantityString(R.plurals.storage_clean_confirm, state.selectedCount, state.selectedCount),
            )
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.storage_action_clean) { _, _ -> viewModel.onCleanClicked() }
            .show()
    }

    companion object {
        private const val KEY_PENDING = "pending_consent"

        fun intent(context: Context, kind: StorageDetailKind): Intent =
            Intent(context, StorageDetailActivity::class.java).putExtra(StorageDetailViewModel.EXTRA_KIND, kind.name)
    }
}
