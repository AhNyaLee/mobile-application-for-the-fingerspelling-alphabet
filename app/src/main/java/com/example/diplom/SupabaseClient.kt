package com.example.diplom

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import android.content.Context
import java.util.UUID

object SupabaseClient {
    private const val SUPABASE_URL = "https://ibbwoxezwmajryxklxhh.supabase.co"  // ← ВСТАВЬ СВОЙ URL
    private const val SUPABASE_ANON_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImliYndveGV6d21hanJ5eGtseGhoIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NjcyNDQxNjIsImV4cCI6MjA4MjgyMDE2Mn0.ddm7PIiOlEOKvp0jEDQIUN0e0j_2Yo0W1iZ16192XsU"       // ← ВСТАВЬ СВОЙ ANON KEY

    val client = createSupabaseClient(SUPABASE_URL, SUPABASE_ANON_KEY) {
        install(Storage)
    }

    fun getUserFolder(context: Context): String {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        var userId = prefs.getString("user_id", null)
        if (userId == null) {
            userId = UUID.randomUUID().toString().substring(0, 8)  // Короткий уникальный ID
            prefs.edit().putString("user_id", userId).apply()
        }
        return userId
    }
}