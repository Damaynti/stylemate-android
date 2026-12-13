package app.stylemate.presentation.common

import android.content.Context
import androidx.annotation.StringRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Очередь сообщений для снекбара (успех, ошибки, подсказки).
 *
 * Сообщение — это событие, а не состояние: его нужно показать один раз.
 * Поэтому здесь [Channel], а не `StateFlow`: два быстрых сообщения не
 * перетирают друг друга, и одинаковые подряд тоже не теряются.
 *
 * Текст не хранится строкой, а передаётся ссылкой на ресурс ([StringRes]).
 * Причина: ViewModel не имеет доступа к Context и не должна хранить русский
 * текст в коде — перевод живёт в `res/values/strings.xml`.
 * Собирает строку уже UI: `context.getString(id)`.
 */
class MessageBus {

    /** Одноразовое сообщение: идентификатор строки плюс аргументы для форматирования. */
    data class Message(@StringRes val resId: Int, val args: List<Any> = emptyList())

    private val channel = Channel<Message>(Channel.BUFFERED)

    /** Поток событий: каждый элемент доставляется ровно один раз. */
    val messages: Flow<Message> = channel.receiveAsFlow()

    fun show(@StringRes resId: Int, vararg args: Any) {
        channel.trySend(Message(resId, args.toList()))
    }
}

/**
 * Доступ к общему [MessageBus] из любого Composable/экрана.
 * Один экземпляр живёт в [app.stylemate.core.di.AppContainer].
 */
fun Context.messageBus(): MessageBus =
    (applicationContext as app.stylemate.StyleMateApp).container.messageBus
