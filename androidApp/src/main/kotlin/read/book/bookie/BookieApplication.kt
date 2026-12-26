package read.book.bookie

import android.app.Application
import android.content.pm.ApplicationInfo
import read.book.bookie.shared.di.initKoin
import read.book.bookie.shared.di.initKoinWithMockNetwork

class BookieApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.BUILD_TYPE == "mock") {
            initKoinWithMockNetwork()
        } else {
            initKoin(debuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
        }
    }
}
