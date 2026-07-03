package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "inspections")
data class Inspection(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val subtitle: String,
    val address: String,
    val date: String,
    val status: String, // "PENDENTE", "EM_ANDAMENTO", "CONCLUIDO"
    val georeferencedLocation: String = "Av. das Nações Unidas, 12901 - Brooklin, SP",
    val locationTimestamp: String = "14/10/2023 - 15:42",
    val inspectorName: String = "Carlos Alberto de Souza",
    val inspectorCrea: String = "CREA-SP: 123.456.789-0",
    val inspectorSignature: String? = null, // Base64 or simple representation of drawn path
    val clientName: String = "Mariana de Oliveira Santos",
    val clientCpf: String = "CPF: 987.654.321-00",
    val clientSignature: String? = null
)

@Entity(tableName = "room_environments")
data class RoomEnv(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val inspectionId: Int,
    val name: String,
    val icon: String // "living", "kitchen", "bed", "bathroom", "king_bed" etc.
)

@Entity(tableName = "inspection_items")
data class InspectionItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roomId: Int,
    val name: String,
    val status: String, // "OK", "FALHA", "AGUARDANDO"
    val observations: String = "",
    val imageUrls: String = "" // Semicolon-separated image links
)
