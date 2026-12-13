package app.stylemate.presentation.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.stylemate.data.WardrobeRepository
import app.stylemate.domain.ClothingItem
import app.stylemate.domain.Messages
import app.stylemate.presentation.common.MessageBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Гардероб: список вещей, фильтр по категории и удаление вещи.
 *
 * Зависимости приходят в конструкторе — ViewModel ничего не знает
 * ни о `Application`, ни о DI-контейнере.
 */
class WardrobeViewModel(
    private val repo: WardrobeRepository,
    private val messages: MessageBus
) : ViewModel() {

    /** Все вещи — единственный источник правды для гардероба и главной. */
    val items: StateFlow<List<ClothingItem>> = repo.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Выбранная категория-фильтр; null — «Все». */
    private val _categoryFilter = MutableStateFlow<String?>(null)
    val categoryFilter: StateFlow<String?> = _categoryFilter.asStateFlow()

    /** Вещи с учётом фильтра — считается здесь, а не в Composable. */
    val filteredItems: StateFlow<List<ClothingItem>> =
        kotlinx.coroutines.flow.combine(items, _categoryFilter) { list, filter ->
            if (filter == null) list else list.filter { it.category.name == filter }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onCategorySelected(categoryKey: String?) {
        _categoryFilter.value = categoryKey
    }

    fun deleteItem(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repo.deleteItem(id)
            messages.show(Messages.ITEM_DELETED)
            onDone()
        }
    }
}
