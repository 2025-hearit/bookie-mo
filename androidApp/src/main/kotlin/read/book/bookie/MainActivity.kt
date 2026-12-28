package read.book.bookie

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import read.book.bookie.shared.BookieAndroidApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            BookieAndroidApp(
                activity = this,
                googleWebClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
                useMockGoogleSignIn = BuildConfig.BUILD_TYPE == "mock",
            ) { enabled, onBack ->
                BackHandler(enabled = enabled, onBack = onBack)
            }
        }
    }
}
