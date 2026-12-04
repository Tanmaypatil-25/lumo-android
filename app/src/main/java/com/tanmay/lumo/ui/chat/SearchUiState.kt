package com.tanmay.lumo.ui.chat

import com.tanmay.lumo.data.model.Message

data class SearchUiState(
    val query: String = "",
    val results: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
