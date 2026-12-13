package app.stylemate

import android.app.Application
import app.stylemate.core.di.AppContainer
import app.stylemate.data.SharedPrefsSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Точка входа приложения: создание DI-контейнера, наполнение демо-данных
 * и восстановление входа, если приложение закрывали, не выходя из аккаунта.
 */
class StyleMateApp : Application() {

    lateinit var container: AppContainer
        private set

    /** Настройки «кто вошёл» — контейнеру нужны на этапе создания. */
    val sharedSession: SharedPrefsSession by lazy { SharedPrefsSession(this) }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.seedIfEmpty()
        // Гардероб наполняется в фоне, поэтому вход восстанавливаем после него,
        // иначе экран успел бы показать форму гостя.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            container.authRepository.restoreSession()
        }
    }
}
