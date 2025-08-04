package com.paxel.arspacescan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.viewModelScope
import com.paxel.arspacescan.data.database.AppDatabase
import com.paxel.arspacescan.data.model.PackageMeasurement
import com.paxel.arspacescan.data.repository.MeasurementRepository
import kotlinx.coroutines.launch
import java.io.File

class MeasurementViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MeasurementRepository
    val allMeasurements: LiveData<List<PackageMeasurement>>

    init {
        val measurementDao = AppDatabase.getDatabase(application).measurementDao()
        repository = MeasurementRepository(measurementDao)
        allMeasurements = repository.allMeasurements
    }

    fun insert(measurement: PackageMeasurement) = viewModelScope.launch {
        repository.insert(measurement)
    }

    fun delete(measurement: PackageMeasurement) = viewModelScope.launch {
        repository.delete(measurement)
    }

    suspend fun searchByPackageName(query: String): List<PackageMeasurement> {
        return repository.searchByPackageName(query)
    }

    suspend fun exportToCSV(outputDir: File): File? {
        return repository.exportToCSV(outputDir)
    }
}