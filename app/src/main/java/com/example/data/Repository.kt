package com.example.data

import kotlinx.coroutines.flow.Flow

class InspectionRepository(private val dao: InspectionDao) {

    fun getAllInspections(): Flow<List<Inspection>> = dao.getAllInspections()

    fun getInspectionById(id: Int): Flow<Inspection?> = dao.getInspectionById(id)

    suspend fun insertInspection(inspection: Inspection): Long = dao.insertInspection(inspection)

    suspend fun updateInspection(inspection: Inspection) = dao.updateInspection(inspection)

    suspend fun deleteInspection(inspection: Inspection) = dao.deleteInspection(inspection)

    fun getRoomsForInspection(inspectionId: Int): Flow<List<RoomEnv>> = dao.getRoomsForInspection(inspectionId)

    suspend fun insertRoom(room: RoomEnv): Long = dao.insertRoom(room)

    suspend fun updateRoom(room: RoomEnv) = dao.updateRoom(room)

    suspend fun deleteRoom(room: RoomEnv) = dao.deleteRoom(room)

    suspend fun getRoomById(roomId: Int): RoomEnv? = dao.getRoomById(roomId)

    fun getItemsForRoom(roomId: Int): Flow<List<InspectionItem>> = dao.getItemsForRoom(roomId)

    suspend fun getItemById(id: Int): InspectionItem? = dao.getItemById(id)

    suspend fun insertItem(item: InspectionItem): Long = dao.insertItem(item)

    suspend fun updateItem(item: InspectionItem) = dao.updateItem(item)

    suspend fun deleteItem(item: InspectionItem) = dao.deleteItem(item)

    fun getAllItemsForInspection(inspectionId: Int): Flow<List<InspectionItem>> = dao.getAllItemsForInspection(inspectionId)
}
