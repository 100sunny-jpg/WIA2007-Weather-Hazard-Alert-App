package com.example.myapplication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import java.util.UUID

// What kind of hazard was reported. The enum name (FLOOD, DRAIN...) is what is
// stored in Firestore; the label is what the screens show.
enum class HazardCategory(val label: String) {
    FLOOD("Flooded road"),
    DRAIN("Blocked drain"),
    TREE("Fallen tree"),
    OTHER("Other");

    companion object {
        fun fromLabel(label: String): HazardCategory =
            entries.firstOrNull { it.label == label } ?: OTHER
    }
}

enum class HazardStatus { ACTIVE, CLEARED, EXPIRED }

// How many "No, it's gone" answers clear a hazard from the map
const val CLEAR_VOTES_NEEDED = 2

data class Hazard(
    val id: String,
    val category: HazardCategory,
    val description: String,
    val locationLabel: String,
    val createdAt: Long,                       // milliseconds since 1970 (UTC)
    val status: HazardStatus = HazardStatus.ACTIVE,
    val hasPhoto: Boolean = false,
    val confirmCount: Int = 0,                 // people who said "Yes, still happening"
    val clearCount: Int = 0                    // people who said "No, it's gone"
)

// The screens only talk to this interface.
// The app uses FirebaseHazardRepository (FirebaseHazardRepository.kt).
// FakeHazardRepository is kept for testing without the internet.
interface HazardRepository {
    val hazards: StateFlow<List<Hazard>>
    fun submit(category: HazardCategory, description: String, locationLabel: String, photoJpeg: ByteArray?)
    fun vote(hazardId: String, stillHappening: Boolean)
    suspend fun loadPhoto(hazardId: String): ByteArray?
    fun stop() {}   // stop listening for updates (used by Firebase)
}

// In-memory list for offline testing. Data is lost when the app closes.
object FakeHazardRepository : HazardRepository {
    private val _hazards = MutableStateFlow(
        listOf(
            Hazard(
                id = "sample-1",
                category = HazardCategory.FLOOD,
                description = "Water is pooling beside the library kerb after rain.",
                locationLabel = "Near UM Library",
                createdAt = System.currentTimeMillis()
            )
        )
    )
    private val photos = mutableMapOf<String, ByteArray>()
    override val hazards: StateFlow<List<Hazard>> = _hazards.asStateFlow()

    override fun submit(category: HazardCategory, description: String, locationLabel: String, photoJpeg: ByteArray?) {
        val id = UUID.randomUUID().toString()
        if (photoJpeg != null) photos[id] = photoJpeg
        _hazards.update { current ->
            current + Hazard(
                id = id,
                category = category,
                description = description.trim(),
                locationLabel = locationLabel,
                createdAt = System.currentTimeMillis(),
                hasPhoto = photoJpeg != null
            )
        }
    }

    override fun vote(hazardId: String, stillHappening: Boolean) {
        _hazards.update { list ->
            list.map { h ->
                if (h.id != hazardId) h
                else if (stillHappening) h.copy(confirmCount = h.confirmCount + 1)
                else {
                    val clears = h.clearCount + 1
                    h.copy(
                        clearCount = clears,
                        status = if (clears >= CLEAR_VOTES_NEEDED) HazardStatus.CLEARED else h.status
                    )
                }
            }
        }
    }

    override suspend fun loadPhoto(hazardId: String): ByteArray? = photos[hazardId]
}

class HazardViewModel(
    // Swap to FakeHazardRepository here to test without Firebase
    private val repository: HazardRepository = FirebaseHazardRepository()
) : ViewModel() {
    val hazards: StateFlow<List<Hazard>> = repository.hazards

    // Reports this person has already answered "Still happening?" for (this session only)
    private val _votedIds = MutableStateFlow<Set<String>>(emptySet())
    val votedIds: StateFlow<Set<String>> = _votedIds.asStateFlow()

    fun submit(category: HazardCategory, description: String, locationLabel: String, photo: Bitmap?) {
        viewModelScope.launch {
            // Shrinking the photo is slow, so do it off the main thread
            val jpeg = photo?.let { withContext(Dispatchers.Default) { compressForUpload(it) } }
            repository.submit(category, description, locationLabel, jpeg)
        }
    }

    fun vote(hazardId: String, stillHappening: Boolean) {
        if (hazardId in _votedIds.value) return   // one answer per report
        _votedIds.update { it + hazardId }
        repository.vote(hazardId, stillHappening)
    }

    suspend fun loadPhoto(hazardId: String): ByteArray? = repository.loadPhoto(hazardId)

    override fun onCleared() {
        repository.stop()
    }
}

// Campus places the reporter can pick from, with their map position (latitude, longitude).
// The names are saved in Firestore as locationLabel, so don't rename one that reports already use.
// GPS can replace this list later.
val CampusPlaceCoordinates: Map<String, Pair<Double, Double>> = linkedMapOf(
    "Near UM Library" to (3.1202797754309417 to 101.65442958858408),
    "Faculty of Computer Science & IT" to (3.138314518357536 to 101.64858353939839),
    "Faculty of Arts and Social Sciences" to (3.121152629461704 to 101.65305420872082),
    "Faculty of Engineering" to (3.1317427406744716 to 101.65455907107787),
    "Dewan Tunku Canselor" to (3.121696368114433 to 101.65657990872072),
    "Kompleks Perdanasiswa" to (3.1216437456381123 to 101.65485332221377),
    "Tasik Varsiti" to (3.1193508150883145 to 101.65722314735221),
    "KK1 Tuanku Abdul Rahman (ASTAR)" to (3.1175427042079455 to 101.65929675104962),
    "KK2 Tuanku Bahiyah" to (3.1178549689404087 to 101.65723281056964),
    "KK3 Tuanku Kurshiah" to (3.1239568644731244 to 101.65007433755656),
    "KK4 Bestari" to (3.125006890099303 to 101.64938562221376),
    "KK5 Dayasari" to (3.1274258561488764 to 101.65828121592233),
    "KK6 Ibnu Sina" to (3.1153306045704867 to 101.65527413755642),
    "KK7 Za'ba" to (3.1264958284750612 to 101.65025826269421),
    "KK8 Kinabalu" to (3.1301021149764585 to 101.64936092406293),
    "KK9 Tun Syed Zahiruddin" to (3.1209875104482454 to 101.64563193878665),
    "KK10 Tun Ahmad Zaidi" to (3.1306803955316944 to 101.65032121851681),
    "KK11 Ungku Aziz" to (3.1295170664297975 to 101.6605784528984),
    "KK12 Raja Dr. Nazrin Shah" to (3.1260350216713633 to 101.66080920872068),
    "KK13" to (3.119197229822418 to 101.6387150817339)
)

val CampusPlaces: List<String> = CampusPlaceCoordinates.keys.toList()

// Where the map opens: the middle of the main campus
const val UM_CENTRE_LAT = 3.1235
const val UM_CENTRE_LNG = 101.6540
