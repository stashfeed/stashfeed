package gomeng.dev.stashplayer.core.network

import okhttp3.OkHttpClient

/**
 * The one HTTP client of the app. Every Stash, review and update call shares its connection pool and threads,
 * so repeated requests reuse open connections instead of connecting again. Clients that need other timeouts or
 * redirect rules derive from it with [OkHttpClient.newBuilder], which keeps the shared pool.
 */
object StashHttp {
    val shared: OkHttpClient by lazy { OkHttpClient() }
}
