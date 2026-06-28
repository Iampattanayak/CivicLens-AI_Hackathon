package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "issues")
data class Issue(
    @PrimaryKey val id: String,
    val reporterName: String,
    val latitude: Double,
    val longitude: Double,
    val locationAddress: String,
    val imageUrl: String?, // file path or mock resource path
    val status: String, // "reported", "verified", "in_progress", "resolved"
    val category: String, // "Pothole", "Water Leak", "Streetlight Out", etc.
    val severity: Int, // 1 to 5
    val urgency: String, // "Low", "Medium", "High", "Critical"
    val department: String, // "Roads & Transport", "Water & Sanitation", etc.
    val summary: String, // AI Auto-drafted Work Order description
    val verificationsCount: Int, // Number of community +1 verifications
    val createdAt: Long,
    val afterImageUrl: String? = null, // Resolution verification photo
    val resolvedAt: Long? = null,
    val assignedWorkerId: String? = null, // ID of assigned municipal worker
    val workerNotes: String? = null // Notes added by the worker upon completion or update
)

@Entity(tableName = "user_stats")
data class UserStats(
    @PrimaryKey val userId: String = "local_user",
    val name: String = "Priya Patel",
    val points: Int = 180,
    val level: Int = 2,
    val streak: Int = 4,
    val trustScore: Int = 82, // Score from 0 to 100 based on validation accuracy
    val reportsCount: Int = 6,
    val verificationsCount: Int = 12
)
