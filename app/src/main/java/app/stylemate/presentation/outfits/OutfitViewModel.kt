package app.stylemate.presentation.outfits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.stylemate.data.WardrobeRepository
import app.stylemate.domain.Messages
import app.stylemate.domain.Outfit
import app.stylemate.presentation.common.MessageBus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Образы: список, создание и редактирование комплекта, удаление.
 * Правило «в образе минимум две вещи» живёт здесь, а не в экране.
 */
class OutfitViewModel(
    private val repo: WardrobeRepository,
    private val messages: MessageBus,
    /** Нужен только для строки «Образ от <дата>» из ресурсов; логики в ViewModel не добавляет. */
    private val appContext: android.content.Context
) : ViewModel() {

    val outfits: StateFlow<List<Outfit>> = repo.outfits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Один образ по id как Flow: после сохранения экран обновится сам. */
    fun outfitByIdFlow(id: Long): StateFlow<Outfit?> =
        repo.outfits.map { list -> list.firstOrNull { it.id == id } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveOutfit(
        name: String,
        description: String,
        itemIds: List<Long>,
        existingId: Long = 0,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            if (itemIds.size < 2) {
                messages.show(Messages.NEED_TWO_ITEMS)
                return@launch
            }
            repo.saveOutfit(
                name = name.ifBlank { defaultOutfitName() },
                description = description,
                itemIds = itemIds,
                existingId = existingId
            )
            messages.show(Messages.OUTFIT_SAVED)
            onDone()
        }
    }

    /** Имя образа по умолчанию: строка из ресурсов, где дата уже подставлена. */
    private fun defaultOutfitName(): String {
        val date = java.text.SimpleDateFormat("d MMMM", java.util.Locale.forLanguageTag("ru"))
            .format(java.util.Date())
        return appContext.getString(app.stylemate.R.string.outfit_default_name, date)
    }

    fun deleteOutfit(id: Long) {
        viewModelScope.launch {
            repo.deleteOutfit(id)
            messages.show(Messages.OUTFIT_DELETED)
        }
    }
}
