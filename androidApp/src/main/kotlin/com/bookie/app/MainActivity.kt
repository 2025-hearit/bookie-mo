package com.bookie.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bookie.app.di.createAndroidAppAuth
import com.bookie.app.di.createAndroidAppBilling

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val auth =
            createAndroidAppAuth(
                activity = this,
                googleServerClientId = BuildConfig.GOOGLE_SERVER_CLIENT_ID,
                devLoginEnabled = BuildConfig.DEBUG,
            )
        val billing = createAndroidAppBilling(this)
        setContent {
            BookieApp(auth, billing) { enabled, onBack ->
                BackHandler(enabled = enabled, onBack = onBack)
            }
        }
    }
}
