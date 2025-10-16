package com.example.spycam

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var isRecording = false
    private lateinit var recordButton: Button
    private lateinit var prefs: SharedPreferences

    private val recordingStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == RecordServiceForeground.ACTION_RECORDING_STATUS) {
                isRecording = intent.getBooleanExtra(RecordServiceForeground.EXTRA_IS_RECORDING, false)
                updateUI()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences("com.example.spycam", Context.MODE_PRIVATE)
        recordButton = findViewById(R.id.record_button)
        recordButton.isEnabled = false // Disable button by default

        recordButton.setOnClickListener {
            if (isRecording) {
                RecordServiceForeground.stop(this)
            } else {
                if (checkPermissions()) {
                    RecordServiceForeground.start(this, CameraSelector.LENS_FACING_BACK)
                } else {
                    requestPermissions()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!prefs.getBoolean("first_run_agreed", false)) {
            showPrivacyDialog()
        } else {
            recordButton.isEnabled = true
        }
    }

    private fun showPrivacyDialog() {
        AlertDialog.Builder(this)
            .setTitle("Warning & User Agreement")
            .setMessage(
                "This application records video and audio, potentially in the background or when the screen is off.\n\n" +
                        "You agree to use this application in compliance with all applicable laws in your jurisdiction. " +
                        "It is your responsibility to ensure that your use of this app does not violate any privacy laws or rights of others. " +
                        "The developer assumes no liability for any illegal or unintended use of this application.\n\n" +
                        "By clicking \"Agree\", you acknowledge these terms and consent to its use."
            )
            .setCancelable(false)
            .setPositiveButton("Agree") { _, _ ->
                prefs.edit().putBoolean("first_run_agreed", true).apply()
                recordButton.isEnabled = true
            }
            .setNegativeButton("Disagree") { _, _ ->
                finish() // Close the app if user disagrees
            }
            .show()
    }


    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(RecordServiceForeground.ACTION_RECORDING_STATUS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(recordingStatusReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(recordingStatusReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(recordingStatusReceiver)
    }

    private fun checkPermissions(): Boolean {
        val cameraPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        val audioPermission = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        return cameraPermission == PackageManager.PERMISSION_GRANTED && audioPermission == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermissions() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
            REQUEST_CODE_PERMISSIONS
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
                RecordServiceForeground.start(this, CameraSelector.LENS_FACING_BACK)
            } else {
                Toast.makeText(this, "Permissions not granted by the user.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateUI() {
        if (isRecording) {
            recordButton.text = "Stop Recording"
        } else {
            recordButton.text = "Start Recording"
        }
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
    }
}

/*
================================================================================
PRIVACY POLICY TEXT TO BE HOSTED ON A PUBLIC WEBSITE
================================================================================

**Privacy Policy for Black Screen Cam**

**Last Updated:** [Date of last update]

This Privacy Policy describes how Black Screen Cam ("the App") handles your information. 
By using our App, you agree to the collection, use, and disclosure of information in accordance with this policy.

**1. Information Collection and Use**

The App is designed to record video and audio using your device's camera and microphone.

*   **Data Collected:** Video and audio recordings.
*   **How Data is Stored:** All recordings created by the App are stored **locally** on your device's internal storage or SD card, within a folder designated by the App.
*   **Data Transfer:** We do **not** collect, store, transmit, or have access to any of your recordings or personal data. Your recordings are under your exclusive control and possession.

**2. App Permissions**

To function as intended, the App requires the following permissions:

*   **Camera (android.permission.CAMERA):** To capture video.
*   **Microphone (android.permission.RECORD_AUDIO):** To capture audio for the recordings.
*   **Foreground Service & Wake Lock:** To allow the recording to continue when the app is in the background or the screen is off. A persistent notification will always be visible during recording to inform you that the service is active.

**3. User Responsibility & Legal Compliance**

You are solely responsible for your use of the App. You must comply with all applicable local, state, national, and international laws and regulations regarding privacy and recording. 
The developer of Black Screen Cam is not liable for any unlawful use of the App, including but not limited to:

*   Recording individuals without their knowledge or consent where it is legally required.
*   Violating any individual's privacy rights.

It is strongly recommended that you inform anyone being recorded and obtain their consent.

**4. Data Security**

Since all data is stored locally on your device, the security of your data is your responsibility. 
We recommend using device-level security features, such as screen locks and encryption, to protect your data.

**5. Changes to This Privacy Policy**

We may update our Privacy Policy from time to time. We will notify you of any changes by posting the new Privacy Policy on this page. 
You are advised to review this Privacy Policy periodically for any changes.

**6. Contact Us**

If you have any questions about this Privacy Policy, please contact us at: [Your Email Address]

*/
