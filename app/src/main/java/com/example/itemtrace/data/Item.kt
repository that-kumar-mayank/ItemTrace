package com.example.itemtrace.data

data class Item(

    val id: String = "",

    val ownerId: String = "",

    val title: String = "",

    val description: String = "",

    val category: String = "Other",

    val type: String = "LOST",

    val location: String = "",

    val status: String = "ACTIVE",

    val hasPhoto: Boolean = false,

    val createdAt: Long = 0L
)

val itemCategories = listOf(
    "Electronics",
    "Bags",
    "Wallets",
    "Keys",
    "Books",
    "Clothing",
    "Accessories",
    "Other"
)