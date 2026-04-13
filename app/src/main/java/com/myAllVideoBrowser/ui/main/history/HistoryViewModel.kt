package com.myAllVideoBrowser.ui.main.history

import androidx.lifecycle.viewModelScope
import com.myAllVideoBrowser.data.local.room.entity.HistoryItem
import com.myAllVideoBrowser.data.repository.HistoryRepository
import com.myAllVideoBrowser.ui.main.base.BaseViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import javax.inject.Inject

data class HistoryUiState(
    val historyItems: List<HistoryItem> = emptyList(),
    val searchHistoryItems: List<HistoryItem> = emptyList(),
    val searchQuery: String = "",
    val isLoadingHistory: Boolean = true,
)

class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
) :
    BaseViewModel() {
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState = _uiState.asStateFlow()

    val executorSingleHistory = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    private val historyExecutor = Executors.newFixedThreadPool(1).asCoroutineDispatcher()

    private val additionalExecutor = Executors.newFixedThreadPool(1).asCoroutineDispatcher()

    override fun start() {
        fetchAllHistory()
    }

    override fun stop() {
    }

    private fun fetchAllHistory() {
        updateState { copy(isLoadingHistory = true) }

        viewModelScope.launch(additionalExecutor) {
            val history = historyRepository.getAllHistory().blockingFirst()
            updateState {
                copy(
                    historyItems = history,
                    searchHistoryItems = filterHistory(history, searchQuery),
                    isLoadingHistory = false
                )
            }
        }
    }

    fun saveHistory(historyItem: HistoryItem) {
        viewModelScope.launch(historyExecutor) {
            try {
                historyRepository.saveHistory(historyItem)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun deleteHistory(historyItem: HistoryItem) {
        viewModelScope.launch(historyExecutor) {
            try {
                val newItems = uiState.value.historyItems.filter { it.id != historyItem.id }
                updateState {
                    copy(
                        historyItems = newItems,
                        searchHistoryItems = filterHistory(newItems, searchQuery)
                    )
                }
                historyRepository.deleteHistory(historyItem)
            } catch (e: Throwable) {
                e.printStackTrace()
            }
        }
    }

    fun queryHistory(query: String) {
        val normalizedQuery = query.trim()
        val items = uiState.value.historyItems
        updateState {
            copy(
                searchQuery = query,
                searchHistoryItems = filterHistory(items, normalizedQuery)
            )
        }
    }

    fun clearHistory() {
        viewModelScope.launch(historyExecutor) {
            updateState { copy(isLoadingHistory = true) }
            historyRepository.deleteAllHistory()
            updateState {
                copy(
                    historyItems = emptyList(),
                    searchHistoryItems = emptyList(),
                    isLoadingHistory = false
                )
            }
        }
    }

    private fun filterHistory(items: List<HistoryItem>, query: String): List<HistoryItem> {
        if (query.isEmpty()) return emptyList()
        return items.filter { it.url.contains(query) || it.title?.contains(query) == true }
    }

    private fun updateState(transform: HistoryUiState.() -> HistoryUiState) {
        _uiState.update(transform)
    }
}
