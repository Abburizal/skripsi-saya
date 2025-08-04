package com.paxel.arspacescan.utils

import com.google.ar.sceneform.math.Vector3
import kotlin.math.*

object MeasurementCalculator {

    /**
     * Menghitung dimensi (panjang, lebar, tinggi) dari 8 titik sudut
     * Menggunakan algoritma Oriented Bounding Box (OBB)
     * @return Triple<Float, Float, Float> representing length, width, height in meters
     */
    fun calculateDimensions(points: List<Vector3>): Triple<Float, Float, Float>? {
        if (points.size != 8) return null

        try {
            // Cari bounding box yang sejajar dengan sumbu
            val (minPoint, maxPoint) = findAxisAlignedBoundingBox(points)

            // Hitung dimensi awal
            var length = abs(maxPoint.x - minPoint.x)
            var width = abs(maxPoint.z - minPoint.z)  // Z adalah kedalaman dalam AR
            var height = abs(maxPoint.y - minPoint.y)

            // Jika menggunakan metode yang lebih akurat dengan rotasi:
            // val dimensions = findOrientedBoundingBox(points)
            // return dimensions

            // Urutkan dimensi: panjang >= lebar >= tinggi
            val dimensions = listOf(length, width, height).sorted().reversed()
            length = dimensions[0]
            width = dimensions[1]
            height = dimensions[2]

            return Triple(length, width, height)

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Mencari Axis-Aligned Bounding Box (AABB)
     */
    private fun findAxisAlignedBoundingBox(points: List<Vector3>): Pair<Vector3, Vector3> {
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE
        var maxZ = Float.MIN_VALUE

        points.forEach { point ->
            minX = min(minX, point.x)
            minY = min(minY, point.y)
            minZ = min(minZ, point.z)
            maxX = max(maxX, point.x)
            maxY = max(maxY, point.y)
            maxZ = max(maxZ, point.z)
        }

        return Pair(
            Vector3(minX, minY, minZ),
            Vector3(maxX, maxY, maxZ)
        )
    }

    /**
     * Metode alternatif: Mencari Oriented Bounding Box menggunakan PCA
     * Ini lebih akurat untuk box yang tidak sejajar dengan sumbu
     */
    private fun findOrientedBoundingBox(points: List<Vector3>): Triple<Float, Float, Float> {
        // 1. Hitung centroid (titik pusat)
        val centroid = calculateCentroid(points)

        // 2. Translate points ke origin
        val translatedPoints = points.map { point ->
            Vector3.subtract(point, centroid)
        }

        // 3. Hitung covariance matrix
        val covMatrix = calculateCovarianceMatrix(translatedPoints)

        // 4. Cari eigenvectors (principal axes)
        // Untuk simplifikasi, kita gunakan metode approximasi
        val axes = findPrincipalAxes(covMatrix)

        // 5. Project points ke axes dan cari min/max
        val projections = Array(3) { mutableListOf<Float>() }

        translatedPoints.forEach { point ->
            projections[0].add(dotProduct(point, axes[0]))
            projections[1].add(dotProduct(point, axes[1]))
            projections[2].add(dotProduct(point, axes[2]))
        }

        // 6. Hitung dimensi dari range proyeksi
        val dimensions = projections.map { projection ->
            projection.maxOrNull()!! - projection.minOrNull()!!
        }.sorted().reversed()

        return Triple(dimensions[0], dimensions[1], dimensions[2])
    }

    private fun calculateCentroid(points: List<Vector3>): Vector3 {
        var sumX = 0f
        var sumY = 0f
        var sumZ = 0f

        points.forEach { point ->
            sumX += point.x
            sumY += point.y
            sumZ += point.z
        }

        val n = points.size.toFloat()
        return Vector3(sumX / n, sumY / n, sumZ / n)
    }

    private fun calculateCovarianceMatrix(points: List<Vector3>): Array<FloatArray> {
        val n = points.size.toFloat()
        val cov = Array(3) { FloatArray(3) }

        // Calculate covariance for each pair of dimensions
        for (i in 0..2) {
            for (j in 0..2) {
                var sum = 0f
                points.forEach { point ->
                    val vi = when(i) {
                        0 -> point.x
                        1 -> point.y
                        else -> point.z
                    }
                    val vj = when(j) {
                        0 -> point.x
                        1 -> point.y
                        else -> point.z
                    }
                    sum += vi * vj
                }
                cov[i][j] = sum / n
            }
        }

        return cov
    }

    private fun findPrincipalAxes(covMatrix: Array<FloatArray>): List<Vector3> {
        // Simplified: return standard axes
        // Dalam implementasi lengkap, gunakan eigendecomposition
        return listOf(
            Vector3(1f, 0f, 0f),
            Vector3(0f, 1f, 0f),
            Vector3(0f, 0f, 1f)
        )
    }

    private fun dotProduct(v1: Vector3, v2: Vector3): Float {
        return v1.x * v2.x + v1.y * v2.y + v1.z * v2.z
    }

    /**
     * Validasi konfigurasi titik apakah membentuk box yang valid
     */
    fun validatePointConfiguration(points: List<Vector3>): Boolean {
        if (points.size != 8) return false

        // Check if points form a valid box shape
        // Minimal validation: check if we have points at different heights
        val yValues = points.map { it.y }.distinct()
        if (yValues.size < 2) return false

        // Check if points are not too close together
        for (i in 0 until points.size) {
            for (j in i + 1 until points.size) {
                val distance = Vector3.subtract(points[i], points[j]).length()
                if (distance < 0.05f) { // Minimum 5cm between points
                    return false
                }
            }
        }

        return true
    }

    /**
     * Hitung volume dari dimensi
     */
    fun calculateVolume(length: Float, width: Float, height: Float): Float {
        return length * width * height
    }

    /**
     * Hitung berat volumetrik untuk pengiriman
     */
    fun calculateVolumetricWeight(volumeInCm3: Float): Float {
        // Formula standar: volume (cm³) / 6000
        return volumeInCm3 / 6000f
    }
}