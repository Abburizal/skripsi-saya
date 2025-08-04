package com.paxel.arspacescan.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "package_measurements")
data class PackageMeasurement(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val length: Float, // dalam cm
    val width: Float,  // dalam cm
    val height: Float, // dalam cm
    val volume: Float, // dalam cm³
    val volumetricWeight: Float, // dalam kg
    val timestamp: Long = System.currentTimeMillis(),
    val screenshotPath: String? = null
) : Parcelable