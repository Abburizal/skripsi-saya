package com.paxel.arspacescan.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.paxel.arspacescan.data.model.PackageMeasurement

@Dao
interface MeasurementDao {
    @Insert
    suspend fun insert(measurement: PackageMeasurement): Long

    @Query("SELECT * FROM package_measurements ORDER BY timestamp DESC")
    fun getAllMeasurements(): LiveData<List<PackageMeasurement>>

    @Query("SELECT * FROM package_measurements WHERE packageName LIKE :query ORDER BY timestamp DESC")
    suspend fun searchByPackageName(query: String): List<PackageMeasurement>

    @Delete
    suspend fun delete(measurement: PackageMeasurement)

    @Query("SELECT * FROM package_measurements ORDER BY timestamp DESC")
    suspend fun getAllMeasurementsForExport(): List<PackageMeasurement>

    @Query("DELETE FROM package_measurements")
    suspend fun deleteAll()
}