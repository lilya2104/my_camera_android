package com.example.mycamera

import kotlinx.serialization.Serializable

sealed class MainActivityRoutes {

    @Serializable
    object Photo

    @Serializable
    object Video

    @Serializable
    object Gallery

    @Serializable
    data class GalleryElement(val uri: String)
}