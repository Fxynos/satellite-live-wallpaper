package com.vl.satellitelivewallpaper.domain.boundary

interface SkyboxPainter {
    fun prepare(assetPath: String): Painting
}