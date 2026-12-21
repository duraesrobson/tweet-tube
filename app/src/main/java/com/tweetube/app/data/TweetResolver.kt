package com.tweetube.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

/** Erro já traduzido para o usuário. */
class TweetException(message: String) : Exception(message)

class TweetResolver(private val client: OkHttpClient) {

    suspend fun resolve(rawInput: String): TweetMedia = withContext(Dispatchers.IO) {
        val parsed = TweetLinkParser.parse(rawInput)
        val tweet = when (parsed) {
            is ParsedLink.Tweet -> parsed
            is ParsedLink.Short -> {
                val finalUrl = resolveShortLink(parsed.url)
                TweetLinkParser.parse(finalUrl) as? ParsedLink.Tweet
                    ?: throw TweetException("O link encurtado não leva a um tweet.")
            }
            is ParsedLink.Other -> throw TweetException("Esse link não é de um tweet.")
        }
        fetchTweet(tweet)
    }

    private fun fetchTweet(tweet: ParsedLink.Tweet): TweetMedia {
        var fxError: Throwable? = null
        try {
            return fetchFx(tweet)
        } catch (e: TweetException) {
            fxError = e
        } catch (e: IOException) {
            fxError = e
        }

        try {
            return fetchVx(tweet)
        } catch (e: TweetException) {
            throw mapFirstError(fxError) ?: e
        } catch (e: IOException) {
            throw mapFirstError(fxError) ?: networkError(e)
        }
    }

    private fun mapFirstError(error: Throwable?): TweetException? = when (error) {
        is TweetException -> error
        is IOException -> networkError(error)
        else -> null
    }

    private fun fetchFx(tweet: ParsedLink.Tweet): TweetMedia {
        val request = Request.Builder()
            .url("https://api.fxtwitter.com/status/${tweet.statusId}")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        val (httpCode, body) = execute(request)
        return try {
            TweetJsonParser.parseFx(body)
        } catch (e: TweetApiException) {
            throw mapApiError(normalizeApiError(e, httpCode))
        }
    }

    private fun fetchVx(tweet: ParsedLink.Tweet): TweetMedia {
        val handle = tweet.screenName ?: "i"
        val request = Request.Builder()
            .url("https://api.vxtwitter.com/$handle/status/${tweet.statusId}")
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        val (httpCode, body) = execute(request)
        return try {
            TweetJsonParser.parseVx(body)
        } catch (e: TweetApiException) {
            throw mapApiError(normalizeApiError(e, httpCode))
        }
    }

    private fun normalizeApiError(error: TweetApiException, httpCode: Int): TweetApiException {
        if (error.apiMessage == TweetJsonParser.MSG_INVALID_JSON) {
            return TweetApiException(httpCode, "HTTP_$httpCode")
        }
        return error
    }

    private fun execute(request: Request): Pair<Int, String> {
        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            return response.code to body
        }
    }

    private fun resolveShortLink(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        return try {
            client.newCall(request).execute().use { response -> response.request.url.toString() }
        } catch (e: IOException) {
            throw networkError(e)
        }
    }

    private fun mapApiError(error: TweetApiException): TweetException {
        val message = error.apiMessage.uppercase()
        val text = when {
            error.code == TweetJsonParser.CODE_NO_VIDEO || message == "NO_VIDEO" ->
                "Este tweet não tem vídeo."
            error.code == 401 || error.code == 403 || LOGIN_MARKERS.any { message.contains(it) } ->
                "Este tweet não está disponível sem login (conta protegida, suspensa ou conteúdo sensível)."
            error.code == 404 || NOT_FOUND_MARKERS.any { message.contains(it) } ->
                "Tweet não encontrado. Pode ter sido apagado ou a conta é protegida."
            else ->
                "Não foi possível carregar o tweet agora (código ${error.code})."
        }
        return TweetException(text)
    }

    private fun networkError(error: IOException): TweetException = when (error) {
        is UnknownHostException, is ConnectException -> TweetException("Sem conexão com a internet.")
        is SocketTimeoutException -> TweetException("A conexão demorou demais. Tente de novo.")
        else -> TweetException("Falha de rede ao consultar o tweet. Tente de novo.")
    }

    companion object {
        const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) tweet-tube/1.0"

        private val LOGIN_MARKERS = listOf("PRIVATE", "LOGIN", "NSFW", "SENSITIVE", "SUSPENDED", "AGE_RESTRICTED", "AUTH")
        private val NOT_FOUND_MARKERS = listOf("NOT_FOUND", "DELETED", "TOMBSTONE", "NOT FOUND")

        fun createDefaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()
    }
}
