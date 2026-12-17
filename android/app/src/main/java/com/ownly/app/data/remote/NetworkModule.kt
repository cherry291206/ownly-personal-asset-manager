package com.ownly.app.data.remote

import com.google.gson.GsonBuilder
import com.ownly.app.BuildConfig
import com.ownly.app.data.local.SecureTokenStore
import com.ownly.app.data.remote.dto.ErrorDto
import com.ownly.app.data.remote.dto.RefreshRequestDto
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class DynamicBaseUrlInterceptor(
    private val tokenStore: SecureTokenStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val configuredBase = tokenStore.getServerBaseUrlBlocking().toHttpUrlOrNull()
            ?: return chain.proceed(original)

        val defaultBase = BuildConfig.DEFAULT_BASE_URL.toHttpUrlOrNull()
        val oldUrl = original.url

        // Replace scheme/host/port and base path prefix cleanly
        val relativePath = if (defaultBase != null && oldUrl.encodedPath.startsWith(defaultBase.encodedPath)) {
            oldUrl.encodedPath.removePrefix(defaultBase.encodedPath)
        } else {
            oldUrl.encodedPath.trimStart('/')
        }

        val newFullUrl = (configuredBase.toString().trimEnd('/') + "/" + relativePath.trimStart('/'))
            .let { baseWithPath ->
                val q = oldUrl.encodedQuery
                if (q != null) "$baseWithPath?$q" else baseWithPath
            }.toHttpUrlOrNull()

        return if (newFullUrl != null) {
            chain.proceed(original.newBuilder().url(newFullUrl).build())
        } else {
            chain.proceed(original)
        }
    }
}

class AuthInterceptor(
    private val tokenStore: SecureTokenStore
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val path = req.url.encodedPath
        if (path.endsWith("/auth/login") || path.endsWith("/auth/register")
            || path.endsWith("/auth/refresh") || path.endsWith("/auth/forgot-password")
            || path.endsWith("/auth/reset-password")
        ) {
            return chain.proceed(req)
        }
        val token = tokenStore.getAccessTokenBlocking()
        return if (!token.isNullOrBlank()) {
            chain.proceed(
                req.newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            )
        } else {
            chain.proceed(req)
        }
    }
}

class TokenAuthenticator(
    private val tokenStore: SecureTokenStore,
    private val refreshClientProvider: () -> OwnlyApiService
) : Authenticator {
    private val lock = Any()

    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) return null
        val path = response.request.url.encodedPath
        if (path.endsWith("/auth/refresh") || path.endsWith("/auth/login")) return null

        synchronized(lock) {
            val currentAccess = tokenStore.getAccessTokenBlocking()
            val reqAuth = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

            // If another thread already refreshed the token, retry with the newer token
            if (!currentAccess.isNullOrBlank() && currentAccess != reqAuth) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentAccess")
                    .build()
            }

            val refreshToken = tokenStore.getRefreshTokenBlocking() ?: return null
            val refreshResult = runBlocking {
                runCatching { refreshClientProvider().refresh(RefreshRequestDto(refreshToken)) }.getOrNull()
            }

            if (refreshResult != null && refreshResult.isSuccessful) {
                val body = refreshResult.body() ?: return null
                runBlocking {
                    tokenStore.saveSession(body.accessToken, body.refreshToken, body.user)
                }
                return response.request.newBuilder()
                    .header("Authorization", "Bearer ${body.accessToken}")
                    .build()
            } else {
                runBlocking { tokenStore.clearSession() }
                return null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var res: Response? = response
        var count = 1
        while (res?.priorResponse != null) {
            count++
            res = res.priorResponse
        }
        return count
    }
}

object NetworkModule {
    private val gson = GsonBuilder().create()

    fun createApiService(tokenStore: SecureTokenStore): OwnlyApiService {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
            redactHeader("Authorization")
            redactHeader("X-Reauth-Token")
        }

        val dynamicUrlInterceptor = DynamicBaseUrlInterceptor(tokenStore)

        val refreshClient = OkHttpClient.Builder()
            .addInterceptor(dynamicUrlInterceptor)
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()

        val refreshApi = Retrofit.Builder()
            .baseUrl(BuildConfig.DEFAULT_BASE_URL)
            .client(refreshClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(OwnlyApiService::class.java)

        val mainClient = OkHttpClient.Builder()
            .addInterceptor(dynamicUrlInterceptor)
            .addInterceptor(AuthInterceptor(tokenStore))
            .addInterceptor(logging)
            .authenticator(TokenAuthenticator(tokenStore) { refreshApi })
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.DEFAULT_BASE_URL)
            .client(mainClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(OwnlyApiService::class.java)
    }

    fun parseErrorMessage(errorBody: String?, fallback: String): String {
        if (errorBody.isNullOrBlank()) return fallback
        return runCatching {
            val dto = gson.fromJson(errorBody, ErrorDto::class.java)
            val fieldSummary = dto.fieldErrors?.entries?.joinToString("; ") { "${it.key}: ${it.value}" }
            when {
                !fieldSummary.isNullOrBlank() -> fieldSummary
                !dto.message.isNullOrBlank() -> dto.message
                else -> fallback
            }
        }.getOrDefault(fallback)
    }
}
