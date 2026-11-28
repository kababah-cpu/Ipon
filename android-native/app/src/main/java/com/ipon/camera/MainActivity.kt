package com.ipon.camera

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var previewView: PreviewView
    private lateinit var status: TextView
    private lateinit var exposureLabel: TextView
    private lateinit var cameraExecutor: ExecutorService
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var lensFacing = CameraSelector.LENS_FACING_BACK
    private var torchEnabled = false
    private var baseEv = -0.3f
    private var highlightCorrection = 0
    private var lastAdjustment = 0L
    private var lastPercentile = 0
    private var captureBusy = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else {
            status.text = "CAMERA PERMISSION REQUIRED"
            Toast.makeText(this, "Allow camera access to use Ipon.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()
        buildInterface()
        if (hasCameraPermission()) startCamera()
        else permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(10, 13, 11))
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "IPON  /  CAMERA"
            setTextColor(Color.rgb(242, 240, 230))
            textSize = 17f
            letterSpacing = .19f
            typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
        }
        status = TextView(this).apply {
            text = "STARTING CAMERA"
            setTextColor(Color.rgb(185, 174, 143))
            textSize = 10f
            letterSpacing = .08f
            gravity = Gravity.END
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(42), 1f))
        header.addView(status, LinearLayout.LayoutParams(-2, dp(42)))
        root.addView(header)

        val previewFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }
        previewView = PreviewView(this).apply {
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        previewFrame.addView(previewView, FrameLayout.LayoutParams(-1, -1))
        val reticle = TextView(this).apply {
            text = "＋"
            textSize = 42f
            setTextColor(Color.argb(210, 234, 182, 93))
            gravity = Gravity.CENTER
        }
        previewFrame.addView(reticle, FrameLayout.LayoutParams(dp(80), dp(80), Gravity.CENTER))
        val frameParams = LinearLayout.LayoutParams(-1, 0, 1f).apply {
            topMargin = dp(10)
            bottomMargin = dp(12)
        }
        root.addView(previewFrame, frameParams)

        exposureLabel = TextView(this).apply {
            text = "EXPOSURE  −0.3 EV  ·  HIGHLIGHT PROTECT"
            setTextColor(Color.rgb(223, 207, 174))
            textSize = 11f
            letterSpacing = .06f
            gravity = Gravity.CENTER
        }
        root.addView(exposureLabel, LinearLayout.LayoutParams(-1, dp(28)))

        val slider = SeekBar(this).apply {
            max = 40
            progress = 17 // -0.3 EV on a -2..+2 scale
            progressTintList = android.content.res.ColorStateList.valueOf(Color.rgb(234, 182, 93))
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.rgb(234, 182, 93))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        baseEv = (progress - 20) / 10f
                        applyExposure()
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        root.addView(slider, LinearLayout.LayoutParams(-1, dp(34)))

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        controls.addView(actionButton("1×") { setZoom(1f) })
        controls.addView(actionButton("2×") { setZoom(2f) })
        controls.addView(actionButton("3×") { setZoom(3f) })
        controls.addView(actionButton("FLIP") { switchCamera() })
        controls.addView(actionButton("FLASH") { toggleTorch() })
        root.addView(controls, LinearLayout.LayoutParams(-1, dp(52)))

        val captureRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(4))
        }
        val shutter = Button(this).apply {
            text = "CAPTURE"
            textSize = 15f
            setTextColor(Color.rgb(24, 24, 20))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(234, 182, 93)))
            setOnClickListener { takePhoto() }
        }
        captureRow.addView(shutter, LinearLayout.LayoutParams(dp(190), dp(54)))
        root.addView(captureRow)
        val note = TextView(this).apply {
            text = "NATIVE CAMERA  ·  NATURAL TONE  ·  HIGHLIGHT-FIRST AUTO EXPOSURE"
            textSize = 8f
            letterSpacing = .07f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(111, 122, 112))
        }
        root.addView(note, LinearLayout.LayoutParams(-1, dp(25)))
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            textSize = 10f
            isAllCaps = false
            setTextColor(Color.rgb(232, 230, 218))
            setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(34, 40, 35)))
            setOnClickListener { action() }
            val p = LinearLayout.LayoutParams(0, dp(44), 1f)
            p.marginEnd = dp(4)
            // Layout params are assigned by the parent when added below.
        }

    private fun hasCameraPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun startCamera() {
        status.text = "OPENING CAMERA"
        val providerFuture = ProcessCameraProvider.getInstance(this)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setJpegQuality(94)
                    .build()
                val analysis = ImageAnalysis.Builder()
                    .setTargetResolution(android.util.Size(320, 240))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(cameraExecutor) { image ->
                    try { inspectHighlights(image) } finally { image.close() }
                }
                val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                provider.unbindAll()
                camera = provider.bindToLifecycle(this, selector, preview, imageCapture, analysis)
                status.text = if (lensFacing == CameraSelector.LENS_FACING_BACK) "REAR CAMERA · LIVE" else "FRONT CAMERA · LIVE"
                applyExposure()
            } catch (e: Exception) {
                status.text = "CAMERA UNAVAILABLE"
                Toast.makeText(this, "Could not start camera: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    // Read a small sample of the Y plane. No full-frame bitmap conversion or GPU filter.
    private fun inspectHighlights(image: androidx.camera.core.ImageProxy) {
        val now = System.currentTimeMillis()
        if (now - lastAdjustment < 850) return
        val plane = image.planes.firstOrNull() ?: return
        val buffer = plane.buffer
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val w = image.width
        val h = image.height
        val samples = ArrayList<Int>(1200)
        var y = 0
        while (y < h) {
            var x = 0
            while (x < w) {
                val index = y * rowStride + x * pixelStride
                if (index < buffer.limit()) samples.add(buffer.get(index).toInt() and 0xff)
                x += 5
            }
            y += 5
        }
        if (samples.isEmpty()) return
        samples.sort()
        val p95 = samples[(samples.size * .95f).toInt().coerceIn(0, samples.lastIndex)]
        val p99 = samples[(samples.size * .99f).toInt().coerceIn(0, samples.lastIndex)]
        lastPercentile = p95
        val correction = when {
            p99 >= 254 && p95 >= 238 -> -2
            p99 >= 250 && p95 >= 225 -> -1
            p95 <= 145 && p99 <= 220 -> 1
            else -> 0
        }
        if (correction != highlightCorrection) {
            highlightCorrection = correction
            lastAdjustment = now
            runOnUiThread { applyExposure() }
        }
    }

    private fun applyExposure() {
        val c = camera ?: return
        val state = c.cameraInfo.exposureState
        if (!state.isExposureCompensationSupported) {
            exposureLabel.text = "AUTO EXPOSURE  ·  DEVICE CONTROL LIMITED"
            return
        }
        val step = state.exposureCompensationStep
        val min = state.exposureCompensationRange.lower
        val max = state.exposureCompensationRange.upper
        val targetEv = (baseEv + highlightCorrection * .33f).coerceIn(-2f, 2f)
        val index = (targetEv / step.toFloat()).roundToInt().coerceIn(min, max)
        c.cameraControl.setExposureCompensationIndex(index)
        val sign = if (targetEv > 0) "+" else ""
        exposureLabel.text = "EXPOSURE  $sign${"%.1f".format(Locale.US, targetEv)} EV  ·  HIGHLIGHT PROTECT"
    }

    private fun setZoom(ratio: Float) {
        val c = camera ?: return
        val max = c.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f
        c.cameraControl.setZoomRatio(ratio.coerceAtMost(max))
    }

    private fun switchCamera() {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK)
            CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
        startCamera()
    }

    private fun toggleTorch() {
        val c = camera ?: return
        if (!c.cameraInfo.hasFlashUnit()) {
            Toast.makeText(this, "Flash is not available on this camera.", Toast.LENGTH_SHORT).show()
            return
        }
        torchEnabled = !torchEnabled
        c.cameraControl.enableTorch(torchEnabled)
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        if (captureBusy) return
        captureBusy = true
        val name = "IPON_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Ipon")
        }
        val output = ImageCapture.OutputFileOptions.Builder(
            contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ).build()
        capture.takePicture(output, ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                    captureBusy = false
                    Toast.makeText(this@MainActivity, "Saved to Pictures/Ipon", Toast.LENGTH_SHORT).show()
                }
                override fun onError(exception: ImageCaptureException) {
                    captureBusy = false
                    Toast.makeText(this@MainActivity, "Capture failed: ${exception.message}", Toast.LENGTH_LONG).show()
                }
            })
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()
}
