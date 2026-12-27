package read.book.bookie

import android.app.Application
import android.util.Log
import com.russhwolf.settings.MapSettings
import read.book.bookie.mocknetwork.BookieMockEngine
import read.book.bookie.shared.di.initKoin

class BookieMockApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val engineFactory = BookieMockEngine { message -> Log.d("BookieMockHttp", message) }
        initKoin(engineFactory = engineFactory, tokenSettings = MapSettings())
    }
}
