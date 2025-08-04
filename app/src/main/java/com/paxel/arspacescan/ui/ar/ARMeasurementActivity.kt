package com.paxel.arspacescan.ui.ar

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.ar.core.*
import com.google.ar.sceneform.AnchorNode
import com.google.ar.sceneform.FrameTime
import com.google.ar.sceneform.Node
import com.google.ar.sceneform.math.Quaternion
import com.google.ar.sceneform.math.Vector3
import com.google.ar.sceneform.rendering.*
import com.google.ar.sceneform.ux.ArFragment
import com.paxel.arspacescan.R
import com.paxel.arspacescan.data.model.PackageMeasurement
import com.paxel.arspacescan.databinding.ActivityArMeasurementBinding
import com.paxel.arspacescan.ui.result.ResultActivity
import com.paxel.arspacescan.utils.MeasurementCalculator
import com.paxel.arspacescan.viewmodel.MeasurementViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ARMeasurementActivity : AppCompatActivity() {

    private lateinit var binding: ActivityArMeasurementBinding
    private lateinit var arFragment: ArFragment
    private lateinit var viewModel: MeasurementViewModel

    private var packageName: String = ""
    private val measurementPoints = mutableListOf<Vector3>()
    private val anchorNodes = mutableListOf<AnchorNode>()
    private val lineNodes = mutableListOf<Node>()
    private var sphereRenderable: ModelRenderable? = null
    private var isTracking = false

    companion object {
        private const val MAX_POINTS = 8
        private const val MAX_DISTANCE_METERS = 2.0f
        private const val SPHERE_RADIUS = 0.01f // 1cm radius untuk sphere
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityArMeasurementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        packageName = intent.getStringExtra("PACKAGE_NAME") ?: ""

        setupViewModel()
        setupUI()
        setupARFragment()
        createSphereRenderable()
    }

    private fun setupViewModel() {
        viewModel = ViewModelProvider(this)[MeasurementViewModel::class.java]
    }

    private fun setupUI() {
        binding.tvPackageName.text = "Paket: $packageName"
        updatePointCounter()

        binding.btnUndo.setOnClickListener {
            undoLastPoint()
        }

        binding.btnReset.setOnClickListener {
            showResetConfirmation()
        }

        binding.btnBack.setOnClickListener {
            onBackPressed()
        }

        // Tampilkan instruksi
        binding.tvInstruction.text = "Ketuk 8 titik sudut paket untuk mulai mengukur"
    }

    private fun setupARFragment() {
        arFragment = supportFragmentManager.findFragmentById(R.id.arFragment) as ArFragment

        // Set plane discovery controller
        arFragment.arSceneView.scene.addOnUpdateListener { frameTime ->
            onUpdateFrame(frameTime)
        }

        // Set tap listener
        arFragment.setOnTapArPlaneListener { hitResult, plane, motionEvent ->
            if (plane.type == Plane.Type.HORIZONTAL_UPWARD_FACING) {
                placePoint(hitResult)
            }
        }
    }

    private fun createSphereRenderable() {
        MaterialFactory.makeOpaqueWithColor(this, com.google.ar.sceneform.rendering.Color(Color.RED))
            .thenAccept { material ->
                sphereRenderable = ShapeFactory.makeSphere(
                    SPHERE_RADIUS,
                    Vector3(0f, 0f, 0f),
                    material
                )
            }
    }

    private fun onUpdateFrame(frameTime: FrameTime) {
        val frame = arFragment.arSceneView.arFrame ?: return

        // Update tracking status
        val wasTracking = isTracking
        isTracking = frame.camera.trackingState == TrackingState.TRACKING

        if (isTracking && !wasTracking) {
            binding.tvTrackingStatus.visibility = View.GONE
        } else if (!isTracking && wasTracking) {
            binding.tvTrackingStatus.visibility = View.VISIBLE
            binding.tvTrackingStatus.text = "Mencari permukaan..."
        }

        // Update plane detection indicator
        val planes = frame.getUpdatedTrackables(Plane::class.java)
        val hasPlanes = planes.any { it.type == Plane.Type.HORIZONTAL_UPWARD_FACING }

        if (hasPlanes && measurementPoints.isEmpty()) {
            binding.tvInstruction.text = "Ketuk 8 titik sudut paket"
        }
    }

    private fun placePoint(hitResult: HitResult) {
        if (measurementPoints.size >= MAX_POINTS) {
            Toast.makeText(this, "Sudah mencapai 8 titik maksimal", Toast.LENGTH_SHORT).show()
            return
        }

        if (sphereRenderable == null) {
            Toast.makeText(this, "Model belum siap", Toast.LENGTH_SHORT).show()
            return
        }

        // Create anchor
        val anchor = hitResult.createAnchor()
        val anchorNode = AnchorNode(anchor).apply {
            setParent(arFragment.arSceneView.scene)
        }

        // Create sphere node
        val sphereNode = Node().apply {
            setParent(anchorNode)
            renderable = sphereRenderable
            localPosition = Vector3.zero()
        }

        // Get world position
        val worldPosition = anchorNode.worldPosition

        // Validate distance from other points
        if (measurementPoints.isNotEmpty()) {
            val maxDistance = measurementPoints.maxOf { point ->
                Vector3.subtract(worldPosition, point).length()
            }

            if (maxDistance > MAX_DISTANCE_METERS) {
                Toast.makeText(this, "Titik terlalu jauh (maks 2 meter)", Toast.LENGTH_SHORT).show()
                anchorNode.anchor?.detach()
                anchorNode.setParent(null)
                return
            }
        }

        // Add point
        measurementPoints.add(worldPosition)
        anchorNodes.add(anchorNode)

        // Draw lines if we have more than 1 point
        if (measurementPoints.size > 1) {
            drawLinesToLastPoint()
        }

        updatePointCounter()

        // Check if we have 8 points
        if (measurementPoints.size == MAX_POINTS) {
            calculateDimensions()
        }
    }

    private fun drawLinesToLastPoint() {
        // For simplicity, connect last point to previous points
        // In real implementation, you'd connect based on box geometry
        val lastPoint = measurementPoints.last()
        val lastIndex = measurementPoints.size - 1

        // Example: Connect to nearby points (simplified logic)
        if (lastIndex >= 1) {
            // Connect to previous point
            drawLine(measurementPoints[lastIndex - 1], lastPoint)
        }
    }

    private fun drawLine(start: Vector3, end: Vector3) {
        val difference = Vector3.subtract(end, start)
        val directionFromTopToBottom = difference.normalized()
        val rotationFromAToB = Quaternion.lookRotation(
            directionFromTopToBottom,
            Vector3.up()
        )

        MaterialFactory.makeOpaqueWithColor(this, com.google.ar.sceneform.rendering.Color(Color.YELLOW))
            .thenAccept { material ->
                val lineRenderable = ShapeFactory.makeCube(
                    Vector3(0.005f, 0.005f, difference.length()),
                    Vector3.zero(),
                    material
                )

                val lineNode = Node().apply {
                    setParent(arFragment.arSceneView.scene)
                    renderable = lineRenderable
                    worldPosition = Vector3.add(start, difference.scaled(0.5f))
                    worldRotation = rotationFromAToB
                }

                lineNodes.add(lineNode)
            }
    }

    private fun undoLastPoint() {
        if (measurementPoints.isEmpty()) return

        // Remove last point
        measurementPoints.removeAt(measurementPoints.lastIndex)

        // Remove last anchor node
        val lastAnchor = anchorNodes.removeAt(anchorNodes.lastIndex)
        lastAnchor.anchor?.detach()
        lastAnchor.setParent(null)

        // Remove associated lines (simplified - remove all and redraw)
        lineNodes.forEach { it.setParent(null) }
        lineNodes.clear()

        // Redraw lines if needed
        if (measurementPoints.size > 1) {
            // Redraw lines logic here
        }

        updatePointCounter()
    }

    private fun showResetConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Reset Pengukuran")
            .setMessage("Hapus semua titik dan mulai dari awal?")
            .setPositiveButton("Ya") { _, _ ->
                resetMeasurement()
            }
            .setNegativeButton("Tidak", null)
            .show()
    }

    private fun resetMeasurement() {
        // Clear all points
        measurementPoints.clear()

        // Remove all anchor nodes
        anchorNodes.forEach { node ->
            node.anchor?.detach()
            node.setParent(null)
        }
        anchorNodes.clear()

        // Remove all line nodes
        lineNodes.forEach { it.setParent(null) }
        lineNodes.clear()

        updatePointCounter()
        binding.tvInstruction.text = "Ketuk 8 titik sudut paket untuk mulai mengukur"
    }

    private fun updatePointCounter() {
        binding.tvPointCounter.text = "${measurementPoints.size}/$MAX_POINTS titik"
        binding.btnUndo.isEnabled = measurementPoints.isNotEmpty()
    }

    private fun calculateDimensions() {
        binding.progressBar.visibility = View.VISIBLE
        binding.tvInstruction.text = "Menghitung dimensi..."

        CoroutineScope(Dispatchers.Main).launch {
            try {
                val dimensions = withContext(Dispatchers.Default) {
                    MeasurementCalculator.calculateDimensions(measurementPoints)
                }

                if (dimensions != null) {
                    val (length, width, height) = dimensions

                    // Convert to cm and calculate volume
                    val lengthCm = length * 100
                    val widthCm = width * 100
                    val heightCm = height * 100
                    val volume = lengthCm * widthCm * heightCm
                    val volumetricWeight = volume / 6000 // Formula berat volumetrik

                    // Validate dimensions
                    if (lengthCm > 50 || widthCm > 50 || heightCm > 50) {
                        showDimensionWarning(lengthCm, widthCm, heightCm, volume, volumetricWeight)
                    } else {
                        saveMeasurement(lengthCm, widthCm, heightCm, volume, volumetricWeight)
                    }
                } else {
                    Toast.makeText(
                        this@ARMeasurementActivity,
                        "Gagal menghitung dimensi. Coba atur ulang titik.",
                        Toast.LENGTH_LONG
                    ).show()
                    binding.progressBar.visibility = View.GONE
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@ARMeasurementActivity,
                    "Error: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun showDimensionWarning(
        length: Float,
        width: Float,
        height: Float,
        volume: Float,
        volumetricWeight: Float
    ) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Peringatan Ukuran")
            .setMessage("Dimensi paket melebihi 50cm. Lanjutkan menyimpan?")
            .setPositiveButton("Simpan") { _, _ ->
                saveMeasurement(length, width, height, volume, volumetricWeight)
            }
            .setNegativeButton("Ulangi") { _, _ ->
                resetMeasurement()
                binding.progressBar.visibility = View.GONE
            }
            .show()
    }

    private fun saveMeasurement(
        length: Float,
        width: Float,
        height: Float,
        volume: Float,
        volumetricWeight: Float
    ) {
        val measurement = PackageMeasurement(
            packageName = packageName,
            length = length,
            width = width,
            height = height,
            volume = volume,
            volumetricWeight = volumetricWeight
        )

        CoroutineScope(Dispatchers.Main).launch {
            viewModel.insert(measurement)

            binding.progressBar.visibility = View.GONE

            // Navigate to result
            val intent = Intent(this@ARMeasurementActivity, ResultActivity::class.java).apply {
                putExtra("MEASUREMENT", measurement)
            }
            startActivity(intent)
            finish()
        }
    }

    override fun onPause() {
        super.onPause()
        arFragment.arSceneView.pause()
    }

    override fun onResume() {
        super.onResume()
        try {
            arFragment.arSceneView.resume()
        } catch (e: Exception) {
            Toast.makeText(this, "Gagal melanjutkan AR session", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        arFragment.arSceneView.destroy()
    }
}