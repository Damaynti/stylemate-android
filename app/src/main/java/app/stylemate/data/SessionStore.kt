package app.stylemate.data

/**
 * Где хранится «кто сейчас вошёл».
 *
 * Интерфейс крошечный, чтобы репозиторий не зависел от Android:
 * в приложении это [SharedPrefsSession], в тестах — [InMemory].
 */
interface SessionStore {

    /** Логин последнего вошедшего; null — никто не входил. */
    fun read(): String?

    fun write(login: String?)

    /** Заглушка для тестов и для случаев, когда запоминать нечего. */
    class InMemory(private var login: String? = null) : SessionStore {
        override fun read(): String? = login
        override fun write(login: String?) {
            this.login = login
        }
    }
}
