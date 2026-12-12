package es.cristcd.taskcompanion

import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import es.cristcd.taskcompanion.events.ShortcutEvent
import es.cristcd.taskcompanion.events.ShortcutEventBus
import es.cristcd.taskcompanion.persistence.PersistenceManager
import es.cristcd.taskcompanion.persistence.model.UserPreferences
import es.cristcd.taskcompanion.ui.common.SnackbarController
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.delay
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.time.Duration.Companion.seconds

private val log = KotlinLogging.logger {}

fun main() {
    Thread.setDefaultUncaughtExceptionHandler { _, e ->
        log.error(e) { "Uncaught exception in thread ${Thread.currentThread().name}" }
        SnackbarController.showMessage("Error: ${e.localizedMessage}", duration = SnackbarDuration.Indefinite)
    }
    application {
        AppController.exitApplication = ::exitApplication
        Window(
            onCloseRequest = ::exitApplication,
            title = "TaskCompanion",
            onPreviewKeyEvent = { ev ->
            if (ev.key == Key.F5  && ev.type == KeyEventType.KeyUp) {
                ShortcutEventBus.send(ShortcutEvent.Refresh)
                true
            }
            false
        }) {
            var density by remember { mutableStateOf(Density(1f, 1f)) }
            LaunchedEffect(Unit) {
                PersistenceManager.init()
                transaction {
                    UserPreferences.select(UserPreferences.scalePercent, UserPreferences.fontScalePercent)
                        .firstOrNull()?.let { prefs ->
                            val scale = prefs[UserPreferences.scalePercent]?.let { it / 100f} ?: 1f
                            val fontScale = prefs[UserPreferences.fontScalePercent]?.let { it / 100f} ?: 1f
                            density = Density(scale, fontScale)
                        }
                }

                if (System.getProperty("compose.aot.training-run") == "true") {
                    delay(10.seconds)
                    exitApplication()
                }
            }
            CompositionLocalProvider(LocalDensity provides density) {
                App()
            }
        }
    }
}