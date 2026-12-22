package com.shayor.stack

import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import com.shayor.stack.ui.StackApp
import com.shayor.stack.ui.kit.ThemeMode
import com.shayor.stack.ui.kit.Tone

class MainActivity : ComponentActivity() {
    private val model: StackViewModel by viewModels()
    private val settings by lazy { getSharedPreferences("settings", Context.MODE_PRIVATE) }
    private var theme by mutableStateOf(ThemeMode.Light)

    override fun onCreate(savedInstanceState: Bundle?) {
        theme = ThemeMode.of(settings.getString(THEME, null))
        tellSystem()
        applyTheme(resources.configuration)
        super.onCreate(savedInstanceState)
        setContent { StackApp(model, { theme }, ::chooseTheme) }
        if (savedInstanceState == null) openFrom(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openFrom(intent)
    }

    override fun onRestart() {
        super.onRestart()
        model.refresh()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyTheme(newConfig)
    }

    private fun applyTheme(config: Configuration) {
        val system = config.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        Tone.dark = theme.isDark(system)
        colorBars()
    }

    private fun chooseTheme(chosen: ThemeMode) {
        theme = chosen
        settings.edit { putString(THEME, chosen.name) }
        tellSystem()
        applyTheme(resources.configuration)
    }

    /** Tells the system too, so the launch screen already has the right colour. */
    private fun tellSystem() {
        if (Build.VERSION.SDK_INT >= 31) getSystemService(UiModeManager::class.java).setApplicationNightMode(
            when (theme) {
                ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
                ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
                ThemeMode.Auto -> UiModeManager.MODE_NIGHT_AUTO // for a single app this means whatever the system uses
            },
        )
    }

    private fun colorBars() {
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { Tone.dark }
        enableEdgeToEdge(bars, bars)
    }

    /** An APK opened or shared from another app. */
    private fun openFrom(intent: Intent) {
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        } ?: return
        model.openFile(uri)
    }

    private companion object {
        const val THEME = "theme"
    }
}
