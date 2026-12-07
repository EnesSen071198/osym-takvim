package tr.sinavtakip

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import tr.sinavtakip.ui.AppRoot
import tr.sinavtakip.ui.AppTheme

class MainActivity : ComponentActivity() {

    companion object {
        /** Widget'tan açılırken gidilecek sekme (0 Takvim, 1 Denemeler, 2 Çalışmalarım, 3 Puan, 4 Odak). */
        const val EXTRA_TAB = "sekme"
    }

    private val askNotifications =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            AppTheme { AppRoot(initialTab = intent?.getIntExtra(EXTRA_TAB, 0) ?: 0) }
        }
    }
}
