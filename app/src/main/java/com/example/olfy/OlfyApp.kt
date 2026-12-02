package com.example.olfy

import android.app.Application

/** Registrada no AndroidManifest (`android:name=".OlfyApp"`). Dá acesso ao contexto para o banco e a sessão. */
class OlfyApp : Application() {
    companion object {
        lateinit var instance: OlfyApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }
}
