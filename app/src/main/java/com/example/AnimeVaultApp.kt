package com.example

import android.app.Application
import com.example.data.local.AnimeVaultDatabase
import com.example.data.repository.VaultRepository

class AnimeVaultApp : Application() {
    val database: AnimeVaultDatabase by lazy { AnimeVaultDatabase.getInstance(this) }
    val repository: VaultRepository by lazy { VaultRepository(this, database) }
}
