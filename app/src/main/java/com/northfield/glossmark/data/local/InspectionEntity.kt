package com.northfield.glossmark.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inspections")
data class InspectionEntity(
    @PrimaryKey
    val id: String,
    val vehicleTitle: String,
    val bodyStyle: String,
    val clientName: String,
    val payloadJson: String,
    val updatedEpochMs: Long,
    val createdEpochMs: Long,
)
