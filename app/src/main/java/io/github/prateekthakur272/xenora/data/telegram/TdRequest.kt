package io.github.prateekthakur272.xenora.data.telegram

import io.github.prateekthakur272.xenora.domain.model.AppException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import org.drinkless.tdlib.TdApi

class TdException(val code: Int, message: String) : AppException(message)

/** Sends [function] to TDLib and suspends for the typed result; throws [TdException] on a TDLib error. */
@Suppress("UNCHECKED_CAST")
suspend fun <T : TdApi.Object> TelegramClient.request(function: TdApi.Function<T>): T =
    suspendCancellableCoroutine { cont ->
        send(function) { result ->
            if (result is TdApi.Error) cont.resumeWithException(TdException(result.code, result.message))
            else cont.resume(result as T)
        }
    }
