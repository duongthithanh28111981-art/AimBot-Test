package com.freddy.aimbot

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.opencv.android.OpenCVLoader

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var swEnable: Switch
    private var projectionData: Intent? = null

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            projectionData = result.data
            startCaptureService(result.resultCode, result.data!!)
            updateStatus()
        } else {
            Toast.makeText(this, "Đã từ chối quyền chụp màn hình", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        if (!OpenCVLoader.initDebug()) {
            Toast.makeText(this, "Lỗi OpenCV", Toast.LENGTH_LONG).show()
        }

        tvStatus = findViewById(R.id.tvStatus)
        swEnable = findViewById(R.id.swEnable)

        findViewById<Button>(R.id.btnCapture).setOnClickListener { requestCapture() }
        findViewById<Button>(R.id.btnOverlay).setOnClickListener { requestOverlay() }
        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        swEnable.setOnCheckedChangeListener { _, isChecked ->
            AimEngine.enabled = isChecked
            if (isChecked) {
                if (AimService.instance == null) {
                    Toast.makeText(this, "Bật Accessibility trước!", Toast.LENGTH_SHORT).show()
                    swEnable.isChecked = false
                } else {
                    if (Settings.canDrawOverlays(this)) {
                        startService(Intent(this, OverlayView::class.java))
                    }
                }
            } else {
                stopService(Intent(this, OverlayView::class.java))
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun requestCapture() {
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mgr.createScreenCaptureIntent())
    }

    private fun startCaptureService(code: Int, data: Intent) {
        val intent = Intent(this, ScreenCaptureService::class.java).apply {
            putExtra("resultCode", code)
            putExtra("data", data)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun requestOverlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        } else {
            Toast.makeText(this, "Overlay OK", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateStatus() {
        val acc = if (AimService.instance != null) "✅" else "❌"
        val cap = if (projectionData != null) "✅" else "❌"
        val ov = if (Settings.canDrawOverlays(this)) "✅" else "❌"
        tvStatus.text = "Accessibility: $acc\nMàn hình: $cap\nOverlay: $ov"
    }
}
