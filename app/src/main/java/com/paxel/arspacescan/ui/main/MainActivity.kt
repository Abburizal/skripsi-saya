package com.paxel.arspacescan.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.ar.core.ArCoreApk
import com.paxel.arspacescan.R
import com.paxel.arspacescan.databinding.ActivityMainBinding
import com.paxel.arspacescan.ui.ar.ARMeasurementActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val CAMERA_PERMISSION_CODE = 100

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Tampilkan splash screen
        showSplashScreen()
    }

    private fun showSplashScreen() {
        binding.splashLayout.visibility = View.VISIBLE
        binding.mainLayout.visibility = View.GONE

        // Delay 2 detik untuk splash screen
        Handler(Looper.getMainLooper()).postDelayed({
            binding.splashLayout.visibility = View.GONE
            binding.mainLayout.visibility = View.VISIBLE

            setupMainMenu()
        }, 2000)
    }

    private fun setupMainMenu() {
        binding.btnStartMeasurement.setOnClickListener {
            checkARCoreAndPermissions()
        }

        binding.btnHistory.setOnClickListener {
            // TODO: Navigate to history activity
            Toast.makeText(this, "Fitur riwayat akan segera hadir", Toast.LENGTH_SHORT).show()
        }

        binding.btnSettings.setOnClickListener {
            // TODO: Navigate to settings activity
            Toast.makeText(this, "Fitur pengaturan akan segera hadir", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkARCoreAndPermissions() {
        // Cek ketersediaan ARCore
        val availability = ArCoreApk.getInstance().checkAvailability(this)

        when (availability) {
            ArCoreApk.Availability.SUPPORTED_INSTALLED -> {
                // ARCore sudah terinstall, lanjut cek permission
                checkCameraPermission()
            }
            ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
            ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> {
                try {
                    // Request ARCore installation
                    val installStatus = ArCoreApk.getInstance().requestInstall(this, true)
                    if (installStatus == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                        // ARCore sedang diinstall
                        Toast.makeText(this, "Mohon install ARCore terlebih dahulu", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this, "Gagal menginstall ARCore", Toast.LENGTH_LONG).show()
                }
            }
            else -> {
                Toast.makeText(this, "Perangkat tidak mendukung ARCore", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {

            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)) {
                // Tampilkan penjelasan kenapa butuh kamera
                MaterialAlertDialogBuilder(this)
                    .setTitle("Izin Kamera Diperlukan")
                    .setMessage("Aplikasi memerlukan akses kamera untuk menggunakan fitur AR dalam mengukur paket.")
                    .setPositiveButton("Izinkan") { _, _ ->
                        requestCameraPermission()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            } else {
                requestCameraPermission()
            }
        } else {
            // Permission sudah diberikan, lanjut ke input nama paket
            showPackageNameDialog()
        }
    }

    private fun requestCameraPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.CAMERA),
            CAMERA_PERMISSION_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                showPackageNameDialog()
            } else {
                Toast.makeText(this, "Izin kamera diperlukan untuk menggunakan fitur AR", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showPackageNameDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_input_package, null)
        val editText = dialogView.findViewById<TextInputEditText>(R.id.etPackageName)

        MaterialAlertDialogBuilder(this)
            .setTitle("Masukkan Nama/ID Paket")
            .setView(dialogView)
            .setPositiveButton("OK") { _, _ ->
                val packageName = editText.text.toString().trim()
                if (packageName.isNotEmpty()) {
                    navigateToARMeasurement(packageName)
                } else {
                    Toast.makeText(this, "Nama paket tidak boleh kosong", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun navigateToARMeasurement(packageName: String) {
        val intent = Intent(this, ARMeasurementActivity::class.java).apply {
            putExtra("PACKAGE_NAME", packageName)
        }
        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()

        // Re-check ARCore setiap kali activity resume
        if (binding.mainLayout.visibility == View.VISIBLE) {
            val availability = ArCoreApk.getInstance().checkAvailability(this)
            if (availability.isTransient) {
                // ARCore sedang mengecek, coba lagi nanti
                Handler(Looper.getMainLooper()).postDelayed({
                    onResume()
                }, 200)
            }
        }
    }
}