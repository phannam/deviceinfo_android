package vn.npstudio.deviceinfo.feature.storage.clean

import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.checkbox.MaterialCheckBox
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.databinding.ItemCleanEntryBinding
import vn.npstudio.deviceinfo.databinding.ItemCleanHeaderBinding
import vn.npstudio.deviceinfo.domain.model.ApkStatus
import vn.npstudio.deviceinfo.ui.format.ValueFormatter

class StorageCleanAdapter(
    private val scope: CoroutineScope,
    private val onHeaderClicked: (CleanGroup) -> Unit,
    private val onHeaderChecked: (CleanGroup) -> Unit,
    private val onEntryToggled: (String) -> Unit,
    private val onAppClicked: (String) -> Unit,
    private val onUsageAccessClicked: () -> Unit,
) : ListAdapter<CleanItem, RecyclerView.ViewHolder>(Diff) {

    private val icons = HashMap<String, Drawable>()

    override fun getItemViewType(position: Int) = if (getItem(position) is CleanItem.Header) TYPE_HEADER else TYPE_ENTRY

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_HEADER) {
            HeaderHolder(ItemCleanHeaderBinding.inflate(inflater, parent, false))
        } else {
            EntryHolder(ItemCleanEntryBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is CleanItem.Header -> (holder as HeaderHolder).bind(item)
            else -> (holder as EntryHolder).bind(item)
        }
    }

    private inner class HeaderHolder(private val binding: ItemCleanHeaderBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CleanItem.Header) {
            val context = binding.root.context
            val (title, icon) = when (item.group) {
                CleanGroup.CACHE -> R.string.storage_clean_cache to R.drawable.ic_cleaning
                CleanGroup.EMPTY -> R.string.storage_clean_empty to R.drawable.ic_file
                CleanGroup.APK -> R.string.storage_clean_apk to R.drawable.ic_android
            }
            binding.headerIcon.setImageResource(icon)
            binding.headerTitle.setText(title)
            binding.headerSubtitle.text = context.resources.getQuantityString(R.plurals.storage_group_items, item.count, item.count)
            binding.headerSize.text = ValueFormatter.bytes(item.bytes).asString(context)
            binding.headerExpand.rotation = if (item.expanded) 90f else 0f
            binding.headerCheck.isVisible = item.checkable
            binding.headerCheck.checkedState = when (item.checked) {
                true -> MaterialCheckBox.STATE_CHECKED
                false -> MaterialCheckBox.STATE_UNCHECKED
                null -> MaterialCheckBox.STATE_INDETERMINATE
            }
            binding.headerCheck.setOnClickListener { onHeaderChecked(item.group) }
            binding.root.setOnClickListener { onHeaderClicked(item.group) }
        }
    }

    private inner class EntryHolder(private val binding: ItemCleanEntryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CleanItem) {
            val context = binding.root.context
            binding.entryCheck.setOnCheckedChangeListener(null)
            binding.entryIcon.tag = null
            when (item) {
                is CleanItem.App -> {
                    binding.entryName.text = item.cache.label
                    binding.entryDetail.setText(R.string.storage_clean_cache_hint)
                    binding.entrySize.text = ValueFormatter.bytes(item.cache.cacheBytes).asString(context)
                    binding.entryCheck.isVisible = false
                    loadAppIcon(binding.entryIcon, item.cache.packageName)
                    binding.root.setOnClickListener { onAppClicked(item.cache.packageName) }
                }
                CleanItem.UsageAccess -> {
                    binding.entryName.setText(R.string.storage_clean_usage_access)
                    binding.entryDetail.setText(R.string.storage_clean_usage_access_hint)
                    binding.entrySize.text = ""
                    binding.entryCheck.isVisible = false
                    binding.entryIcon.setImageResource(R.drawable.ic_lock)
                    binding.root.setOnClickListener { onUsageAccessClicked() }
                }
                is CleanItem.Entry -> {
                    binding.entryName.text = item.name
                    val apk = item.apk
                    binding.entryDetail.text = if (apk != null) {
                        listOfNotNull(apk.versionName, context.getString(apk.status.labelRes)).joinToString(" · ")
                    } else {
                        item.path?.substringBeforeLast('/', "").orEmpty()
                    }
                    binding.entrySize.text = if (item.bytes > 0) ValueFormatter.bytes(item.bytes).asString(context) else ""
                    binding.entryIcon.setImageResource(
                        when {
                            apk != null -> R.drawable.ic_android
                            item.directory -> R.drawable.ic_sd_storage
                            else -> R.drawable.ic_file
                        },
                    )
                    apk?.packageName?.let { loadApkIcon(binding.entryIcon, item) }
                    binding.entryCheck.isVisible = true
                    binding.entryCheck.isChecked = item.checked
                    binding.entryCheck.setOnCheckedChangeListener { _, _ -> onEntryToggled(item.target.uri) }
                    binding.root.setOnClickListener { binding.entryCheck.toggle() }
                }
                is CleanItem.Header -> Unit
            }
        }
    }

    private fun loadAppIcon(view: ImageView, packageName: String) {
        view.setImageResource(R.drawable.ic_android)
        loadIcon(view, packageName) { view.context.packageManager.getApplicationIcon(packageName) }
    }

    /** Installed apps reuse their launcher icon; others keep the generic one. */
    private fun loadApkIcon(view: ImageView, item: CleanItem.Entry) {
        val packageName = item.apk?.packageName ?: return
        loadIcon(view, item.target.uri) { view.context.packageManager.getApplicationIcon(packageName) }
    }

    private fun loadIcon(view: ImageView, key: String, load: () -> Drawable) {
        view.tag = key
        icons[key]?.let { return view.setImageDrawable(it) }
        scope.launch {
            val icon = withContext(Dispatchers.IO) { runCatching(load).getOrNull() } ?: return@launch
            icons[key] = icon
            if (view.tag == key) view.setImageDrawable(icon)
        }
    }

    private object Diff : DiffUtil.ItemCallback<CleanItem>() {
        override fun areItemsTheSame(oldItem: CleanItem, newItem: CleanItem) = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: CleanItem, newItem: CleanItem) = oldItem == newItem
    }

    private companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ENTRY = 1
    }
}

val ApkStatus.labelRes: Int
    get() = when (this) {
        ApkStatus.OLD_VERSION -> R.string.storage_apk_old
        ApkStatus.INSTALLED -> R.string.storage_apk_installed
        ApkStatus.NEWER_VERSION -> R.string.storage_apk_newer
        ApkStatus.NOT_INSTALLED -> R.string.storage_apk_not_installed
        ApkStatus.INVALID -> R.string.storage_apk_invalid
    }
