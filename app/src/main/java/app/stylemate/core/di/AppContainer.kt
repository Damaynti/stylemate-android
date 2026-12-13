package app.stylemate.core.di

import android.app.Application
import app.stylemate.ai.ClothingRecognizer
import app.stylemate.ai.LocalHeuristicRecognizer
import app.stylemate.ai.LocalRuleBasedSuggester
import app.stylemate.ai.OutfitSuggester
import app.stylemate.data.AuthRepository
import app.stylemate.data.WardrobeRepository
import app.stylemate.data.local.StyleMateDatabase
import app.stylemate.presentation.common.MessageBus
import app.stylemate.util.ImageAverager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Ручной DI-контейнер приложения.
 *
 * Раньше зависимости лежали прямо в `StyleMateApp`, а ViewModel кастовала
 * `app as StyleMateApp` — это была зависимость presentation от класса приложения.
 * Теперь все зависимости собираются здесь и передаются в ViewModel через фабрику
 * (`AppViewModelFactory.kt`), поэтому ViewModel можно создать в тесте без Android.
 *
 * Если понадобится Hilt — этот класс заменяется модулями, интерфейсы не меняются.
 */
class AppContainer(private val app: Application) {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Одно место для снекбаров: сообщения не привязаны к конкретной ViewModel. */
    val messageBus: MessageBus = MessageBus()

    val repository: WardrobeRepository = WardrobeRepository(app)

    /** Локальные аккаунты: вход, регистрация, проверка занятости логина. */
    val authRepository: AuthRepository = AuthRepository(StyleMateDatabase.get(app).userDao())

    /**
     * Подбор образов: локальные правила. Чтобы подключить модель — заменить
     * на `RemoteAiSuggester(...)`, ViewModel и экраны не меняются.
     */
    val suggester: OutfitSuggester = LocalRuleBasedSuggester()

    val recognizer: ClothingRecognizer = LocalHeuristicRecognizer { uri -> ImageAverager.averageColor(app, uri) }

    /** Демо-данные при первом запуске: приложение не открывается пустым. */
    fun seedIfEmpty() {
        appScope.launch { repository.seedIfEmpty() }
    }
}
