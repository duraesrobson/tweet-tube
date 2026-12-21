package com.tweetube.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.tweetube.app.share.ShareIntake
import com.tweetube.app.ui.HomeScreen
import com.tweetube.app.ui.TweetTubeViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: TweetTubeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        // App aberto pelo "Compartilhar": o link já entra no campo e busca a prévia.
        ShareIntake.extract(intent)?.let { url -> viewModel.onSharedLink(url) }

        setContent {
            HomeScreen(viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // singleTask: um novo compartilhamento chega aqui com o app já aberto.
        ShareIntake.extract(intent)?.let { url -> viewModel.onSharedLink(url) }
    }
}
