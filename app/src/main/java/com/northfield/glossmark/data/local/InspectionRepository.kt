package com.northfield.glossmark.data.local

import com.northfield.glossmark.domain.VehicleInspection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class InspectionRepository(
    private val dao: InspectionDao,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val inspections: Flow<List<VehicleInspection>> =
        dao.observeAll().map { entities ->
            entities.mapNotNull { entity ->
                runCatching { json.decodeFromString<VehicleInspection>(entity.payloadJson) }.getOrNull()
            }
        }

    suspend fun ensureStarterSeeded(): VehicleInspection =
        withContext(Dispatchers.IO) {
            if (dao.count() == 0) {
                val starter = VehicleInspection.starterWalkaround()
                dao.upsert(starter.toEntity())
                starter
            } else {
                val existing = dao.getById(VehicleInspection.starterWalkaround().id)
                existing?.let { runCatching { json.decodeFromString<VehicleInspection>(it.payloadJson) }.getOrNull() }
                    ?: VehicleInspection.starterWalkaround()
            }
        }

    suspend fun saveInspection(inspection: VehicleInspection) {
        withContext(Dispatchers.IO) {
            dao.upsert(inspection.toEntity())
        }
    }

    suspend fun saveAll(inspections: List<VehicleInspection>) {
        withContext(Dispatchers.IO) {
            dao.upsertAll(inspections.map { it.toEntity() })
        }
    }

    suspend fun deleteInspection(id: String) {
        withContext(Dispatchers.IO) {
            dao.deleteById(id)
        }
    }

    private fun VehicleInspection.toEntity(): InspectionEntity =
        InspectionEntity(
            id = id,
            vehicleTitle = vehicleTitle,
            bodyStyle = bodyStyle.name,
            clientName = clientName,
            payloadJson = json.encodeToString(this),
            updatedEpochMs = updatedEpochMs,
            createdEpochMs = createdEpochMs,
        )
}
