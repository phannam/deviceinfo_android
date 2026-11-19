package vn.npstudio.deviceinfo.ui.list

import vn.npstudio.deviceinfo.common.text.UiText

/**
 * Horizontally scrolling cards at the top of a tab, such as one card per camera. The fragment receives the
 * tapped index; [note] is a short caveat shown under the cards.
 */
data class SelectorUiModel(
    val options: List<SelectorOptionUiModel>,
    val selected: Int,
    val note: UiText? = null,
)

data class SelectorOptionUiModel(val title: UiText, val subtitle: UiText? = null, val detail: UiText? = null)
