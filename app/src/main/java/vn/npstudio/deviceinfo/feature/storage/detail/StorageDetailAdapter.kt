package vn.npstudio.deviceinfo.feature.storage.detail

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.annotation.RequiresApi
import androidx.core.view.updatePaddingRelative
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.color.MaterialColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.npstudio.deviceinfo.R
import vn.npstudio.deviceinfo.databinding.ItemStorageFileBinding
import vn.npstudio.deviceinfo.databinding.ItemStorageGroupBinding
import vn.npstudio.deviceinfo.domain.model.FileCategory
import vn.npstudio.deviceinfo.domain.model.FileSource
import vn.npstudio.deviceinfo.domain.model.ScannedFile
import vn.npstudio.deviceinfo.feature.storage.iconRes
import vn.npstudio.deviceinfo.ui.format.ValueFormatter
import java.io.File
import java.time.ZoneId
import java.util.Locale

class StorageDetailAdapter(
    private val scope: CoroutineScope,
    private val onFileToggled: (String) -> Unit,
    private val onGroupToggled: (StorageDetailItem.Group) -> Unit,
    private val onGroupExpanded: (String) -> Unit,
) : ListAdapter<StorageDetailItem, RecyclerView.ViewHolder>(Diff) {

    private val thumbnails = LruCache<String, Bitmap>(64)

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is StorageDetailItem.File -> TYPE_FILE
        is StorageDetailItem.Group -> TYPE_GROUP
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_FILE) {
            FileHolder(ItemStorageFileBinding.inflate(inflater, parent, false))
        } else {
            GroupHolder(ItemStorageGroupBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = getItem(position)) {
            is StorageDetailItem.File -> (holder as FileHolder).bind(item)
            is StorageDetailItem.Group -> (holder as GroupHolder).bind(item)
        }
    }

    private inner class FileHolder(private val binding: ItemStorageFileBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: StorageDetailItem.File) {
            val context = binding.root.context
            val file = item.file
            binding.root.updatePaddingRelative(
                start = context.resources.getDimensionPixelSize(if (item.nested) R.dimen.storageThumbSize else R.dimen.smallGap),
            )
            binding.fileName.text = file.name
            binding.filePath.text = file.path?.substringBeforeLast('/', "") ?: ""
            binding.fileMeta.text = context.getString(
                R.string.value_storage_file_meta,
                ValueFormatter.dateTime(file.modifiedMillis, ZoneId.systemDefault(), Locale.getDefault()).asString(context),
                ValueFormatter.bytes(file.sizeBytes).asString(context),
            )
            binding.fileCheck.setOnCheckedChangeListener(null)
            binding.fileCheck.isChecked = item.checked
            binding.fileCheck.setOnCheckedChangeListener { _, _ -> onFileToggled(file.uri) }
            binding.root.setOnClickListener { binding.fileCheck.toggle() }
            loadThumbnail(binding.fileThumb, file)
        }
    }

    private inner class GroupHolder(private val binding: ItemStorageGroupBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: StorageDetailItem.Group) {
            val context = binding.root.context
            val first = item.group.files.first()
            binding.groupTitle.text = context.resources.getQuantityString(
                R.plurals.storage_group_items, item.group.files.size, item.group.files.size,
            )
            binding.groupName.text = first.name
            binding.groupSize.text = ValueFormatter.bytes(item.group.sizeBytes).asString(context)
            binding.groupExpand.rotation = if (item.expanded) 90f else 0f
            binding.groupCheck.setOnCheckedChangeListener(null)
            binding.groupCheck.checkedState = when (item.checked) {
                true -> com.google.android.material.checkbox.MaterialCheckBox.STATE_CHECKED
                false -> com.google.android.material.checkbox.MaterialCheckBox.STATE_UNCHECKED
                null -> com.google.android.material.checkbox.MaterialCheckBox.STATE_INDETERMINATE
            }
            binding.groupCheck.setOnClickListener { onGroupToggled(item) }
            binding.root.setOnClickListener { onGroupExpanded(item.id) }
            loadThumbnail(binding.groupThumb, first)
        }
    }

    private fun loadThumbnail(view: ImageView, file: ScannedFile) {
        view.tag = file.uri
        showIcon(view, file.category)
        val media = file.category == FileCategory.IMAGE || file.category == FileCategory.VIDEO
        if (!media || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        thumbnails.get(file.uri)?.let { return showBitmap(view, it) }
        val size = view.resources.getDimensionPixelSize(R.dimen.storageThumbSize)
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching { thumbnail(view, file, Size(size, size)) }.getOrNull()
            } ?: return@launch
            thumbnails.put(file.uri, bitmap)
            if (view.tag == file.uri) showBitmap(view, bitmap)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun thumbnail(view: ImageView, file: ScannedFile, size: Size): Bitmap {
        val path = file.path
        // file:// URIs (all-files mode) aren't served by ContentResolver.loadThumbnail.
        if (file.source != FileSource.FILE_SYSTEM || path == null) {
            return view.context.contentResolver.loadThumbnail(Uri.parse(file.uri), size, null)
        }
        return if (file.category == FileCategory.VIDEO) {
            ThumbnailUtils.createVideoThumbnail(File(path), size, null)
        } else {
            ThumbnailUtils.createImageThumbnail(File(path), size, null)
        }
    }

    private fun showIcon(view: ImageView, category: FileCategory) {
        view.scaleType = ImageView.ScaleType.CENTER_INSIDE
        view.imageTintList = ColorStateList.valueOf(MaterialColors.getColor(view, R.attr.colorPrimaryOnBackground))
        view.setImageResource(category.iconRes)
    }

    private fun showBitmap(view: ImageView, bitmap: Bitmap) {
        view.scaleType = ImageView.ScaleType.CENTER_CROP
        view.imageTintList = null
        view.setImageBitmap(bitmap)
    }

    private object Diff : DiffUtil.ItemCallback<StorageDetailItem>() {
        override fun areItemsTheSame(oldItem: StorageDetailItem, newItem: StorageDetailItem) = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: StorageDetailItem, newItem: StorageDetailItem) = oldItem == newItem
    }

    private companion object {
        const val TYPE_FILE = 0
        const val TYPE_GROUP = 1
    }
}
