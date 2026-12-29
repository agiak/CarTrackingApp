package com.agcoding.cartrackingapp

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.agcoding.cartrackingapp.cloud.domain.sync.CloudSync
import com.agcoding.cartrackingapp.data.export.AutoBackupManager
import com.agcoding.cartrackingapp.data.local.database.DatabaseHealthChecker
import com.agcoding.cartrackingapp.data.local.database.DatabaseStatus
import com.agcoding.cartrackingapp.data.preferences.ColorPalettePreferences
import com.agcoding.cartrackingapp.data.preferences.SettingsPreferences
import com.agcoding.cartrackingapp.data.preferences.ThemePreferences
import com.agcoding.cartrackingapp.presentation.components.stage.ProvideNavFold
import com.agcoding.cartrackingapp.presentation.navigation.AppNavigation
import com.agcoding.cartrackingapp.presentation.theme.AppTheme
import com.agcoding.cartrackingapp.shared.ui.brand.ScenicRoadSplash
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var themePreferences: ThemePreferences

    @Inject
    lateinit var settingsPreferences: SettingsPreferences

    @Inject
    lateinit var colorPalettePreferences: ColorPalettePreferences

    @Inject
    lateinit var databaseHealthChecker: DatabaseHealthChecker

    @Inject
    lateinit var autoBackupManager: AutoBackupManager

    @Inject
    lateinit var cloudSync: CloudSync

    private var widgetAction: String? = null
    private var widgetCarId: Long? = null
    private var notificationExpenseId: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super.onCreate: this is what swaps the window from the splash
        // theme to the app's own, and AppCompat reads the theme during its
        // onCreate. It also gives Android 11 and below the same system splash
        // that 12+ draws by itself, so there is one appearance to reason about.
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Handle widget and notification deep links
        handleWidgetIntent(intent)
        handleNotificationIntent(intent)

        autoBackupManager.start()

        // Enable edge-to-edge display with proper system bar handling
        enableEdgeToEdge()

        // Read before the first frame. Starting on a guess and correcting it a
        // moment later is a flash of somebody else's colours. Three small files,
        // and only the first launch actually goes to the disk for them.
        val (firstPalette, firstOverride) = runBlocking {
            settingsPreferences.settingsFlow.first()
            colorPalettePreferences.selectedPaletteFlow.first() to themePreferences.isDarkModeOverrideFlow.first()
        }

        setContent {
            val systemInDarkTheme = isSystemInDarkTheme()
            val themeOverride by themePreferences.isDarkModeOverrideFlow.collectAsState(initial = firstOverride)
            val selectedPalette by colorPalettePreferences.selectedPaletteFlow.collectAsState(initial = firstPalette)
            val dbStatus by databaseHealthChecker.status.collectAsState()

            LaunchedEffect(Unit) {
                databaseHealthChecker.check()
            }

            val useDarkTheme = themeOverride ?: systemInDarkTheme

            SideEffect {
                val window = this@MainActivity.window
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                window.statusBarColor = Color.Transparent.toArgb()
                // The status bar icons are AppNavigation's: a tab's header is dark in both themes.
                insetsController.isAppearanceLightNavigationBars = !useDarkTheme
            }

            AppTheme(
                colorPalette = selectedPalette,
                isDark       = useDarkTheme,
            ) {
                val backgroundColor = MaterialTheme.colorScheme.background
                SideEffect {
                    val window = this@MainActivity.window
                    window.navigationBarColor = backgroundColor.toArgb()
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color    = MaterialTheme.colorScheme.background,
                ) {
                    if (dbStatus == DatabaseStatus.Healthy || dbStatus == DatabaseStatus.Checking) {
                        ProvideNavFold {
                            AppNavigation(
                                widgetAction           = this@MainActivity.widgetAction,
                                widgetCarId            = this@MainActivity.widgetCarId,
                                notificationExpenseId  = this@MainActivity.notificationExpenseId,
                            )
                        }
                    }

                    // Over the app rather than instead of it, so the first
                    // screen is composed and ready by the time the car drives
                    // off. rememberSaveable because a rotation recreates the
                    // activity, and nobody wants the opening titles twice.
                    var splashDone by rememberSaveable { mutableStateOf(false) }
                    AnimatedVisibility(
                        visible = !splashDone,
                        enter = EnterTransition.None,
                        exit = fadeOut(animationSpec = tween(durationMillis = 300)),
                    ) {
                        ScenicRoadSplash(onFinished = { splashDone = true })
                    }

                    if (dbStatus == DatabaseStatus.MigrationFailed) {
                        AlertDialog(
                            onDismissRequest = {},
                            title = { Text(stringResource(R.string.db_error_title)) },
                            text = { Text(stringResource(R.string.db_error_message)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("market://details?id=com.agcoding.cartrackingapp")
                                        setPackage("com.android.vending")
                                    }
                                    startActivity(intent)
                                }) {
                                    Text(stringResource(R.string.db_error_open_store))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { finishAffinity() }) {
                                    Text(stringResource(R.string.db_error_close))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * The language is changed in place (see configChanges in the manifest).
     *
     * From Android 13 the system tells the views by itself. Before that AppCompat
     * is the one changing the language, and it tells only the activity.
     */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            window.decorView.dispatchConfigurationChanged(newConfig)
        }
    }

    override fun onStart() {
        super.onStart()
        // Pick up whatever was changed on the other phone whenever this one
        // comes to the front. Harmlessly ignored when signed out or offline.
        cloudSync.requestSync()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent) {
        widgetAction = intent.getStringExtra("widget_action")
        widgetCarId = intent.getLongExtra("car_id", -1L).takeIf { it != -1L }
    }

    private fun handleNotificationIntent(intent: Intent) {
        notificationExpenseId = intent.getLongExtra("expense_id", -1L).takeIf { it != -1L }
    }
}
