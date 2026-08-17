package com.trove.journal.data.models

import androidx.annotation.DrawableRes
import com.trove.journal.R

data class AvatarOption(
    val key: String,
    val title: String,
    @DrawableRes val drawableRes: Int
) {
    companion object {
        val ALL: List<AvatarOption> = listOf(
            AvatarOption("avatar_bunny", "Bunny", R.drawable.avatar_bunny),
            AvatarOption("avatar_fox", "Fox", R.drawable.avatar_fox),
            AvatarOption("avatar_bear", "Bear", R.drawable.avatar_bear),
            AvatarOption("avatar_deer", "Deer", R.drawable.avatar_deer),
            AvatarOption("avatar_cat_cream", "Amber Cat", R.drawable.avatar_cat_cream),
            AvatarOption("avatar_cat_grey", "Silver Cat", R.drawable.avatar_cat_grey)
        )

        fun getDrawable(key: String?): Int {
            return ALL.firstOrNull { it.key == key }?.drawableRes ?: R.drawable.avatar_bunny
        }
    }
}
