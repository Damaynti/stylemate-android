package app.stylemate.data

import app.stylemate.data.local.StyleMateDatabase
import app.stylemate.data.local.UserDao
import app.stylemate.data.local.UserEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Результат попытки входа или регистрации.
 *
 * Текстов здесь нет — только ссылки на строковые ресурсы, как и во всём проекте:
 * текст подставляет UI, поэтому репозиторий не знает языка интерфейса.
 */
sealed interface AuthResult {
    data class Success(val userId: Long, val login: String) : AuthResult
    data object EmptyLogin : AuthResult
    data object EmptyPassword : AuthResult
    data object LoginTooShort : AuthResult
    data object LoginTooLong : AuthResult
    data object LoginHasSpaces : AuthResult
    data object PasswordTooShort : AuthResult
    data object PasswordMismatch : AuthResult
    data object LoginTaken : AuthResult
    data object UserNotFound : AuthResult
    data object WrongPassword : AuthResult
    /** Непредвиденная ошибка хранилища (не путаем её с неверным логином). */
    data object StorageError : AuthResult
}

/**
 * Локальная авторизация: пользователи хранятся в той же базе Room.
 *
 * Пароль никогда не сохраняется открытым текстом: в базе лежат соль
 * (случайные 16 байт) и хеш SHA-256 от «соль + пароль».
 * Сервер для MVP не нужен, поэтому «проверка, что логин не повторяется»
 * делается запросом к таблице `users` плюс уникальным индексом в самой базе.
 */
class AuthRepository(
    /** Хранилище можно подменить в тесте: тогда ни Android, ни Room не нужны. */
    private val userDao: UserDao,
    /**
     * Где запомнить, кто вошёл: приложение открывается уже в аккаунте,
     * а не каждый раз с формы входа. В тестах это подменяется заглушкой.
     */
    private val session: SessionStore = SessionStore.InMemory()
) {

    /** Кто сейчас вошёл; null — гость (приложение показывает экран входа). */
    private val _currentUser = MutableStateFlow<AuthResult.Success?>(null)
    val currentUser: StateFlow<AuthResult.Success?> = _currentUser.asStateFlow()

    val isLoggedIn: Boolean get() = _currentUser.value != null

    /** Есть ли уже зарегистрированные пользователи — нужно для подсказки на экране входа. */
    suspend fun hasUsers(): Boolean = userDao.count() > 0

    /** Регистрация. Логин нормализуется: без пробелов по краям, в нижнем регистре. */
    suspend fun register(rawLogin: String, password: String, passwordRepeat: String): AuthResult {
        val login = normalizeLogin(rawLogin)
        validate(login, password)?.let { return it }
        if (password != passwordRepeat) return AuthResult.PasswordMismatch
        if (userDao.countByLogin(login) > 0) return AuthResult.LoginTaken

        val salt = randomSalt()
        val entity = UserEntity(
            login = login,
            passwordHash = hash(password, salt),
            salt = salt,
            createdAt = System.currentTimeMillis()
        )
        return try {
            val id = userDao.insert(entity)
            AuthResult.Success(id, login).also { remember(it) }
        } catch (e: Exception) {
            // На случай гонки: уникальный индекс не даст записать второй такой логин.
            // Любую другую ошибку хранилища не выдаём за «пустой логин».
            if (userDao.countByLogin(login) > 0) AuthResult.LoginTaken else AuthResult.StorageError
        }
    }

    /** Вход по логину и паролю. */
    suspend fun login(rawLogin: String, password: String): AuthResult {
        val login = normalizeLogin(rawLogin)
        validate(login, password)?.let { return it }
        val user = userDao.byLogin(login) ?: return AuthResult.UserNotFound
        if (hash(password, user.salt) != user.passwordHash) return AuthResult.WrongPassword
        return AuthResult.Success(user.id, user.login).also { remember(it) }
    }

    /** Выход: данные гардероба остаются в базе, гость просто не имеет к ним доступа из UI. */
    fun logout() {
        _currentUser.value = null
        session.write(null)
    }

    /**
     * Возвращает вход, который был до закрытия приложения.
     *
     * Пароль не спрашиваем: логин запомнен на этом устройстве, а данные
     * показываются только его владельцу.
     */
    suspend fun restoreSession(): AuthResult.Success? {
        val login = session.read() ?: return null
        val user = userDao.byLogin(login) ?: run {
            session.write(null)
            return null
        }
        return AuthResult.Success(user.id, user.login).also { _currentUser.value = it }
    }

    /** Запомнить вошедшего: и в памяти, и на устройстве. */
    private fun remember(success: AuthResult.Success) {
        _currentUser.value = success
        session.write(success.login)
    }

    /** Нормализация логина — единственное место, где решается, что считать одинаковыми логинами. */
    fun normalizeLogin(raw: String): String = raw.trim().lowercase()

    /** Проверка формата. Возвращает ошибку или null, если всё в порядке. */
    private fun validate(login: String, password: String): AuthResult? = when {
        login.isEmpty() -> AuthResult.EmptyLogin
        password.isEmpty() -> AuthResult.EmptyPassword
        login.length < MIN_LOGIN -> AuthResult.LoginTooShort
        login.length > MAX_LOGIN -> AuthResult.LoginTooLong
        login.any { it.isWhitespace() } -> AuthResult.LoginHasSpaces
        password.length < MIN_PASSWORD -> AuthResult.PasswordTooShort
        else -> null
    }

    private fun randomSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun hash(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest((salt + password).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MIN_LOGIN = 3
        const val MAX_LOGIN = 20
        const val MIN_PASSWORD = 6
    }
}
