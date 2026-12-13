package app.stylemate.presentation.stylist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.stylemate.R
import app.stylemate.ai.OutfitSuggester
import app.stylemate.ai.SuggestRequest
import app.stylemate.data.WardrobeRepository
import app.stylemate.domain.Messages
import app.stylemate.domain.Occasion
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import app.stylemate.presentation.common.MessageBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ИИ-стилист: подбор образа и сохранение комплекта.
 *
 * Экран только отправляет события (`onOccasionChange`, `onSuggestClick`)
 * и рисует [StylistUiState] — вся логика здесь.
 */
class StylistViewModel(
    private val repo: WardrobeRepository,
    private val suggester: OutfitSuggester,
    private val messages: MessageBus
) : ViewModel() {

    private val _state = MutableStateFlow(StylistUiState(isLocalEngine = suggester.isLocal))
    val state: StateFlow<StylistUiState> = _state.asStateFlow()

    // ---------- события формы ----------

    fun onOccasionChange(value: Occasion) = _state.update { it.copy(occasion = value, suggestion = null, errorRes = null) }

    fun onStyleChange(value: Style) = _state.update { it.copy(style = value, suggestion = null, errorRes = null) }

    fun onSeasonChange(value: Season) = _state.update { it.copy(season = value, suggestion = null, errorRes = null) }

    fun onNoteChange(value: String) = _state.update { it.copy(note = value) }

    // ---------- подбор ----------

    /** Новый подбор с нуля: сбрасывает номер варианта. */
    fun onSuggestClick() = requestSuggestion(reset = true)

    /** «Другой вариант»: следующий комплект по тем же условиям. */
    fun onNextVariantClick() = requestSuggestion(reset = false)

    private fun requestSuggestion(reset: Boolean) {
        val current = _state.value
        val nextAttempt = if (reset) 0 else current.attempt + 1

        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorRes = null, isSaved = false) }

            // читаем гардероб синхронно: Flow от Room может ещё не отдать значение
            val wardrobe = repo.allItemsOnce()
            val suggestion = suggester.suggest(
                SuggestRequest(current.occasion, current.style, current.note, current.season),
                wardrobe,
                nextAttempt
            )

            _state.update { state ->
                if (suggestion == null) {
                    state.copy(
                        isLoading = false,
                        attempt = nextAttempt,
                        suggestion = null,
                        errorRes = if (wardrobe.size < 2) {
                            R.string.error_need_two_items_in_wardrobe
                        } else {
                            R.string.error_not_enough_items
                        }
                    )
                } else {
                    state.copy(isLoading = false, attempt = nextAttempt, suggestion = suggestion, errorRes = null)
                }
            }
        }
    }

    /** Сохраняет подобранный комплект. Имя и описание собирает экран — там есть Context. */
    fun onSaveSuggestion(name: String, description: String) {
        val suggestion = _state.value.suggestion ?: return
        if (_state.value.isSaved) return
        viewModelScope.launch {
            try {
                repo.saveOutfit(
                    name = name.ifBlank { suggestion.slots.firstOrNull()?.item?.name.orEmpty() },
                    description = description,
                    itemIds = suggestion.slots.map { it.item.id }
                )
                messages.show(Messages.OUTFIT_SAVED)
                _state.update { it.copy(isSaved = true) }
            } catch (e: Exception) {
                messages.show(R.string.msg_save_failed)
            }
        }
    }
}
