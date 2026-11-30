package Sawari.com.data

import Sawari.com.safety.SAFETY_STATUS_ACTIVE
import Sawari.com.safety.SafetyAlert
import Sawari.com.safety.SafetyRadarEngine
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/**
 * Firebase Realtime Database repository for the real-time Sawari Safety Radar System.
 * Stores Passenger & Captain emergency & anomaly alerts under `/safetyAlerts/{alertId}`
 * and safe check logs under `/safetyRadarLogs/{rideId}/{logId}`.
 */
private const val SAFETY_RADAR_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

class SafetyRadarRepository(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(SAFETY_RADAR_RTDB_URL)
) {
    private val safetyAlertsRef get() = rtdb.getReference("safetyAlerts")
    private val safetyLogsRef get() = rtdb.getReference("safetyRadarLogs")

    suspend fun createSafetyAlert(alert: SafetyAlert): Result<String> {
        return try {
            val alertRef = safetyAlertsRef.push()
            val alertId = alertRef.key ?: "alert_${System.currentTimeMillis()}"
            val payload = SafetyRadarEngine.buildSafetyAlertPayload(
                alert = alert.copy(id = alertId, status = SAFETY_STATUS_ACTIVE),
                timestampValue = ServerValue.TIMESTAMP
            )
            withTimeout(12_000L) {
                alertRef.setValue(payload).await()
            }
            Result.success(alertId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logSafeCheckResponse(
        rideId: String,
        alertType: String,
        triggeredBy: String,
        latitude: Double,
        longitude: Double
    ): Result<Unit> {
        return try {
            val safeRideId = rideId.ifBlank { "unknown_ride" }
            val logRef = safetyLogsRef.child(safeRideId).push()
            val payload = mapOf(
                "rideId" to safeRideId,
                "alertType" to alertType,
                "triggeredBy" to triggeredBy,
                "response" to "SAFE",
                "latitude" to latitude,
                "longitude" to longitude,
                "timestamp" to ServerValue.TIMESTAMP
            )
            withTimeout(10_000L) {
                logRef.setValue(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
