package app.stylemate.data

import android.content.Context

/**
 * Запоминает вошедшего в настройках приложения.
 *
 * Хранится только логин: пароль по-прежнему проверяется по базе,
 * поэтому «запомненный вход» не даёт доступа к чужому аккаунту.
 */
class SharedPrefsSession(context: Context) : SessionStore {

    private val prefs = context.getSharedPreferences("stylemate_session", Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_LOGIN, null)

    override fun write(login: String?) {
        prefs.edit().apply {
            if (login == null) remove(KEY_LOGIN) else putString(KEY_LOGIN, login)
        }.apply()
    }

    private companion object {
        const val KEY_LOGIN = "login"
    }
}
