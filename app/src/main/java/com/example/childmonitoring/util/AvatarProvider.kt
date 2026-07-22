package com.example.childmonitoring.ui.fragment.profile

import com.example.childmonitoring.R

object AvatarProvider {

    val CHILD_AVATAR_IDS = listOf(
        "avatar_girl_1",
        "avatar_girl_2",
        "avatar_girl_3",
        "avatar_girl_4",
        "avatar_boy_1",
        "avatar_boy_2",
        "avatar_boy_3",
        "avatar_boy_4",
    )

    fun resourceIdFor(avatarId: String): Int {
        return when (avatarId) {
            "avatar_girl_1" -> R.drawable.avatar_girl_1
            "avatar_girl_2" -> R.drawable.avatar_girl_2
            "avatar_girl_3" -> R.drawable.avatar_girl_3
            "avatar_girl_4" -> R.drawable.avatar_girl_4
            "avatar_boy_1" -> R.drawable.avatar_boy_1
            "avatar_boy_2" -> R.drawable.avatar_boy_2
            "avatar_boy_3" -> R.drawable.avatar_boy_3
            "avatar_boy_4" -> R.drawable.avatar_boy_4
            else -> R.drawable.avatar_girl_1
        }
    }
}