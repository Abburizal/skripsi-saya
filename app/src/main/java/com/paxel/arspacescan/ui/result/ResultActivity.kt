// ResultActivity.kt
package com.paxel.arspacescan.ui.result

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.paxel.arspacescan.data.model.PackageMeasurement
import com.paxel.arspacescan.databinding.ActivityResultBinding
import com.paxel.arspacescan.ui.main.MainActivity
import java.text.SimpleDateFormat
import java.util.*

class ResultActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResultBinding
    private var measurement: PackageMeasurement? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get measurement from intent
        measurement = intent.getParcelableExtra("MEASUREMENT")

        if (measurement == null) {
            Toast.makeText(this, "Data pengukuran tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        displayMeasurement()
        setupButtons()
    }

    private fun displayMeasurement() {
        measurement?.let { m ->
            // Package name
            binding.tvPackageName.text = m.packageName

            // Dimensions
            binding.tvLength.text = String.format("%.2f", m.length)
            binding.tvWidth.text = String.format("%.2f", m.width)
            binding.tvHeight.text = String.format("%.2f", m.height)

            // Volume and weight
            binding.tvVolume.text = String.format("%.2f cm³", m.volume)
            binding.tvVolumetricWeight.text = String.format("%.2f kg", m.volumetricWeight)

            // Timestamp
            val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID"))
            binding.tvTimestamp.text = "Waktu: ${dateFormat.format(Date(m.timestamp))}"
        }
    }

    private fun setupButtons() {
        binding.btnSave.setOnClickListener {
            // Data sudah otomatis tersimpan saat dibuat
            Toast.makeText(this, "Data pengukuran berhasil disimpan", Toast.LENGTH_SHORT).show()
            binding.btnSave.isEnabled = false
            binding.btnSave.text = "Tersimpan"
        }

        binding.btnNewMeasurement.setOnClickListener {
            // Navigate back to main activity
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(intent)
            finish()
        }
    }
}