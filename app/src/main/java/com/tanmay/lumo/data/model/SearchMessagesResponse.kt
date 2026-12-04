package com.tanmay.lumo.data.model

data class SearchMessagesResponse(
    val success: Boolean,
    val messages: List<Message>
)
