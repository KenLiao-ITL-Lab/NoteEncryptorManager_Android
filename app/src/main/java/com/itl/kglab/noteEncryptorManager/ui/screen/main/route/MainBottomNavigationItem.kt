package com.itl.kglab.noteEncryptorManager.ui.screen.main.route

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.itl.kglab.noteEncryptorManager.R
import kotlinx.serialization.Serializable

@Serializable
sealed class MainBottomNavigationItem(
    val route: String,
    @param:StringRes @get:StringRes val label: Int,
    @param:DrawableRes @get:DrawableRes val icon: Int
) {

    @Serializable
    data object Converter : MainBottomNavigationItem(
        route = "Converter",
        label = R.string.bottom_nav_item_converter,
        icon = R.drawable.icon_converter_24
    )

    @Serializable
    data object NoteList : MainBottomNavigationItem(
        route = "List",
        label = R.string.bottom_nav_item_list,
        icon = R.drawable.icon_list_24
    )

    @Serializable
    data object Setting : MainBottomNavigationItem(
        route = "Setting",
        label = R.string.bottom_nav_item_setting,
        icon = R.drawable.icon_settings_24
    )

    companion object {
        /**
         * 主導覽僅保留兩大高頻分頁（筆記首頁＋轉換）；設定改由 TopAppBar／側欄入口開啟。
         */
        fun getItemList(): List<MainBottomNavigationItem> {
            return listOf(
                NoteList,
                Converter
            )
        }
    }
}