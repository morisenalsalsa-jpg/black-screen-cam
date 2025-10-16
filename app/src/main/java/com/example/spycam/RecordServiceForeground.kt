package com.example.spycam

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.*
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class RecordServiceForeground : LifecycleService() {

    companion object {
        const val ACTION_RECORDING_STATUS = "com.example.spycam.RECORDING_STATUS"
        const val EXTRA_IS_RECORDING = "IS_RECORDING"

        private var activeRecording: Recording? = null
        private var videoCapture: VideoCapture<Recorder>? = null

        fun start(context: Context, lensFacing: Int) {
            val intent = Intent(context, RecordServiceForeground::class.java)
            intent.putExtra("LENS_FACING", lensFacing)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, RecordServiceForeground::class.java)
            context.stopService(intent)
        }
    }

    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var cameraExecutor: ExecutorService
    private val notifId = 1001
    private val tag = "SpyCamService"

    override fun onCreate() {
        super.onCreate()
        cameraExecutor = Executors.newSingleThreadExecutor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)

        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!::wakeLock.isInitialized) {
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SpyCam::RecordingWakeLock")
        }
        if (!wakeLock.isHeld) wakeLock.acquire(30 * 60 * 1000L) // 30 minutes timeout

        startForeground(notifId, createNotification())

        val lens = intent?.getIntExtra("LENS_FACING", CameraSelector.LENS_FACING_BACK)
            ?: CameraSelector.LENS_FACING_BACK
        val cameraSelector = CameraSelector.Builder().requireLensFacing(lens).build()

        startCameraAndRecording(cameraSelector)

        return START_STICKY
    }

    private fun createNotification(): Notification {
        val channelId = "spycam_record_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "SpyCam Recording", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, channelId)
            .setContentTitle("SpyCam Recording")
            .setContentText("Recording in background...")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setOngoing(true)
            .build()
    }

    private fun startCameraAndRecording(cameraSelector: CameraSelector) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val recorder = Recorder.Builder()
                    .setQualitySelector(
                        QualitySelector.from(
                            Quality.FHD,
                            FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)
                        )
                    )
                    .build()

                videoCapture = VideoCapture.withOutput(recorder)

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, cameraSelector, videoCapture)

                sendRecordingStatus(true)

                val outFile = File(filesDir, "spycam_${System.currentTimeMillis()}.mp4")
                val outputOptions = FileOutputOptions.Builder(outFile).build()

                var pending = videoCapture?.output?.prepareRecording(this, outputOptions)
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                    pending = pending?.withAudioEnabled()
                }

                activeRecording = pending?.start(ContextCompat.getMainExecutor(this)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> Log.d(tag, "Recording started successfully.")
                        is VideoRecordEvent.Finalize -> {
                            if (event.hasError()) {
                                Log.e(tag, "Recording finalize error: ${event.error}")
                            } else {
                                Log.d(tag, "Saved to: ${event.outputResults.outputUri}")
                            }
                            stopSelf()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e(tag, "CameraX failed", e)
                stopSelf()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        activeRecording?.stop()
        activeRecording = null
        if (::wakeLock.isInitialized && wakeLock.isHeld) wakeLock.release()
        cameraExecutor.shutdown()

        sendRecordingStatus(false)

        Log.i(tag, "Service destroyed, recording stopped.")
    }

    private fun sendRecordingStatus(isRecording: Boolean) {
        val intent = Intent(ACTION_RECORDING_STATUS).apply {
            putExtra(EXTRA_IS_RECORDING, isRecording)
        }
        sendBroadcast(intent)
    }
}
