package com.esik.app.data.remote

import com.esik.app.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseClientProvider {
    val client by lazy {
        require(BuildConfig.SUPABASE_URL.isNotBlank()) { "Supabase URL yapılandırılmamış." }
        require(BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()) { "Supabase publishable key yapılandırılmamış." }
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            install(Auth)
            install(Postgrest)
            install(Functions)
        }
    }
}