package com.mangatranslator.app

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    // Handles the "allow screen capture" system dialog that MediaProjection requires.
    private val projectionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK && result.data != null) {
                OverlayService.start(this, result.resultCode, result.data!!)
                statusText.text = "Running — look for the floating button"
            } else {
                statusText.text = "Screen capture permission was declined"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        val startButton = findViewById<Button>(R.id.startButton)
        val stopButton = findViewById<Button>(R.id.stopButton)

        startButton.setOnClickListener { onStartRequested() }
        stopButton.setOnClickListener {
            OverlayService.stop(this)
            statusText.text = "Off"
        }
    }

    private fun onStartRequested() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(
                this, arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001
            )
        }

        if (!Settings.canDrawOverlays(this)) {
            statusText.text = getString(R.string.permission_overlay_needed)
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        requestScreenCapture()
    }

    private fun requestScreenCapture() {
        val projectionManager =
            getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    override fun onResume() {
        super.onResume()
        // In case the user just came back from granting the overlay permission,
        // pick straight back up and ask for screen-capture permission.
        if (Settings.canDrawOverlays(this) && statusText.text.toString()
                .startsWith("This needs")
        ) {
            statusText.text = "Off"
            requestScreenCapture()
        }
    }
}
