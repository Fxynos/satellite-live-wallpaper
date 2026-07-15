package com.vl.satellitelivewallpaper.data

import android.util.Log
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.opengles.GL10

object GLAppUtils {
    fun allocateFloatBuffer(array: FloatArray): Buffer = ByteBuffer
        .allocateDirect(array.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(array)
        .position(0)

    fun GL10.checkError(tag: String, message: String) {
        glGetError()
            .takeUnless { it == GL10.GL_NO_ERROR }
            ?.let { Log.w(tag, "GL Error $it: $message") }
    }
}