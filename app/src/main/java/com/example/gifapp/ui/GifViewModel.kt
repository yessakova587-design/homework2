package com.example.gifapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.gifapp.GifApp
import com.example.gifapp.data.CachedGifs
import com.example.gifapp.data.GifItem
import com.example.gifapp.data.GifRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Всё, что нужно экрану, чтобы нарисоваться. Экран не хранит ничего «своего». */
data class GifUiState(
    val items: List<GifItem> = emptyList(),
    val isInitialLoading: Boolean = true,   // крутилка по центру
    val initialError: Boolean = false,      // заглушка с кнопкой «Повторить»
    val isPaginating: Boolean = false,      // крутилка внизу списка
    val paginationError: Boolean = false,   // «Повторить» внизу списка
    val endReached: Boolean = false         // данных больше нет
)

/**
 * ViewModel хранит состояние и переживает поворот экрана.
 * Благодаря этому уже загруженный список не пропадает и не грузится заново.
 */
class GifViewModel(private val repository: GifRepository) : ViewModel() {

    private val _state = MutableStateFlow(GifUiState())
    val state: StateFlow<GifUiState> = _state.asStateFlow()

    private var nextOffset = 0
    private var loadJob: Job? = null

    init {
        loadInitial()
    }

    /** Первая загрузка (и кнопка «Повторить» на большой заглушке). */
    fun loadInitial() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.value = GifUiState(isInitialLoading = true)
            repository.fetchPage(offset = 0).fold(
                onSuccess = { page ->
                    val items = page.items.distinctBy { it.id }
                    nextOffset = page.nextOffset
                    _state.value = GifUiState(
                        items = items,
                        isInitialLoading = false,
                        endReached = !page.hasMore
                    )
                    repository.saveCache(CachedGifs(items, nextOffset))
                },
                onFailure = {
                    // Сети нет — пробуем показать то, что сохранили на диск
                    val cached = repository.loadCache()
                    if (cached != null && cached.items.isNotEmpty()) {
                        nextOffset = cached.nextOffset
                        _state.value = GifUiState(items = cached.items, isInitialLoading = false)
                    } else {
                        _state.value = GifUiState(isInitialLoading = false, initialError = true)
                    }
                }
            )
        }
    }

    /** Подгрузка следующей страницы. Вызывается экраном, когда список почти закончился. */
    fun loadNextPage() {
        val s = _state.value
        if (s.isInitialLoading || s.initialError || s.isPaginating ||
            s.paginationError || s.endReached
        ) return

        loadJob = viewModelScope.launch {
            _state.update { it.copy(isPaginating = true) }
            repository.fetchPage(offset = nextOffset).fold(
                onSuccess = { page ->
                    nextOffset = page.nextOffset
                    // Отбрасываем дубли: Giphy иногда повторяет картинки между страницами
                    val known = _state.value.items.mapTo(HashSet()) { it.id }
                    val fresh = page.items.filter { known.add(it.id) }
                    val all = _state.value.items + fresh
                    _state.update {
                        it.copy(items = all, isPaginating = false, endReached = !page.hasMore)
                    }
                    repository.saveCache(CachedGifs(all, nextOffset))
                },
                onFailure = {
                    _state.update { it.copy(isPaginating = false, paginationError = true) }
                }
            )
        }
    }

    /** Кнопка «Повторить» внизу списка. */
    fun retryPagination() {
        _state.update { it.copy(paginationError = false) }
        loadNextPage()
    }

    companion object {
        /** Рецепт, как создать ViewModel с репозиторием из GifApp. */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as GifApp
                GifViewModel(app.repository)
            }
        }
    }
}
