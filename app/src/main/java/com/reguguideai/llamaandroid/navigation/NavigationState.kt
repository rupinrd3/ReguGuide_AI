package com.reguchatai.llamaandroid.navigation

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class NavigationState(
    val currentRoute: String,
    val conversationId: String? = null,
    val backStackRoutes: List<String> = emptyList()
) : Parcelable {

    override fun describeContents(): Int = 0
}