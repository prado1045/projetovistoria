package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface InspectionDao {

    // Inspections
    @Query("SELECT * FROM inspections ORDER BY id DESC")
    fun getAllInspections(): Flow<List<Inspection>>

    @Query("SELECT * FROM inspections WHERE id = :id")
    fun getInspectionById(id: Int): Flow<Inspection?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInspection(inspection: Inspection): Long

    @Update
    suspend fun updateInspection(inspection: Inspection)

    @Delete
    suspend fun deleteInspection(inspection: Inspection)

    // Room environments
    @Query("SELECT * FROM room_environments WHERE inspectionId = :inspectionId ORDER BY id ASC")
    fun getRoomsForInspection(inspectionId: Int): Flow<List<RoomEnv>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoom(room: RoomEnv): Long

    @Update
    suspend fun updateRoom(room: RoomEnv)

    @Delete
    suspend fun deleteRoom(room: RoomEnv)

    @Query("SELECT * FROM room_environments WHERE id = :roomId")
    suspend fun getRoomById(roomId: Int): RoomEnv?

    // Inspection items
    @Query("SELECT * FROM inspection_items WHERE roomId = :roomId ORDER BY id ASC")
    fun getItemsForRoom(roomId: Int): Flow<List<InspectionItem>>

    @Query("SELECT * FROM inspection_items WHERE id = :id")
    suspend fun getItemById(id: Int): InspectionItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InspectionItem): Long

    @Update
    suspend fun updateItem(item: InspectionItem)

    @Delete
    suspend fun deleteItem(item: InspectionItem)

    // Cross queries
    @Query("""
        SELECT inspection_items.* FROM inspection_items 
        INNER JOIN room_environments ON inspection_items.roomId = room_environments.id 
        WHERE room_environments.inspectionId = :inspectionId
    """)
    fun getAllItemsForInspection(inspectionId: Int): Flow<List<InspectionItem>>
}
