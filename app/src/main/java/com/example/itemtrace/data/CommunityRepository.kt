package com.example.itemtrace.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

// Recovery request model
data class Claim(

    val id: String = "",
    val itemId: String = "",
    val itemTitle: String = "",
    val ownerId: String = "",
    val claimantId: String = "",
    val message: String = "",
    val response: String = "",
    val status: String = "PENDING",
    val createdAt: Long = 0L
)

class CommunityRepository {

    private val db = FirebaseFirestore.getInstance()

    private val claims = db.collection("claims")

    private val items = db.collection("items")

    private val reports = db.collection("reports")

    private fun blockedCollection(userId: String) =
        db.collection("blockedUsers")
            .document(userId)
            .collection("users")

    // Send a recovery request
    fun sendClaim(

        item: Item,

        userId: String,

        message: String,

        onResult: (Boolean, String) -> Unit

    ) {

        val claimId = "${item.id}_$userId"

        val data = hashMapOf<String, Any>(

            "itemId" to item.id,
            "itemTitle" to item.title,
            "ownerId" to item.ownerId,
            "claimantId" to userId,
            "message" to message.trim(),
            "response" to "",
            "status" to "PENDING",
            "createdAt" to FieldValue.serverTimestamp()
        )

        claims.document(claimId)
            .set(data)

            .addOnSuccessListener {

                onResult(
                    true,
                    "Recovery request sent."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    "Unable to send request. You may have already " +
                            "submitted one, or this item is unavailable."
                )
            }
    }

    // Listen for incoming or outgoing claims
    fun observeClaims(

        userId: String,

        incoming: Boolean,

        onResult: (List<Claim>) -> Unit,

        onError: (String) -> Unit

    ): ListenerRegistration {

        val field = if (incoming) {
            "ownerId"
        } else {
            "claimantId"
        }

        return claims
            .whereEqualTo(field, userId)
            .limit(50)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    onError(
                        error.localizedMessage
                            ?: "Unable to load requests."
                    )

                } else {

                    val result = snapshot
                        ?.documents
                        ?.map { doc ->

                            Claim(

                                id = doc.id,

                                itemId = doc.getString(
                                    "itemId"
                                ).orEmpty(),

                                itemTitle = doc.getString(
                                    "itemTitle"
                                ).orEmpty(),

                                ownerId = doc.getString(
                                    "ownerId"
                                ).orEmpty(),

                                claimantId = doc.getString(
                                    "claimantId"
                                ).orEmpty(),

                                message = doc.getString(
                                    "message"
                                ).orEmpty(),

                                response = doc.getString(
                                    "response"
                                ).orEmpty(),

                                status = doc.getString(
                                    "status"
                                ) ?: "PENDING",

                                createdAt = doc.getTimestamp(
                                    "createdAt"
                                )?.toDate()?.time ?: 0L
                            )
                        }
                        ?.sortedByDescending {
                            it.createdAt
                        }
                        ?: emptyList()

                    onResult(result)
                }
            }
    }

    // Accept or decline a recovery request
    fun respondToClaim(

        claimId: String,

        accepted: Boolean,

        response: String,

        onResult: (Boolean, String) -> Unit

    ) {

        val status = if (accepted) {
            "ACCEPTED"
        } else {
            "DECLINED"
        }

        claims.document(claimId)

            .update(

                mapOf(

                    "status" to status,

                    "response" to response.trim()
                )
            )

            .addOnSuccessListener {

                onResult(
                    true,
                    if (accepted) {
                        "Request accepted."
                    } else {
                        "Request declined."
                    }
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    it.localizedMessage
                        ?: "Unable to update request."
                )
            }
    }

    // Edit an existing item report
    fun editItem(

        itemId: String,

        title: String,

        description: String,

        category: String,

        location: String,

        onResult: (Boolean, String) -> Unit

    ) {

        items.document(itemId)

            .update(

                mapOf(

                    "title" to title.trim(),

                    "description" to description.trim(),

                    "category" to category,

                    "location" to location.trim()
                )
            )

            .addOnSuccessListener {

                onResult(
                    true,
                    "Report updated successfully."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    it.localizedMessage
                        ?: "Unable to update report."
                )
            }
    }

    // Report inappropriate content or users
    fun report(

        userId: String,

        targetId: String,

        sourceId: String,

        sourceType: String,

        kind: String,

        reason: String,

        onResult: (Boolean, String) -> Unit

    ) {

        val data = hashMapOf<String, Any>(

            "reporterId" to userId,

            "targetId" to targetId,

            "sourceId" to sourceId,

            "sourceType" to sourceType,

            "kind" to kind,

            "reason" to reason.trim(),

            "status" to "PENDING",

            "createdAt" to FieldValue.serverTimestamp()
        )

        reports.add(data)

            .addOnSuccessListener {

                onResult(
                    true,
                    "Report submitted for moderation."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    "Unable to submit report. Please try again."
                )
            }
    }

    // Block or unblock a member
    fun setBlocked(

        userId: String,

        targetId: String,

        blocked: Boolean,

        onResult: (Boolean, String) -> Unit

    ) {

        val reference =
            blockedCollection(userId)
                .document(targetId)

        val task = if (blocked) {

            reference.set(

                mapOf(
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

        } else {

            reference.delete()
        }

        task.addOnSuccessListener {

            onResult(
                true,
                if (blocked) {
                    "User blocked."
                } else {
                    "User unblocked."
                }
            )

        }.addOnFailureListener {

            onResult(
                false,
                "Unable to update blocked users."
            )
        }
    }

    // Listen for blocked members
    fun observeBlockedUsers(

        userId: String,

        onResult: (Set<String>) -> Unit,

        onError: (String) -> Unit

    ): ListenerRegistration {

        return blockedCollection(userId)

            .addSnapshotListener { snapshot, error ->

                if (error != null) {

                    onError(
                        error.localizedMessage
                            ?: "Unable to load blocked users."
                    )

                } else {

                    onResult(

                        snapshot
                            ?.documents
                            ?.map { it.id }
                            ?.toSet()
                            ?: emptySet()
                    )
                }
            }
    }
}