package com.vl.satellitelivewallpaper.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLUtils
import com.vl.satellitelivewallpaper.domain.boundary.Painting
import com.vl.satellitelivewallpaper.domain.boundary.SkyboxPainter
import java.util.LinkedList
import javax.microedition.khronos.opengles.GL10
import androidx.core.graphics.createBitmap

class GLSkyboxPainter(
    private val context: Context,
    private val gl: GL10
) : SkyboxPainter {
    /**
     * OpenGL 1 ES supports only POT (power-of-two) textures.
     *
     * Please consider that single-asset skybox texture in cross shape
     * is always NPOT (because of ratio 4x3) and can't be rendered using OpenGL 1 ES.
     *
     * @param asset asset filename: skybox cube represented in single image
     */
    override fun prepare(asset: String): Painting {
        val skyboxTexture = loadGlTexture(asset)
        val verticesBuffer = GLAppUtils.allocateFloatBuffer(getVerticesCombinations())
        val texCoordBuffer = GLAppUtils.allocateFloatBuffer(getCrossShapedAssetSkyboxTextureVerticesCombinations())

        return Painting {
            gl.apply { // GL10 doesn't support `GL_TEXTURE_CUBE_MAP`
                glEnable(GL10.GL_TEXTURE_2D)
                glEnableClientState(GL10.GL_VERTEX_ARRAY)
                glEnableClientState(GL10.GL_TEXTURE_COORD_ARRAY)

                glBindTexture(GL10.GL_TEXTURE_2D, skyboxTexture)
                glVertexPointer(3, GL10.GL_FLOAT, 0, verticesBuffer)
                glTexCoordPointer(2, GL10.GL_FLOAT, 0, texCoordBuffer)

                glColor4f(1f, 1f, 1f, 1f)

                // 6 facets of cube = 12 triangles = 36 vertices
                glDrawArrays(GL10.GL_TRIANGLES, 0, 36)

                glDisableClientState(GL10.GL_VERTEX_ARRAY)
                glDisableClientState(GL10.GL_TEXTURE_COORD_ARRAY)

                glDisable(GL10.GL_TEXTURE_2D)
                glDisableClientState(GL10.GL_VERTEX_ARRAY)
                glDisableClientState(GL10.GL_TEXTURE_COORD_ARRAY)
            }
        }
    }

    /**
     * @param assets assets filenames in specific order of facets: x=-1, x=1, y=-1, y=1, z=-1, z=1
     */
    override fun prepare(vararg assets: String): Painting {
        require(assets.size == 6) {
            "Expected 6 assets to draw skybox: ${assets.size} got"
        }

        val textures: List<Int> = assets.map(this::loadGlTexture)
        val verticesBuffer = GLAppUtils.allocateFloatBuffer(getVerticesCombinations())
        val texCoordBuffer = GLAppUtils.allocateFloatBuffer(
            floatArrayOf( // triangulated quad
                0f, 0f, // A
                0f, 1f, // B
                1f, 1f, // C

                0f, 0f, // A
                1f, 1f, // C
                1f, 0f  // D
            ).repeated(6)
        )

        return Painting {
            gl.apply {
                glEnable(GL10.GL_TEXTURE_2D)
                glEnableClientState(GL10.GL_VERTEX_ARRAY)
                glEnableClientState(GL10.GL_TEXTURE_COORD_ARRAY)

                glVertexPointer(3, GL10.GL_FLOAT, 0, verticesBuffer)
                glTexCoordPointer(2, GL10.GL_FLOAT, 0, texCoordBuffer)

                glColor4f(1f, 1f, 1f, 1f)

                // draw each of 6 facets in skybox (each quad facet - 2 triangles)
                for (i in textures.indices) {
                    glBindTexture(GL10.GL_TEXTURE_2D, textures[i])
                    glDrawArrays(GL10.GL_TRIANGLES, i * 6, (i + 1) * 6)
                }

                glDisable(GL10.GL_TEXTURE_2D)
                glDisableClientState(GL10.GL_VERTEX_ARRAY)
                glDisableClientState(GL10.GL_TEXTURE_COORD_ARRAY)
            }
        }
    }

    private fun loadGlTexture(asset: String): Int {
        val skyboxTexturePointer = IntArray(1)
        gl.glGenTextures(1, skyboxTexturePointer, 0)
        gl.glBindTexture(GL10.GL_TEXTURE_2D, skyboxTexturePointer[0])

        gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MIN_FILTER, GL10.GL_LINEAR.toFloat())
        gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_MAG_FILTER, GL10.GL_LINEAR.toFloat())
        gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_WRAP_S, GL10.GL_CLAMP_TO_EDGE.toFloat())
        gl.glTexParameterf(GL10.GL_TEXTURE_2D, GL10.GL_TEXTURE_WRAP_T, GL10.GL_CLAMP_TO_EDGE.toFloat())

        GLUtils.texImage2D(GL10.GL_TEXTURE_2D, 0, readBitmap(asset), 0)
        return skyboxTexturePointer[0]
    }

    private fun readBitmap(asset: String): Bitmap =
        BitmapFactory.decodeStream(context.assets.open(asset))

    /**
     * For debug purposes
     */
    private fun createMagentaBitmap(): Bitmap =
        createBitmap(64, 64).apply {
            eraseColor(android.graphics.Color.MAGENTA)
        }

    /**
     * Returns flattened coordinates of quad facets: x=-1, x=1, y=-1, y=1, z=-1, z=1.
     *
     * Note: in OpenGL axes is located as right-handed, in convenience to physics.
     * So, x-axis forwarded to the right, y - to the top, z - to the screen.
     */
    private fun getVerticesCombinations(): FloatArray =
        (0 .. 2).asSequence().flatMap { i ->
            sequenceOf(-1f, 1f).flatMap { newCoordinate ->
                sequenceOf( // triangulated quad
                    listOf(-1f, -1f),
                    listOf(-1f, 1f),
                    listOf(1f, 1f),

                    listOf(-1f, -1f),
                    listOf(1f, 1f),
                    listOf(1f, -1f)
                ).map { slice2d ->
                    LinkedList(slice2d).apply { add(i, newCoordinate) }
                }.flatMap { verticesList -> verticesList.asSequence() }
            }
        }.toList().toFloatArray()

    private fun getCrossShapedAssetSkyboxTextureVerticesCombinations(): FloatArray =
        sequenceOf( // quads indices (imagine cubemap of quads 4x3)
            floatArrayOf(1f, 0f),
            floatArrayOf(1f, 2f),

            floatArrayOf(2f, 1f),
            floatArrayOf(0f, 1f),

            floatArrayOf(1f, 1f),
            floatArrayOf(3f, 1f)
        ).flatMap { quadPos -> // quads coordinates (triangulated)
            sequenceOf(
                floatArrayOf(0f, 0f),
                floatArrayOf(0f, 1f),
                floatArrayOf(1f, 1f),

                floatArrayOf(0f, 0f),
                floatArrayOf(1f, 1f),
                floatArrayOf(1f, 0f)
            ).flatMap { localPos -> // to global texture coordinates
                sequenceOf(
                    (localPos[0] + quadPos[0]) / 4,
                    (localPos[1] + quadPos[1]) / 3
                )
            }
        }.toList().toFloatArray()
}

private fun FloatArray.repeated(times: Int) = FloatArray(size * times) { i ->
    get(i % size)
}