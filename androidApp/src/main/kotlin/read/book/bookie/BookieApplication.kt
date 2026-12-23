package read.book.bookie

import android.app.Application
import read.book.bookie.shared.di.initKoin

class BookieApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin()
    }
}
