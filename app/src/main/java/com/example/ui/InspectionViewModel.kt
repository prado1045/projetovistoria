package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class InspectionWithStats(
    val inspection: Inspection,
    val totalItems: Int,
    val verifiedItems: Int,
    val conformityItems: Int, // "OK"
    val pendingItems: Int,     // "FALHA"
    val progressPercent: Int
)

data class RoomWithItems(
    val room: RoomEnv,
    val items: List<InspectionItem>,
    val verifiedCount: Int,
    val totalCount: Int,
    val isCompleted: Boolean,
    val conformityCount: Int,
    val pendingCount: Int
)

class InspectionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: InspectionRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = InspectionRepository(database.inspectionDao())
    }

    // Search and Filter State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterStatus = MutableStateFlow("TODAS") // "TODAS", "PENDENTES", "EM_ANDAMENTO", "CONCLUIDAS"
    val filterStatus: StateFlow<String> = _filterStatus.asStateFlow()

    // Stream of all inspections mapped with their stats
    @OptIn(ExperimentalCoroutinesApi::class)
    val inspectionsWithStats: StateFlow<List<InspectionWithStats>> = repository.getAllInspections()
        .flatMapLatest { list ->
            if (list.isEmpty()) {
                flowOf(emptyList())
            } else {
                val flows = list.map { inspection ->
                    repository.getAllItemsForInspection(inspection.id).map { items ->
                        val total = items.size
                        val verified = items.count { it.status == "OK" || it.status == "FALHA" }
                        val conformities = items.count { it.status == "OK" }
                        val pendencies = items.count { it.status == "FALHA" }
                        val percent = if (total > 0) (verified * 100 / total) else 0

                        InspectionWithStats(
                            inspection = inspection,
                            totalItems = total,
                            verifiedItems = verified,
                            conformityItems = conformities,
                            pendingItems = pendencies,
                            progressPercent = percent
                        )
                    }
                }
                combine(flows) { it.toList() }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered Inspections stream
    val filteredInspections: StateFlow<List<InspectionWithStats>> = combine(
        inspectionsWithStats,
        _searchQuery,
        _filterStatus
    ) { list, query, filter ->
        list.filter { item ->
            // Search criteria
            val matchesSearch = item.inspection.title.contains(query, ignoreCase = true) ||
                    item.inspection.subtitle.contains(query, ignoreCase = true) ||
                    item.inspection.address.contains(query, ignoreCase = true)

            // Filter criteria
            val matchesFilter = when (filter) {
                "PENDENTES" -> item.inspection.status == "PENDENTE"
                "EM_ANDAMENTO" -> item.inspection.status == "EM_ANDAMENTO"
                "CONCLUIDAS" -> item.inspection.status == "CONCLUIDO"
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active inspection flow
    private val _activeInspectionId = MutableStateFlow<Int?>(null)
    
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeInspection: StateFlow<InspectionWithStats?> = _activeInspectionId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else {
                repository.getInspectionById(id).flatMapLatest { inspection ->
                    if (inspection == null) flowOf(null)
                    else {
                        repository.getAllItemsForInspection(id).map { items ->
                            val total = items.size
                            val verified = items.count { it.status == "OK" || it.status == "FALHA" }
                            val conformities = items.count { it.status == "OK" }
                            val pendencies = items.count { it.status == "FALHA" }
                            val percent = if (total > 0) (verified * 100 / total) else 0

                            InspectionWithStats(
                                inspection = inspection,
                                totalItems = total,
                                verifiedItems = verified,
                                conformityItems = conformities,
                                pendingItems = pendencies,
                                progressPercent = percent
                            )
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Active inspection's environments with items
    @OptIn(ExperimentalCoroutinesApi::class)
    val activeInspectionRooms: StateFlow<List<RoomWithItems>> = _activeInspectionId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else {
                repository.getRoomsForInspection(id).flatMapLatest { rooms ->
                    if (rooms.isEmpty()) flowOf(emptyList())
                    else {
                        val roomFlows = rooms.map { room ->
                            repository.getItemsForRoom(room.id).map { items ->
                                val total = items.size
                                val verified = items.count { it.status == "OK" || it.status == "FALHA" }
                                val conformity = items.count { it.status == "OK" }
                                val pending = items.count { it.status == "FALHA" }
                                val completed = total > 0 && verified == total
                                RoomWithItems(
                                    room = room,
                                    items = items,
                                    verifiedCount = verified,
                                    totalCount = total,
                                    isCompleted = completed,
                                    conformityCount = conformity,
                                    pendingCount = pending
                                )
                            }
                        }
                        combine(roomFlows) { it.toList() }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Active Edit Item State
    private val _activeItemId = MutableStateFlow<Int?>(null)
    val activeItemId: StateFlow<Int?> = _activeItemId.asStateFlow()

    private val _activeItem = MutableStateFlow<InspectionItem?>(null)
    val activeItem: StateFlow<InspectionItem?> = _activeItem.asStateFlow()

    fun selectInspection(id: Int?) {
        _activeInspectionId.value = id
    }

    fun selectItem(itemId: Int?) {
        _activeItemId.value = itemId
        if (itemId == null) {
            _activeItem.value = null
        } else {
            viewModelScope.launch {
                _activeItem.value = repository.getItemById(itemId)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterStatus(status: String) {
        _filterStatus.value = status
    }

    // Actions
    fun createInspection(title: String, subtitle: String, address: String, inspectorName: String = "Carlos Alberto de Souza", clientName: String = "Mariana de Oliveira Santos") {
        viewModelScope.launch {
            val dateStr = "30 Jun, 12:40"
            val newInspection = Inspection(
                title = title,
                subtitle = subtitle,
                address = address,
                date = dateStr,
                status = "PENDENTE",
                inspectorName = inspectorName,
                clientName = clientName
            )
            val inspectionId = repository.insertInspection(newInspection).toInt()
            
            // Add some typical default rooms to make it user friendly!
            val salaId = repository.insertRoom(RoomEnv(inspectionId = inspectionId, name = "Sala", icon = "living")).toInt()
            val cozinhaId = repository.insertRoom(RoomEnv(inspectionId = inspectionId, name = "Cozinha", icon = "kitchen")).toInt()
            val quartoId = repository.insertRoom(RoomEnv(inspectionId = inspectionId, name = "Quarto Principal", icon = "king_bed")).toInt()
            val banheiroId = repository.insertRoom(RoomEnv(inspectionId = inspectionId, name = "Banheiro", icon = "bathroom")).toInt()

            // Add default items to each room
            repository.insertItem(InspectionItem(roomId = salaId, name = "Pintura das Paredes", status = "AGUARDANDO"))
            repository.insertItem(InspectionItem(roomId = salaId, name = "Piso e Rodapés", status = "AGUARDANDO"))
            
            repository.insertItem(InspectionItem(roomId = cozinhaId, name = "Torneira e Pia", status = "AGUARDANDO"))
            repository.insertItem(InspectionItem(roomId = cozinhaId, name = "Instalação Elétrica", status = "AGUARDANDO"))
            
            repository.insertItem(InspectionItem(roomId = quartoId, name = "Pintura das Paredes", status = "AGUARDANDO"))
            repository.insertItem(InspectionItem(roomId = quartoId, name = "Piso Laminado", status = "AGUARDANDO"))
            
            repository.insertItem(InspectionItem(roomId = banheiroId, name = "Vaso Sanitário", status = "AGUARDANDO"))
            repository.insertItem(InspectionItem(roomId = banheiroId, name = "Torneiras e Pias", status = "AGUARDANDO"))
            
            // Auto select newly created inspection
            selectInspection(inspectionId)
        }
    }

    fun addRoom(inspectionId: Int, name: String, icon: String) {
        viewModelScope.launch {
            val roomId = repository.insertRoom(RoomEnv(inspectionId = inspectionId, name = name, icon = icon)).toInt()
            // Add one default item to keep it clean
            repository.insertItem(InspectionItem(roomId = roomId, name = "Pintura das Paredes", status = "AGUARDANDO"))
        }
    }

    fun deleteRoom(room: RoomEnv) {
        viewModelScope.launch {
            repository.deleteRoom(room)
        }
    }

    fun addItem(roomId: Int, name: String) {
        viewModelScope.launch {
            repository.insertItem(InspectionItem(roomId = roomId, name = name, status = "AGUARDANDO"))
        }
    }

    fun deleteItem(item: InspectionItem) {
        viewModelScope.launch {
            repository.deleteItem(item)
        }
    }

    fun updateItemStatus(itemId: Int, status: String, observations: String, imageUrls: String) {
        viewModelScope.launch {
            val current = repository.getItemById(itemId)
            if (current != null) {
                val updated = current.copy(
                    status = status,
                    observations = observations,
                    imageUrls = imageUrls
                )
                repository.updateItem(updated)
                
                // If the item was updated, let's refresh the active edit item
                if (_activeItemId.value == itemId) {
                    _activeItem.value = updated
                }

                // Auto advance inspection status if it is PENDENTE and now EM_ANDAMENTO
                _activeInspectionId.value?.let { insId ->
                    repository.getInspectionById(insId).firstOrNull()?.let { inspection ->
                        if (inspection.status == "PENDENTE") {
                            repository.updateInspection(inspection.copy(status = "EM_ANDAMENTO"))
                        }
                    }
                }
            }
        }
    }

    fun updateSignatures(inspectorSig: String?, clientSig: String?, status: String = "CONCLUIDO") {
        viewModelScope.launch {
            _activeInspectionId.value?.let { insId ->
                repository.getInspectionById(insId).firstOrNull()?.let { inspection ->
                    val updated = inspection.copy(
                        inspectorSignature = inspectorSig ?: inspection.inspectorSignature,
                        clientSignature = clientSig ?: inspection.clientSignature,
                        status = status
                    )
                    repository.updateInspection(updated)
                }
            }
        }
    }

    fun deleteInspection(inspection: Inspection) {
        viewModelScope.launch {
            repository.deleteInspection(inspection)
            if (_activeInspectionId.value == inspection.id) {
                selectInspection(null)
            }
        }
    }
}

class InspectionViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(InspectionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return InspectionViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
