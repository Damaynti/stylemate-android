package app.stylemate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import app.stylemate.navigation.StyleMateNavHost
import app.stylemate.presentation.auth.AuthViewModel
import app.stylemate.presentation.clothing.AddItemViewModel
import app.stylemate.presentation.common.AppViewModelFactory
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.stylist.StylistViewModel
import app.stylemate.presentation.theme.StyleMateTheme
import app.stylemate.presentation.wardrobe.WardrobeViewModel

/**
 * Единственная Activity.
 *
 * ViewModel создаются фабрикой [AppViewModelFactory]: зависимости приходят
 * из DI-контейнера, а не из `app as StyleMateApp` внутри ViewModel.
 * ViewModel на Activity-уровне одни на приложение — это осознанно:
 * гардероб и образы нужны на нескольких экранах, а источник правды один (Room).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StyleMateTheme {
                val factory = AppViewModelFactory.Factory
                val authVm: AuthViewModel = viewModel(factory = factory)
                val wardrobeVm: WardrobeViewModel = viewModel(factory = factory)
                val outfitVm: OutfitViewModel = viewModel(factory = factory)
                val stylistVm: StylistViewModel = viewModel(factory = factory)
                val addItemVm: AddItemViewModel = viewModel(factory = factory)

                StyleMateNavHost(
                    authVm = authVm,
                    wardrobeVm = wardrobeVm,
                    outfitVm = outfitVm,
                    stylistVm = stylistVm,
                    addItemVm = addItemVm
                )
            }
        }
    }
}
