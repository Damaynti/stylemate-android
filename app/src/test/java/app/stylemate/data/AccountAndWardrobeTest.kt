package app.stylemate.data

import app.stylemate.domain.Category
import app.stylemate.domain.ClothingColor
import app.stylemate.domain.ClothingItem
import app.stylemate.domain.Season
import app.stylemate.domain.Style
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Проверка данных без Android: вход, регистрация, добавление вещей и образов.
 *
 * Room здесь не запускается — вместо DAO подставлены списки в памяти
 * ([FakeClothingDao], [FakeOutfitDao], [FakeUserDao]). Проверяется то,
 * что действительно можно сломать кодом: правила входа, сохранение и удаление
 * вещей, сборка образа из связей.
 */
class AccountAndWardrobeTest {

    private val users = FakeUserDao()
    private val auth = AuthRepository(users)

    // ---------- регистрация и вход ----------

    @Test
    fun `логин не зависит от регистра и пробелов`() = runBlocking {
        auth.register("Sofa", "secret123", "secret123")
        auth.logout()

        val result = auth.login("  SOFA  ", "secret123")

        assertTrue("ожидался успех, получено: $result", result is AuthResult.Success)
        assertEquals("Sofa".lowercase(), (result as AuthResult.Success).login)
    }

    @Test
    fun `логин, занятый другим, зарегистрировать нельзя`() = runBlocking {
        auth.register("sofa", "secret123", "secret123")

        val second = auth.register("SOFA", "other123", "other123")

        assertEquals(AuthResult.LoginTaken, second)
    }

    @Test
    fun `неверный пароль и несуществующий логин различаются`() = runBlocking {
        auth.register("sofa", "secret123", "secret123")
        auth.logout()

        assertEquals(AuthResult.WrongPassword, auth.login("sofa", "wrong123"))
        assertEquals(AuthResult.UserNotFound, auth.login("nobody", "secret123"))
        assertNull("после неудачного входа никто не вошёл", auth.currentUser.value)
    }

    @Test
    fun `пустые и короткие данные не принимаются`() = runBlocking {
        assertEquals(AuthResult.EmptyLogin, auth.register("   ", "secret123", "secret123"))
        assertEquals(AuthResult.EmptyPassword, auth.register("sofa", "", ""))
        assertEquals(AuthResult.LoginTooShort, auth.register("ab", "secret123", "secret123"))
        assertEquals(AuthResult.LoginHasSpaces, auth.register("so fa", "secret123", "secret123"))
        assertEquals(AuthResult.PasswordTooShort, auth.register("sofa", "123", "123"))
        assertEquals(AuthResult.PasswordMismatch, auth.register("sofa", "secret123", "secret124"))
        assertEquals("ни одна неудачная попытка не создаёт пользователя", 0, users.count())
    }

    // ---------- вещи и образы ----------

    private fun item(name: String, category: Category) =
        ClothingItem(
            name = name,
            category = category,
            color = ClothingColor.BLACK,
            seasons = listOf(Season.AUTUMN),
            style = Style.CASUAL
        )

    @Test
    fun `новая вещь появляется в гардеробе`() = runBlocking {
        val dao = FakeClothingDao()
        val repo = WardrobeRepository(ContextForTests, dao, FakeOutfitDao(), FakeLinkDao(), FakeUserDao(), MutableStateFlow(TEST_USER_ID))

        val id = repo.addItem(item("Чёрная футболка", Category.TOP))

        val stored = repo.itemById(id)
        assertNotNull("вещь не сохранилась", stored)
        assertEquals("Чёрная футболка", stored!!.name)
        assertEquals(Category.TOP, stored.category)
        assertEquals("вещь должна быть видна в списке гардероба", 1, repo.allItemsOnce().size)
    }

    @Test
    fun `повторное сохранение образа заменяет его вещи`() = runBlocking {
        val repo = WardrobeRepository(ContextForTests, FakeClothingDao(), FakeOutfitDao(), FakeLinkDao(), FakeUserDao(), MutableStateFlow(TEST_USER_ID))
        val top = repo.addItem(item("Рубашка", Category.TOP))
        val bottom = repo.addItem(item("Брюки", Category.BOTTOM))
        val dress = repo.addItem(item("Платье", Category.TOP))

        val id = repo.saveOutfit("Образ", "", listOf(top, bottom))
        repo.saveOutfit("Образ 2", "", listOf(dress, bottom), existingId = id)

        val outfit = repo.outfitById(id)!!
        assertEquals("Образ 2", outfit.name)
        assertEquals(2, outfit.items.size)
        assertTrue(
            "старая вещь осталась в образе: ${outfit.items.map { it.name }}",
            outfit.items.none { it.name == "Рубашка" }
        )
    }

    @Test
    fun `удаление образа не удаляет вещи`() = runBlocking {
        val repo = WardrobeRepository(ContextForTests, FakeClothingDao(), FakeOutfitDao(), FakeLinkDao(), FakeUserDao(), MutableStateFlow(TEST_USER_ID))
        val top = repo.addItem(item("Рубашка", Category.TOP))
        val bottom = repo.addItem(item("Брюки", Category.BOTTOM))
        val id = repo.saveOutfit("Образ", "", listOf(top, bottom))

        repo.deleteOutfit(id)

        assertNull(repo.outfitById(id))
        assertEquals("вещи должны остаться в гардеробе", 2, repo.allItemsOnce().size)
    }
}
