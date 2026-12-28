package read.book.bookie

import android.app.Application
import android.content.pm.ApplicationInfo
import read.book.bookie.shared.di.initKoin

class BookieApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(
            context = this,
            debuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0,
        )
    }
}
