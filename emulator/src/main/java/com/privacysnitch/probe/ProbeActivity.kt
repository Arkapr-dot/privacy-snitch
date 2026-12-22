package com.privacysnitch.probe

import android.annotation.SuppressLint
import android.app.Activity
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.TextView
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Holds a sensor open while it is on screen. The tests grant its permissions. */
class ProbeActivity : Activity() {
    @Volatile
    private var camera: CameraDevice? = null
    private var recorder: AudioRecord? = null
    private lateinit var label: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        label = TextView(this).apply {
            text = "Sonda"
            textSize = 24f
            gravity = Gravity.CENTER
        }
        setContentView(label)
    }

    /** Opens the camera facing [facing] and returns once it is open. Null when there is no such camera. */
    @SuppressLint("MissingPermission")
    fun openCamera(facing: Int): Boolean? {
        val manager = getSystemService(CameraManager::class.java)
        val id = manager.cameraIdList.firstOrNull {
            manager.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == facing
        } ?: return null
        val done = CountDownLatch(1)
        manager.openCamera(id, object : CameraDevice.StateCallback() {
            override fun onOpened(device: CameraDevice) {
                camera = device
                label.text = "Sonda používá kameru"
                done.countDown()
            }

            override fun onDisconnected(device: CameraDevice) = device.close()

            override fun onError(device: CameraDevice, error: Int) {
                device.close()
                done.countDown()
            }
        }, Handler(Looper.getMainLooper()))
        done.await(15, TimeUnit.SECONDS)
        return camera != null
    }

    fun closeCamera() {
        camera?.close()
        camera = null
        label.text = "Sonda"
    }

    @SuppressLint("MissingPermission")
    fun startRecording(): Boolean {
        val format = AudioFormat.ENCODING_PCM_16BIT
        val size = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, format)
        val created = AudioRecord(MediaRecorder.AudioSource.MIC, RATE, AudioFormat.CHANNEL_IN_MONO, format, size)
        if (created.state != AudioRecord.STATE_INITIALIZED) return false
        recorder = created
        created.startRecording()
        return created.recordingState == AudioRecord.RECORDSTATE_RECORDING
    }

    fun stopRecording() {
        recorder?.run { stop(); release() }
        recorder = null
    }

    override fun onDestroy() {
        closeCamera()
        stopRecording()
        super.onDestroy()
    }

    private companion object {
        const val RATE = 16_000
    }
}
