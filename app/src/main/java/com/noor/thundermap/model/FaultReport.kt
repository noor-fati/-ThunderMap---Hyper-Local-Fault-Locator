package com.noor.thundermap.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.ServerTimestamp

data class FaultReport(
    @DocumentId
    val id: String = "",
    val incidentType: String = "",
    val description: String = "",
    val location: GeoPoint = GeoPoint(0.0, 0.0),
    val address: String = "",
    val status: String = "Reported",
    @ServerTimestamp
    val reportedAt: Timestamp? = null,
    val referenceId: Int = 0
)