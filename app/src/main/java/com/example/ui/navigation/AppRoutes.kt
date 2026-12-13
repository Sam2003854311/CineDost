package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object SearchRoute

@Serializable
object MySpaceRoute

@Serializable
object AdminRoute

@Serializable
data class TitleDetailRoute(val titleId: String)

@Serializable
data class PlayerRoute(val titleId: String, val episodeId: String = "")

@Serializable
data class AdminEditorRoute(val titleId: String = "")
