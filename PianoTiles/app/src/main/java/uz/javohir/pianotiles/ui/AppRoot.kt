package uz.javohir.pianotiles.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import uz.javohir.pianotiles.ads.AdManager
import uz.javohir.pianotiles.data.AppState
import uz.javohir.pianotiles.game.GameEngine

@Composable
fun AppRoot(engine: GameEngine, state: AppState, ads: AdManager) {
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MS)
        showSplash = false
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 450),
        label = "splash"
    ) { isSplash ->
        if (isSplash) {
            SplashScreen()
        } else {
            PianoApp(engine = engine, state = state, ads = ads)
        }
    }
}
