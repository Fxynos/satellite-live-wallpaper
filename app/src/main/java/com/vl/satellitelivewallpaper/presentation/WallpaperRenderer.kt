package com.vl.satellitelivewallpaper.presentation

import android.animation.ValueAnimator
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.animation.LinearInterpolator
import com.vl.satellitelivewallpaper.data.GLAppUtils.checkError
import com.vl.satellitelivewallpaper.data.GLModelPainter
import com.vl.satellitelivewallpaper.data.GLScene
import com.vl.satellitelivewallpaper.data.GLSkyboxPainter
import com.vl.satellitelivewallpaper.data.Parser
import com.vl.satellitelivewallpaper.domain.entity.Color
import com.vl.satellitelivewallpaper.domain.entity.Model
import com.vl.satellitelivewallpaper.domain.entity.Vertex
import com.vl.satellitelivewallpaper.domain.manager.GraphicsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.concurrent.Volatile
import kotlin.math.acos
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.seconds

class WallpaperRenderer(private val context: Context): GLSurfaceView.Renderer, SensorEventListener {
    companion object {
        private const val TAG = "WallpaperRenderer"
        private val ASSETS_SKYBOX = arrayOf(
            "cubemap/left.png",
            "cubemap/right.png",
            "cubemap/front.png",
            "cubemap/back.png",
            "cubemap/bottom.png",
            "cubemap/top.png"
        )

        private fun sqr(value: Float) = value.pow(2)
    }

    private lateinit var graphicsManager: GraphicsManager
    private lateinit var earthModel: Model
    private lateinit var satelliteModel: Model

    private val fps = AtomicInteger(0)
    private val fpsCounter = flow {
        while (true) {
            delay(3.seconds)
            emit(fps.get() / 3)
            fps.set(0)
        }
    }
    private val scope = CoroutineScope(Dispatchers.IO)

    private val sensorManager = context.getSystemService(SensorManager::class.java).apply {
        registerListener(
            this@WallpaperRenderer,
            getDefaultSensor(Sensor.TYPE_GRAVITY), // TODO use magnet sensor to get Y-rotation
            SensorManager.SENSOR_DELAY_UI
        )
    }
    @Volatile private var sceneRotation = 0f to Vertex(0f, 0f, 0f) // degree to vector

    private val earthRotationAnimator = ValueAnimator().apply {
        setFloatValues(0f, 360f)
        interpolator = LinearInterpolator()
        duration = 60_000
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        start()
    }

    override fun onSensorChanged(event: SensorEvent) {
        // rotates gravity vector from (0; -1; 0) to following vector
        val (x, y, z) = event.values
        // scalar product of vectors is cos of angle between them
        // vector product is a normal of plane of these vectors n(-z; 0; x)
        val radiansAngle = -acos(y / sqrt(sqr(x) + sqr(y) + sqr(z)))
        val degreeAngle = radiansAngle * 180 / Math.PI.toFloat()
        sceneRotation = degreeAngle to Vertex(-z, 0f, x)
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit

    override fun onSurfaceCreated(gl: GL10, config: EGLConfig) {
        Log.d(TAG, "Surface created")
        scope.launch { fpsCounter.collect { Log.d(TAG, "FPS $it") } }

        gl.glEnable(GL10.GL_COLOR_MATERIAL)
        gl.glEnable(GL10.GL_TEXTURE_2D)

        Parser(context, gl).apply {
            earthModel = parseObjModel("earth.obj")
            satelliteModel = parseObjModel("satellite.obj")
        }

        graphicsManager = GraphicsManager(
            modelPainter = GLModelPainter(gl),
            skyboxPainter = GLSkyboxPainter(context, gl),
            scene = GLScene(gl)
        )
    }

    override fun onSurfaceChanged(gl: GL10, width: Int, height: Int) {
        Log.d(TAG, "Changed: $width, $height")
        graphicsManager.scene.setBounds(0, 0, width, height)

        val projectionHeight = height.toFloat() / width
        graphicsManager.scene.setCamera(
            bottom = -projectionHeight,
            top = projectionHeight,
            near = 3f,
            far = 15f
        )
    }

    override fun onDrawFrame(gl: GL10) {
        graphicsManager.scene.clear(Color(0, 0, 0))
        gl.checkError(TAG, "Cleared scene")

        graphicsManager.modelPainter.apply {
            gl.glEnable(GL10.GL_LIGHTING)

            // scene
            moved(Vertex(0f, 0f, -5f)) {
                rotated(sceneRotation.first, sceneRotation.second) {
                    graphicsManager.scene.setLight(Vertex(0f, 0f, 7f))

                    moved(Vertex(0f, 0f, -5f)) {
                        rotated(
                            earthRotationAnimator.animatedValue as Float,
                            Vertex(-1f, 1f, -1f)
                        ) {
                            graphicsManager.draw(earthModel)
                        }
                    }

                    scaled(0.1f) {
                        rotated(180f, Vertex(0f, 1f, 0f)) {
                            graphicsManager.draw(satelliteModel)
                        }
                    }
                }
            }

            gl.glDisable(GL10.GL_LIGHTING)

            // skybox
            rotated(sceneRotation.first, sceneRotation.second) {
                scaled(10f) {
                    graphicsManager.drawSkybox(*ASSETS_SKYBOX)
                    gl.checkError(TAG, "Skybox is drawn")
                }
            }
        }
        fps.incrementAndGet()
    }

    fun release() {
        Log.d(TAG, "Destroyed")
        scope.cancel()
        sensorManager.unregisterListener(this)
        earthRotationAnimator.cancel()
    }
}