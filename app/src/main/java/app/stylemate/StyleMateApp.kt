package app.stylemate

import android.app.Application
import app.stylemate.core.di.AppContainer

/**
 * Точка входа приложения: только создание DI-контейнера.
 * Сами зависимости лежат в [AppContainer].
 */
class StyleMateApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.seedIfEmpty()
    }
}
