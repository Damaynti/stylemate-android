package app.stylemate.presentation

import app.stylemate.ai.LocalRuleBasedSuggester
import app.stylemate.data.AuthRepository
import app.stylemate.data.ContextForTests
import app.stylemate.data.FakeClothingDao
import app.stylemate.data.FakeLinkDao
import app.stylemate.data.FakeOutfitDao
import app.stylemate.data.FakeUserDao
import app.stylemate.data.TEST_USER_ID
import app.stylemate.data.WardrobeRepository
import app.stylemate.presentation.auth.AuthMode
import app.stylemate.presentation.auth.AuthViewModel
import app.stylemate.presentation.common.MessageBus
import app.stylemate.presentation.outfits.OutfitViewModel
import app.stylemate.presentation.wardrobe.WardrobeViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Тесты на экранные модели (ViewModel) — то, с чем работает пользователь:
 * вход и регистрация, гардероб с фильтром и удалением, образы, стилист.
 *
 * Каждая ViewModel запускает корутины через `viewModelScope`, поэтому в тесте
 * главный диспетчер подменяется тестовым: иначе корутины выполнялись бы
 * в фоне и проверки шли бы раньше, чем придёт результат.
 *
 * Android и Room не нужны: данные лежат в хранилищах в памяти (см. FakeStores).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {

    private val users = FakeUserDao()
    private val clothing = FakeClothingDao()
    private val links = FakeLinkDao()
    private val auth = AuthRepository(users)
    private val repo = WardrobeRepository(ContextForTests, clothing, FakeOutfitDao(links), links, users, MutableStateFlow(TEST_USER_ID))
    private val messages = MessageBus()

    @Before
    fun setUp() {
        Dispatchers.setMain(kotlinx.coroutines.test.UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ---------- вход и регистрация ----------

    private fun authViewModel() = AuthViewModel(auth, messages)

    @Test
    fun `без логина и пароля войти нельзя`() {
        val vm = authViewModel()

        assertFalse("без логина и пароля войти нельзя", vm.state.value.canSubmit)

        vm.onLoginChange("sofa")
        assertFalse("без пароля войти нельзя", vm.state.value.canSubmit)

        vm.onPasswordChange("secret123")
        assertTrue("с логином и паролем можно войти", vm.state.value.canSubmit)
    }

    @Test
    fun `при регистрации нужно повторить пароль`() {
        val vm = authViewModel()
        vm.onModeChange(AuthMode.REGISTER)
        vm.onLoginChange("sofa")
        vm.onPasswordChange("secret123")

        assertFalse("без повтора пароля зарегистрироваться нельзя", vm.state.value.canSubmit)

        vm.onPasswordRepeatChange("secret123")
        assertTrue(vm.state.value.canSubmit)
    }

    @Test
    fun `при неверном пароле показывается ошибка`() = runBlocking {
        auth.register("sofa", "secret123", "secret123")
        auth.logout()
        val vm = authViewModel()
        vm.onLoginChange("sofa")
        vm.onPasswordChange("wrong123")

        vm.onSubmit()

        assertNull("при неверном пароле входа не было", vm.state.value.loggedInAs)
        assertNotNull("показана ошибка", vm.state.value.errorRes)
        assertFalse(vm.state.value.isBusy)
    }

    @Test
    fun `логин, занятый другим, зарегистрировать нельзя`() = runBlocking {
        auth.register("sofa", "secret123", "secret123")
        auth.logout() // регистрация входит автоматически — здесь проверяем только отказ
        val vm = authViewModel()
        vm.onModeChange(AuthMode.REGISTER)
        vm.onLoginChange("SOFA")
        vm.onPasswordChange("other123")
        vm.onPasswordRepeatChange("other123")

        vm.onSubmit()

        assertNull(vm.state.value.loggedInAs)
        assertNotNull("показана ошибка про занятый логин", vm.state.value.errorRes)
    }

    @Test
    fun `ошибку можно закрыть`() {
        val vm = authViewModel()
        vm.onModeChange(AuthMode.REGISTER)
        vm.onLoginChange("ab")
        vm.onPasswordChange("secret123")
        vm.onPasswordRepeatChange("secret123")
        vm.onSubmit()
        assertNotNull(vm.state.value.errorRes)

        vm.onErrorShown()

        assertNull(vm.state.value.errorRes)
    }

    @Test
    fun `после выхода форма входа пустая`() = runBlocking {
        auth.register("sofa", "secret123", "secret123")
        val vm = authViewModel()
        vm.onLoginChange("sofa")
        vm.onPasswordChange("secret123")
        vm.onSubmit()
        assertEquals("sofa", vm.state.value.loggedInAs)

        vm.onLogout()

        assertNull(vm.state.value.loggedInAs)
        assertEquals("", vm.state.value.login)
        assertEquals("", vm.state.value.password)
        assertNull("после выхода пользователя нет", auth.currentUser.value)
    }

    // ---------- гардероб ----------

    private fun item(name: String, category: app.stylemate.domain.Category) =
        app.stylemate.domain.ClothingItem(
            name = name,
            category = category,
            color = app.stylemate.domain.ClothingColor.BLACK,
            seasons = listOf(app.stylemate.domain.Season.AUTUMN),
            style = app.stylemate.domain.Style.CASUAL
        )

    @Test
    fun `фильтр по категории показывает только выбранное`() = runBlocking {
        repo.addItem(item("Футболка", app.stylemate.domain.Category.TOP))
        repo.addItem(item("Джинсы", app.stylemate.domain.Category.BOTTOM))
        repo.addItem(item("Кеды", app.stylemate.domain.Category.SHOES))
        val vm = WardrobeViewModel(repo, messages)

        vm.onCategorySelected(app.stylemate.domain.Category.SHOES.name)

        val filtered = vm.filteredItems.first { it.size == 1 }
        assertEquals(listOf("Кеды"), filtered.map { it.name })
        assertEquals(app.stylemate.domain.Category.SHOES.name, vm.categoryFilter.value)
    }

    @Test
    fun `удалённая вещь пропадает из гардероба`() = runBlocking {
        val id = repo.addItem(item("Кеды", app.stylemate.domain.Category.SHOES))
        repo.addItem(item("Футболка", app.stylemate.domain.Category.TOP))
        val vm = WardrobeViewModel(repo, messages)
        vm.filteredItems.first { it.size == 2 }
        var done = false

        vm.deleteItem(id) { done = true }

        assertTrue("действие после удаления должно выполниться", done)
        assertNull(repo.itemById(id))
        assertEquals(1, vm.filteredItems.first { it.size == 1 }.size)
    }

    // ---------- образы ----------

    @Test
    fun `образ из двух вещей сохраняется`() = runBlocking {
        val top = repo.addItem(item("Рубашка", app.stylemate.domain.Category.TOP))
        val bottom = repo.addItem(item("Брюки", app.stylemate.domain.Category.BOTTOM))
        val vm = OutfitViewModel(repo, messages, ContextForTests)
        var done = false

        vm.saveOutfit("Офис", "На работу", listOf(top, bottom)) { done = true }

        assertTrue("действие после удаления должно выполниться", done)
        val saved = repo.outfits.first()
        assertEquals(1, saved.size)
        assertEquals("Офис", saved.first().name)
        assertEquals(2, saved.first().items.size)
    }

    @Test
    fun `из одной вещи образ не сохранить`() = runBlocking {
        val top = repo.addItem(item("Рубашка", app.stylemate.domain.Category.TOP))
        val vm = OutfitViewModel(repo, messages, ContextForTests)
        var done = false

        vm.saveOutfit("Образ", "", listOf(top)) { done = true }

        assertFalse("из одной вещи образ не сохраняется", done)
        assertEquals(0, repo.outfits.first().size)
    }

    @Test
    fun `удаление образа не удаляет вещи`() = runBlocking {
        val top = repo.addItem(item("Рубашка", app.stylemate.domain.Category.TOP))
        val bottom = repo.addItem(item("Брюки", app.stylemate.domain.Category.BOTTOM))
        val vm = OutfitViewModel(repo, messages, ContextForTests)
        vm.saveOutfit("Образ", "", listOf(top, bottom))
        val outfitId = repo.outfits.first().first().id

        vm.deleteOutfit(outfitId)

        assertEquals(0, repo.outfits.first().size)
        assertEquals("вещи на месте", 2, repo.allItemsOnce().size)
    }

    @Test
    fun `сохранённый образ можно открыть`() = runBlocking {
        val top = repo.addItem(item("Рубашка", app.stylemate.domain.Category.TOP))
        val bottom = repo.addItem(item("Брюки", app.stylemate.domain.Category.BOTTOM))
        val vm = OutfitViewModel(repo, messages, ContextForTests)
        vm.saveOutfit("Образ", "", listOf(top, bottom))
        val outfitId = repo.outfits.first().first().id

        val found = vm.outfitByIdFlow(outfitId).first { it != null }

        assertNotNull(found)
        assertEquals("Образ", found!!.name)
    }

    // ---------- стилист ----------

    private fun stylistViewModel() = app.stylemate.presentation.stylist.StylistViewModel(
        repo,
        LocalRuleBasedSuggester(),
        messages
    )

    @Test
    fun `стилист подбирает комплект из гардероба`() = runBlocking {
        app.stylemate.domain.DemoData.items.forEach { repo.addItem(it) }
        val vm = stylistViewModel()

        vm.onSuggestClick()

        val suggestion = vm.state.value.suggestion
        assertNotNull("комплект подобран", suggestion)
        assertTrue("в комплекте есть вещи", suggestion!!.slots.isNotEmpty())
        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.errorRes)
    }

    @Test
    fun `на пустом гардеробе стилист показывает ошибку`() = runBlocking {
        val vm = stylistViewModel()

        vm.onSuggestClick()

        assertNull("комплекта нет", vm.state.value.suggestion)
        assertNotNull("показана ошибка", vm.state.value.errorRes)
        assertFalse(vm.state.value.isLoading)
    }
}
