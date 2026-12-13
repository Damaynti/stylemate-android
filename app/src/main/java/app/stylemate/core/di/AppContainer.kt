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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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

    /** Локальные аккаунты: вход, регистрация, проверка занятости логина. */
    val authRepository: AuthRepository = AuthRepository(
        userDao = StyleMateDatabase.get(app).userDao(),
        session = (app as app.stylemate.StyleMateApp).sharedSession
    )

    /**
     * Кто сейчас вошёл, в виде потока с текущим значением.
     *
     * `stateIn` важен: к моменту создания гардероба значение уже известно,
     * поэтому запрос к базе не уходит с `userId = 0` и списки не пустеют.
     */
    private val currentOwner: StateFlow<Long> = authRepository.currentUser
        .map { it?.userId ?: 0L }
        .stateIn(appScope, SharingStarted.Eagerly, authRepository.currentUser.value?.userId ?: 0L)


    /**
     * Гардероб и образы текущего аккаунта.
     *
     * Владелец берётся из [AuthRepository] в момент запроса, поэтому после
     * входа другого пользователя экраны сразу показывают его данные,
     * а у нового аккаунта гардероб пустой.
     */
    val repository: WardrobeRepository = WardrobeRepository(
        context = app,
        owner = currentOwner
    )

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
