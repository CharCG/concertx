package com.example.concertx.data.model

data class Transaction(
    val transactionId: Int,
    val userId: Int,
    val concertId: Int,
    val quantity: Int,
    val concertTitle: String,
    val venue: String,
    val date: String,
    val image: String
)
