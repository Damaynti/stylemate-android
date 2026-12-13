package app.stylemate.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import app.stylemate.presentation.auth.AuthViewModel
import app.stylemate.presentation.clothing.AddItemViewModel
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.stylist.StylistViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel

/**
 * Фабрика ViewModel: единственное место, где создаются ViewModel с зависимостями.
 *
 * Заменяет `app as StyleMateApp` из самой ViewModel: теперь presentation
 * не знает про класс приложения, а ViewModel можно создать в тесте,
 * передав фейковые репозиторий и движок подбора.
 */
object AppViewModelFactory {

    val Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val app = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                ?: error("ViewModel created without Application")
            val container = (app as app.stylemate.StyleMateApp).container

            return when {
                modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                    AuthViewModel(container.authRepository, container.messageBus) as T

                modelClass.isAssignableFrom(WardrobeViewModel::class.java) ->
                    WardrobeViewModel(container.repository, container.messageBus) as T

                modelClass.isAssignableFrom(OutfitViewModel::class.java) ->
                    OutfitViewModel(container.repository, container.messageBus, app) as T

                modelClass.isAssignableFrom(AddItemViewModel::class.java) ->
                    AddItemViewModel(
                        repo = container.repository,
                        recognizer = container.recognizer,
                        messages = container.messageBus,
                        app = app
                    ) as T

                modelClass.isAssignableFrom(StylistViewModel::class.java) ->
                    StylistViewModel(
                        repo = container.repository,
                        suggester = container.suggester,
                        messages = container.messageBus
                    ) as T

                else -> throw IllegalArgumentException("Unknown ViewModel: ${modelClass.name}")
            }
        }
    }
}
