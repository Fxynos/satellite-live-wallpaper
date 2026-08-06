package com.vl.satellitelivewallpaper.domain.manager

import com.vl.satellitelivewallpaper.domain.boundary.Scene
import com.vl.satellitelivewallpaper.domain.boundary.ModelPainter
import com.vl.satellitelivewallpaper.domain.boundary.Painting
import com.vl.satellitelivewallpaper.domain.boundary.SkyboxPainter
import com.vl.satellitelivewallpaper.domain.entity.Model
import java.util.LinkedList

class GraphicsManager(
    val modelPainter: ModelPainter,
    val skyboxPainter: SkyboxPainter,
    val scene: Scene
) {
    private val modelCache = HashMap<Model, Painting>()
    private val skyboxCache = HashMap<String /* asset name */, Painting>()

    fun draw(model: Model) {
        if (!modelCache.containsKey(model))
            modelCache[model] = modelPainter.prepare(
                (0 until model.facetsCount)
                    .asSequence()
                    .map(model::getFacet)
                    .toCollection(LinkedList())
            )

        modelCache[model]!!.paint()
    }

    fun drawSkybox(asset: String) {
        if (!skyboxCache.containsKey(asset))
            skyboxCache[asset] = skyboxPainter.prepare(asset)

        skyboxCache[asset]!!.paint()
    }

    fun drawSkybox(vararg assets: String) {
        val key = assets.joinToString(",")

        if (!skyboxCache.containsKey(key))
            skyboxCache[key] = skyboxPainter.prepare(*assets)

        skyboxCache[key]!!.paint()
    }
}