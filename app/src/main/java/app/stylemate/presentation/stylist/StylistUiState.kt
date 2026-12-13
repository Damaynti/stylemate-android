package app.stylemate.presentation.stylist

import app.stylemate.ai.Suggestion
import app.stylemate.domain.Occasion
import app.stylemate.domain.Season
import app.stylemate.domain.Style

/**
 * Состояние экрана «ИИ-стилист».
 *
 * Раньше эти поля лежали в Composable как отдельные `mutableStateOf`
 * и терялись при повороте экрана. Теперь это один неизменяемый объект,
 * который переживает пересоздание Activity, потому что живёт в ViewModel.
 */
data class StylistUiState(
    val occasion: Occasion = Occasion.EVERYDAY,
    val style: Style = Style.CASUAL,
    val season: Season = Season.ofDate(java.time.LocalDate.now()),
    val note: String = "",
    val isLoading: Boolean = false,
    /** Номер варианта: кнопка «Другой вариант» увеличивает его. */
    val attempt: Int = 0,
    val suggestion: Suggestion? = null,
    val isSaved: Boolean = false,
    /** Ошибка — ссылка на строковый ресурс: ViewModel не хранит русский текст. */
    @androidx.annotation.StringRes val errorRes: Int? = null,
    /** true, если подбор идёт правилами, а не нейросетью (для честной подписи). */
    val isLocalEngine: Boolean = true
)
