package cn.konghaomin.neorss.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : Exception(message)

class NeoRssApi(private val session: SessionStore) {
    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
        isLenient = true
    }

    private val strictJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
        isLenient = true
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    suspend fun <T> get(
        baseUrl: String,
        path: String,
        deserializer: DeserializationStrategy<T>,
    ): T = withContext(Dispatchers.IO) {
        val body = execute(baseUrl, "GET", path, token = session.token, body = null)
        json.decodeFromString(deserializer, body)
    }

    suspend fun <T> getWithToken(
        path: String,
        deserializer: DeserializationStrategy<T>,
    ): T = get(session.baseUrl, path, deserializer)

    suspend fun <T> post(
        baseUrl: String,
        path: String,
        token: String?,
        payload: String?,
        deserializer: DeserializationStrategy<T>,
    ): T = withContext(Dispatchers.IO) {
        val body = execute(baseUrl, "POST", path, token = token, body = payload)
        json.decodeFromString(deserializer, body)
    }

    suspend fun <T> postWithToken(
        path: String,
        payload: String?,
        deserializer: DeserializationStrategy<T>,
    ): T = post(session.baseUrl, path, session.token, payload, deserializer)

    suspend fun <Req, Res> postWithToken(
        path: String,
        serializer: SerializationStrategy<Req>,
        value: Req,
        deserializer: DeserializationStrategy<Res>,
        strict: Boolean = false,
    ): Res {
        val body = encode(serializer, value, strict)
        return postWithToken(path, body, deserializer)
    }

    suspend fun <Req, Res> patchWithToken(
        path: String,
        serializer: SerializationStrategy<Req>,
        value: Req,
        deserializer: DeserializationStrategy<Res>,
    ): Res {
        val body = withContext(Dispatchers.IO) {
            execute(session.baseUrl, "PATCH", path, token = session.token, body = encode(serializer, value, false))
        }
        return json.decodeFromString(deserializer, body)
    }

    suspend fun <Req, Res> putWithToken(
        path: String,
        serializer: SerializationStrategy<Req>,
        value: Req,
        deserializer: DeserializationStrategy<Res>,
        strict: Boolean = false,
    ): Res {
        val body = withContext(Dispatchers.IO) {
            execute(session.baseUrl, "PUT", path, token = session.token, body = encode(serializer, value, strict))
        }
        return json.decodeFromString(deserializer, body)
    }

    suspend fun deleteWithToken(path: String) {
        withContext(Dispatchers.IO) {
            execute(session.baseUrl, "DELETE", path, token = session.token, body = null)
        }
    }

    suspend fun postNoContent(path: String, payload: String? = null) {
        withContext(Dispatchers.IO) {
            execute(session.baseUrl, "POST", path, token = session.token, body = payload)
        }
    }

    private fun <T> encode(serializer: SerializationStrategy<T>, value: T, strict: Boolean): String =
        (if (strict) strictJson else json).encodeToString(serializer, value)

    private fun execute(baseUrl: String, method: String, path: String, token: String?, body: String?): String {
        val url = baseUrl.trimEnd('/') + path
        val builder = Request.Builder().url(url)
        if (!token.isNullOrEmpty()) {
            builder.header("Authorization", "Bearer $token")
        }
        builder.header("Accept", "application/json")
        when (method) {
            "GET" -> builder.get()
            "POST" -> builder.post((body ?: "").toRequestBody(jsonMedia))
            "PUT" -> builder.put((body ?: "").toRequestBody(jsonMedia))
            "PATCH" -> builder.patch((body ?: "").toRequestBody(jsonMedia))
            "DELETE" -> builder.delete()
            else -> throw IllegalArgumentException("unsupported method: $method")
        }
        val response = try {
            client.newCall(builder.build()).execute()
        } catch (e: IOException) {
            throw ApiException(0, "无法连接服务器：${e.message ?: "网络错误"}")
        }
        response.use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                val message = try {
                    json.decodeFromString(ErrorResponse.serializer(), text).error
                } catch (_: Exception) {
                    null
                } ?: when (resp.code) {
                    401 -> "登录已过期或凭据无效，请重新登录"
                    403 -> "没有权限执行该操作"
                    404 -> "请求的资源不存在"
                    409 -> "资源已存在"
                    429 -> "请求过于频繁，请稍后再试"
                    else -> "服务器错误 (${resp.code})"
                }
                throw ApiException(resp.code, message)
            }
            return text
        }
    }
}
