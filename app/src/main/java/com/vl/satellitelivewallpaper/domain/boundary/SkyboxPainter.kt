package com.vl.satellitelivewallpaper.domain.boundary

interface SkyboxPainter {
    fun prepare(asset: String): Painting
    fun prepare(vararg assets: String): Painting
}