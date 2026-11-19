package vn.npstudio.deviceinfo.feature.storage.clean

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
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
import vn.npstudio.deviceinfo.databinding.ActivityStorageCleanBinding
import vn.npstudio.deviceinfo.feature.storage.detail.StorageDetailEffect
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

@AndroidEntryPoint
class StorageCleanActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStorageCleanBinding
    private val viewModel: StorageCleanViewModel by viewModels()
    private var pendingConsent: Set<String> = emptySet()

    private val consent = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        viewModel.onConsentResult(pendingConsent, result.resultCode == Activity.RESULT_OK)
        pendingConsent = emptySet()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        binding = ActivityStorageCleanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        pendingConsent = savedInstanceState?.getStringArrayList(KEY_PENDING)?.toSet().orEmpty()
        ViewCompat.setOnApplyWindowInsetsListener(binding.appBar) { appBar, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            appBar.updatePadding(left = bars.left, top = bars.top, right = bars.right)
            insets
        }
        binding.bottomBar.applySystemBarPadding()
        binding.toolbar.setNavigationOnClickListener { finish() }

        val adapter = StorageCleanAdapter(
            scope = lifecycleScope,
            onHeaderClicked = viewModel::onHeaderClicked,
            onHeaderChecked = viewModel::onHeaderChecked,
            onEntryToggled = viewModel::onEntryToggled,
            onAppClicked = ::openAppInfo,
            onUsageAccessClicked = { open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
        )
        binding.cleanList.adapter = adapter
        binding.cleanList.itemAnimator = null
        binding.cleanButton.setOnClickListener { confirmClean() }

        viewModel.uiState.collectWithLifecycle(this) { state ->
            binding.loading.isVisible = state.loading
            binding.totalAmount.text = ValueFormatter.bytes(state.totalBytes).asString(this)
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

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(KEY_PENDING, ArrayList(pendingConsent))
    }

    private fun openAppInfo(packageName: String) {
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
    }

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    private fun confirmClean() {
        val count = viewModel.uiState.value.selectedCount
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.storage_clean_confirm_title)
            .setMessage(resources.getQuantityString(R.plurals.storage_clean_confirm, count, count))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.storage_action_clean) { _, _ -> viewModel.onCleanClicked() }
            .show()
    }

    companion object {
        private const val KEY_PENDING = "pending_consent"

        fun intent(context: Context) = Intent(context, StorageCleanActivity::class.java)
    }
}
