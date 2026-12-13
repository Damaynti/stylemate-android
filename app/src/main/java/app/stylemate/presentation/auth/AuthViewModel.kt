package app.stylemate.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.stylemate.R
import app.stylemate.data.AuthRepository
import app.stylemate.data.AuthResult
import app.stylemate.presentation.common.MessageBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Какая форма открыта. */
enum class AuthMode { LOGIN, REGISTER }

/**
 * Состояние экрана входа и регистрации.
 *
 * Пароли хранятся здесь только пока открыт экран и никогда не пишутся в базу
 * открытым текстом — это делает [AuthRepository].
 */
data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val login: String = "",
    val password: String = "",
    val passwordRepeat: String = "",
    val isBusy: Boolean = false,
    val hasUsers: Boolean = false,
    /** Сообщение об ошибке — ссылка на строку, текст собирает UI. */
    val errorRes: Int? = null,
    /** Успешный вход: экран сам уйдёт из стека. */
    val loggedInAs: String? = null
) {
    val canSubmit: Boolean
        get() = !isBusy && login.isNotBlank() && password.isNotEmpty() &&
            (mode == AuthMode.LOGIN || passwordRepeat.isNotEmpty())
}

/**
 * Вход и регистрация.
 *
 * Проверка «логин не повторяется» живёт в репозитории (запрос к таблице `users`),
 * а не в экране: экран только рисует состояние и отправляет события.
 */
class AuthViewModel(
    private val auth: AuthRepository,
    private val messages: MessageBus
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            // Если вход был сохранён, приложение открывается сразу в аккаунте.
            val restored = auth.restoreSession()
            _state.update {
                it.copy(
                    hasUsers = auth.hasUsers(),
                    loggedInAs = restored?.login ?: it.loggedInAs
                )
            }
        }
    }

    fun onModeChange(mode: AuthMode) = _state.update {
        it.copy(mode = mode, errorRes = null, passwordRepeat = "")
    }

    fun onLoginChange(value: String) = _state.update {
        // пробелы по краям и регистр не важны — показываем как есть, нормализует репозиторий
        it.copy(login = value, errorRes = null)
    }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, errorRes = null) }

    fun onPasswordRepeatChange(value: String) =
        _state.update { it.copy(passwordRepeat = value, errorRes = null) }

    fun onSubmit() {
        val s = _state.value
        if (!s.canSubmit) return
        _state.update { it.copy(isBusy = true, errorRes = null) }
        viewModelScope.launch {
            val result = if (s.mode == AuthMode.REGISTER) {
                auth.register(s.login, s.password, s.passwordRepeat)
            } else {
                auth.login(s.login, s.password)
            }
            _state.update { state ->
                when (result) {
                    is AuthResult.Success -> {
                        messages.show(R.string.msg_logged_in, result.login)
                        // после успешной регистрации пользователей точно больше нет смысла
                        // показывать подсказку «первый запуск»
                        state.copy(
                            isBusy = false,
                            loggedInAs = result.login,
                            password = "",
                            passwordRepeat = "",
                            hasUsers = true
                        )
                    }
                    else -> state.copy(isBusy = false, errorRes = errorResFor(result))
                }
            }
        }
    }

    /** Выход: пользователь возвращается на экран входа. */
    fun onLogout() {
        auth.logout()
        messages.show(R.string.msg_logged_out)
        _state.value = AuthUiState(hasUsers = _state.value.hasUsers)
    }

    /** Ошибка показана — убираем, чтобы не повторялась. */
    fun onErrorShown() = _state.update { it.copy(errorRes = null) }

    /** Переводит результат репозитория в строку интерфейса. */
    private fun errorResFor(result: AuthResult): Int = when (result) {
        AuthResult.EmptyLogin -> R.string.auth_error_empty_login
        AuthResult.EmptyPassword -> R.string.auth_error_empty_password
        AuthResult.LoginTooShort -> R.string.auth_error_login_short
        AuthResult.LoginTooLong -> R.string.auth_error_login_long
        AuthResult.LoginHasSpaces -> R.string.auth_error_login_spaces
        AuthResult.PasswordTooShort -> R.string.auth_error_password_short
        AuthResult.PasswordMismatch -> R.string.auth_error_password_mismatch
        AuthResult.LoginTaken -> R.string.auth_error_login_taken
        AuthResult.UserNotFound -> R.string.auth_error_user_not_found
        AuthResult.WrongPassword -> R.string.auth_error_wrong_password
        // Сюда попадают только неуспешные результаты, включая StorageError.
        else -> R.string.auth_error_unknown
    }
}
