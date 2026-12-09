package com.example.data.remote

import com.example.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.serialization.json.Json

object SupabaseConfig {
  val url: String =
    BuildConfig.NEXT_PUBLIC_SUPABASE_URL.trim().takeIf {
      it.startsWith("https://") && !it.contains("your-project-ref", ignoreCase = true)
    } ?: BuildConfig.SUPABASE_URL.trim()

  val anonKey: String =
    BuildConfig.NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY.trim().takeIf {
      it.isNotBlank() && !it.startsWith("YOUR_", ignoreCase = true)
    } ?: BuildConfig.SUPABASE_ANON_KEY.trim()

  val isConfigured: Boolean
    get() =
      url.startsWith("https://") &&
        !url.contains("your-project-ref", ignoreCase = true) &&
        anonKey.isNotBlank() &&
        !anonKey.startsWith("YOUR_", ignoreCase = true)
}

object SupabaseClientProvider {
  val json: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
    coerceInputValues = true
  }

  val client: SupabaseClient by lazy {
    val safeUrl =
      if (SupabaseConfig.isConfigured) SupabaseConfig.url else "https://placeholder.supabase.co"
    val safeKey =
      if (SupabaseConfig.isConfigured) SupabaseConfig.anonKey else "placeholder-anon-key"

    createSupabaseClient(supabaseUrl = safeUrl, supabaseKey = safeKey) {
      httpEngine = OkHttp.create()
      install(Auth)
      install(Postgrest)
      install(Storage)
      install(Realtime)
    }
  }
}
