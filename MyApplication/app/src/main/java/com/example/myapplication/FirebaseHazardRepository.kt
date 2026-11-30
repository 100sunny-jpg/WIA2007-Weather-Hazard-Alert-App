package com.example.myapplication

import android.util.Base64
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Date
import kotlin.coroutines.resume

private const val TAG = "HazardRepo"
private const val COLLECTION = "hazard_reports"
private const val PHOTO_COLLECTION = "hazard_photos"
private const val REPORT_LIFETIME_MS = 24 * 60 * 60 * 1000L   // reports expire after 24 hours

/**
 * Reads and writes hazard reports in Cloud Firestore.
 * - "hazard_reports": one document per report (small, so the map loads fast)
 * - "hazard_photos": the report's photo, same document id, loaded only when its card is opened
 * Every phone listening to "hazard_reports" gets new reports and votes automatically.
 */
class FirebaseHazardRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : HazardRepository {

    private val _hazards = MutableStateFlow<List<Hazard>>(emptyList())
    override val hazards: StateFlow<List<Hazard>> = _hazards.asStateFlow()

    // Live listener: runs once at the start, then again whenever a report is added or changed
    private val registration: ListenerRegistration = db.collection(COLLECTION)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "Could not read hazard reports (check Firestore rules)", error)
                return@addSnapshotListener
            }
            _hazards.value = snapshot?.documents?.mapNotNull { it.toHazard() } ?: emptyList()
        }

    override fun submit(
        category: HazardCategory,
        description: String,
        locationLabel: String,
        photoJpeg: ByteArray?
    ) {
        val reportRef = db.collection(COLLECTION).document()   // new id, chosen before saving
        val report = hashMapOf(
            "userId" to (FirebaseAuth.getInstance().currentUser?.uid ?: "anonymous"),
            "category" to category.name,                 // stored as a code: FLOOD, DRAIN, TREE, OTHER
            "description" to description.trim(),
            "locationLabel" to locationLabel,
            "status" to HazardStatus.ACTIVE.name,
            "hasPhoto" to (photoJpeg != null),
            "confirmCount" to 0,
            "clearCount" to 0,
            "createdAt" to FieldValue.serverTimestamp(),  // server time, so phone clocks don't matter
            "expiresAt" to Timestamp(Date(System.currentTimeMillis() + REPORT_LIFETIME_MS))
        )

        // Save the report and its photo together: both are saved, or neither is
        val batch = db.batch()
        batch.set(reportRef, report)
        if (photoJpeg != null) {
            val photoRef = db.collection(PHOTO_COLLECTION).document(reportRef.id)
            batch.set(photoRef, hashMapOf("data" to Base64.encodeToString(photoJpeg, Base64.NO_WRAP)))
        }
        batch.commit()
            .addOnSuccessListener { Log.d(TAG, "Report saved: ${reportRef.id}") }
            .addOnFailureListener { Log.w(TAG, "Report not saved (check Firestore rules)", it) }
    }

    /**
     * "Still happening?" answer. Yes adds to confirmCount; No adds to clearCount, and once
     * CLEAR_VOTES_NEEDED people say No, the report is marked CLEARED and leaves the map.
     * A transaction is used so two people answering at the same moment are both counted.
     */
    override fun vote(hazardId: String, stillHappening: Boolean) {
        val ref = db.collection(COLLECTION).document(hazardId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            if (stillHappening) {
                val confirms = (snapshot.getLong("confirmCount") ?: 0L) + 1
                transaction.update(ref, "confirmCount", confirms)
            } else {
                val clears = (snapshot.getLong("clearCount") ?: 0L) + 1
                if (clears >= CLEAR_VOTES_NEEDED) {
                    transaction.update(ref, "clearCount", clears, "status", HazardStatus.CLEARED.name)
                } else {
                    transaction.update(ref, "clearCount", clears)
                }
            }
            null
        }
            .addOnSuccessListener { Log.d(TAG, "Vote saved for $hazardId") }
            .addOnFailureListener { Log.w(TAG, "Vote not saved (check Firestore rules)", it) }
    }

    override suspend fun loadPhoto(hazardId: String): ByteArray? =
        suspendCancellableCoroutine { continuation ->
            db.collection(PHOTO_COLLECTION).document(hazardId).get()
                .addOnSuccessListener { doc ->
                    val encoded = doc.getString("data")
                    continuation.resume(encoded?.let { Base64.decode(it, Base64.NO_WRAP) })
                }
                .addOnFailureListener {
                    Log.w(TAG, "Photo not loaded for $hazardId", it)
                    continuation.resume(null)
                }
        }

    override fun stop() {
        registration.remove()
    }
}

// Turns one Firestore document into a Hazard. Skips documents with missing or unknown fields.
private fun DocumentSnapshot.toHazard(): Hazard? {
    val category = getString("category")
        ?.let { code -> HazardCategory.entries.firstOrNull { it.name == code } } ?: return null
    val status = getString("status")
        ?.let { code -> HazardStatus.entries.firstOrNull { it.name == code } } ?: HazardStatus.ACTIVE
    // A brand-new report has no server time yet, so use an estimate until it arrives
    val created = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    return Hazard(
        id = id,
        category = category,
        description = getString("description").orEmpty(),
        locationLabel = getString("locationLabel").orEmpty(),
        createdAt = created?.toDate()?.time ?: System.currentTimeMillis(),
        status = status,
        hasPhoto = getBoolean("hasPhoto") ?: false,
        confirmCount = (getLong("confirmCount") ?: 0L).toInt(),
        clearCount = (getLong("clearCount") ?: 0L).toInt()
    )
}
