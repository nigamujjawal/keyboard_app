package com.uj.desh

import android.app.Application
import com.uj.desh.keyboard.SuggestionEngine

class App : Application() {

    override fun onCreate() {

        super.onCreate()

        SuggestionEngine.init(
            this
        )
    }
}
