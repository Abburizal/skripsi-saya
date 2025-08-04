package com.paxel.arspacescan.data.repository

import androidx.lifecycle.LiveData
import com.paxel.arspacescan.data.dao.MeasurementDao
import com.paxel.arspacescan.data.model.PackageMeasurement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class MeasurementRepository(private val measurementDao: MeasurementDao) {

    val allMeasurements: LiveData<List<PackageMeasurement>> = measurementDao.getAllMeasurements()

    suspend fun insert(measurement: PackageMeasurement) = withContext(Dispatchers.IO) {
        measurementDao.insert(measurement)
    }

    suspend fun delete(measurement: PackageMeasurement) = withContext(Dispatchers.IO) {
        measurementDao.delete(measurement)
    }

    suspend fun searchByPackageName(query: String): List<PackageMeasurement> = withContext(Dispatchers.IO) {
        measurementDao.searchByPackageName("%$query%")
    }

    suspend fun exportToCSV(outputDir: File): File? = withContext(Dispatchers.IO) {
        try {
            val measurements = measurementDao.getAllMeasurementsForExport()
            val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())
            val fileName = "paxel_measurements_${dateFormat.format(Date())}.csv"
            val file = File(outputDir, fileName)

            FileWriter(file).use { writer ->
                // Header CSV
                writer.append("ID,Nama Paket,Panjang (cm),Lebar (cm),Tinggi (cm),Volume (cm³),Berat Volumetrik (kg),Waktu\n")

                // Data
                measurements.forEach { measurement ->
                    val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                        .format(Date(measurement.timestamp))

                    writer.append("${measurement.id},")
                    writer.append("${measurement.packageName},")
                    writer.append("${String.format("%.2f", measurement.length)},")
                    writer.append("${String.format("%.2f", measurement.width)},")
                    writer.append("${String.format("%.2f", measurement.height)},")
                    writer.append("${String.format("%.2f", measurement.volume)},")
                    writer.append("${String.format("%.2f", measurement.volumetricWeight)},")
                    writer.append("$timestamp\n")
                }
            }

            return@withContext file
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
}