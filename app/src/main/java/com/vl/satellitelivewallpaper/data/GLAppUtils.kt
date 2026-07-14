package com.vl.satellitelivewallpaper.data

import java.nio.ByteBuffer
import java.nio.ByteOrder

object GLAppUtils {
    fun allocateFloatBuffer(array: FloatArray) = ByteBuffer
        .allocateDirect(array.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(array)
        .position(0)
}