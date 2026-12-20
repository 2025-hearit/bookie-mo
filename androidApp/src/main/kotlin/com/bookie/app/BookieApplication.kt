package com.bookie.app

import android.app.Application
import com.bookie.app.di.initKoin

class BookieApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
