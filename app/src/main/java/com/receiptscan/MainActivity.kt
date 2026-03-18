package com.receiptscan

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.receiptscan.data.repository.QuickBooksRepository
import com.receiptscan.ui.navigation.NavGraph
import com.receiptscan.ui.theme.ReceiptScanTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var quickBooksRepository: QuickBooksRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            ReceiptScanTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    NavGraph(navController = navController)
                }
            }
        }
        // Handle OAuth callback if app was launched via deep link
        handleQbOAuthIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleQbOAuthIntent(intent)
    }

    /**
     * Handles the QuickBooks OAuth callback deep link:
     *   receiptscan://qb-callback?code=AUTH_CODE&realmId=COMPANY_ID
     */
    private fun handleQbOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "receiptscan" || data.host != "qb-callback") return

        val code = data.getQueryParameter("code") ?: return
        val realmId = data.getQueryParameter("realmId") ?: return

        lifecycleScope.launch {
            quickBooksRepository.exchangeCodeForTokens(code, realmId)
        }
    }
}
