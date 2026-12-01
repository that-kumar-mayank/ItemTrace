package com.example.itemtrace.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class ItemRepository {

    private val db = FirebaseFirestore.getInstance()

    private val items = db.collection("items")

    private val images = db.collection("itemImages")

    private val photoCache =
        mutableMapOf<String, Bitmap>()

    // Convert a Firestore document into an Item
    private fun toItem(doc: DocumentSnapshot): Item {

        return Item(
            id = doc.id,
            ownerId = doc.getString("ownerId").orEmpty(),
            title = doc.getString("title").orEmpty(),
            description = doc.getString("description").orEmpty(),
            category = doc.getString("category") ?: "Other",
            type = doc.getString("type") ?: "LOST",
            location = doc.getString("location").orEmpty(),
            status = doc.getString("status") ?: "ACTIVE",
            hasPhoto = doc.getBoolean("hasPhoto") ?: false,
            createdAt = doc.getTimestamp("createdAt")
                ?.toDate()
                ?.time ?: 0L
        )
    }

    // Listen for recent items
    fun observeItems(

        ownerId: String? = null,

        onResult: (List<Item>) -> Unit,

        onError: (String) -> Unit

    ): ListenerRegistration {

        val query = if (ownerId == null) {

            items.orderBy(
                "createdAt",
                Query.Direction.DESCENDING
            ).limit(50)

        } else {

            items.whereEqualTo(
                "ownerId",
                ownerId
            ).limit(50)
        }

        return query.addSnapshotListener { snapshot, error ->

            if (error != null) {

                onError(
                    error.localizedMessage
                        ?: "Unable to load items."
                )

            } else {

                val result = snapshot
                    ?.documents
                    ?.map { toItem(it) }
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()

                onResult(result)
            }
        }
    }

    // Publish a lost or found item
    fun publishItem(

        item: Item,

        photo: ByteArray?,

        onResult: (Boolean, String) -> Unit

    ) {

        if (photo != null &&
            (photo.isEmpty() || photo.size > 102400)
        ) {

            onResult(false, "Photo exceeds the allowed size.")
            return
        }

        val itemRef = items.document()

        val data = hashMapOf<String, Any>(
            "ownerId" to item.ownerId,
            "title" to item.title,
            "description" to item.description,
            "category" to item.category,
            "type" to item.type,
            "location" to item.location,
            "status" to "ACTIVE",
            "hasPhoto" to (photo != null),
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()

        batch.set(itemRef, data)

        if (photo != null) {

            val imageData = hashMapOf<String, Any>(
                "ownerId" to item.ownerId,
                "image" to Blob.fromBytes(photo)
            )

            batch.set(
                images.document(itemRef.id),
                imageData
            )
        }

        batch.commit()

            .addOnSuccessListener {

                onResult(
                    true,
                    "Item reported successfully."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    it.localizedMessage
                        ?: "Unable to publish item."
                )
            }
    }

    // Load a compressed item photograph
    fun loadPhoto(

        itemId: String,

        onResult: (Bitmap?) -> Unit

    ) {

        val cached = photoCache[itemId]

        if (cached != null) {

            onResult(cached)
            return
        }

        images.document(itemId)
            .get()

            .addOnSuccessListener { document ->

                val bytes = document
                    .getBlob("image")
                    ?.toBytes()

                val bitmap = bytes?.let {

                    BitmapFactory.decodeByteArray(
                        it,
                        0,
                        it.size
                    )
                }

                if (bitmap != null) {

                    // Keep the in-memory cache bounded
                    if (photoCache.size >= 40) {
                        photoCache.clear()
                    }

                    photoCache[itemId] = bitmap
                }

                onResult(bitmap)
            }

            .addOnFailureListener {

                onResult(null)
            }
    }

    // Mark an item as recovered
    fun markRecovered(

        itemId: String,

        onResult: (Boolean, String) -> Unit

    ) {

        items.document(itemId)
            .update("status", "RECOVERED")

            .addOnSuccessListener {

                onResult(
                    true,
                    "Item marked as recovered."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    it.localizedMessage
                        ?: "Unable to update item."
                )
            }
    }

    // Delete an item and its photograph together
    fun deleteItem(

        item: Item,

        onResult: (Boolean, String) -> Unit

    ) {

        val batch = db.batch()

        batch.delete(items.document(item.id))

        if (item.hasPhoto) {

            batch.delete(images.document(item.id))
        }

        batch.commit()

            .addOnSuccessListener {

                photoCache.remove(item.id)

                onResult(
                    true,
                    "Item deleted successfully."
                )
            }

            .addOnFailureListener {

                onResult(
                    false,
                    it.localizedMessage
                        ?: "Unable to delete item."
                )
            }
    }
}