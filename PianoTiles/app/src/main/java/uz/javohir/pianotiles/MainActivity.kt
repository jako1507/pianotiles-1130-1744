package uz.javohir.pianotiles

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import uz.javohir.pianotiles.ads.AdManager
import uz.javohir.pianotiles.audio.PianoSynth
import uz.javohir.pianotiles.data.AppState
import uz.javohir.pianotiles.data.GamePrefs
import uz.javohir.pianotiles.game.GameEngine
import uz.javohir.pianotiles.game.Phase
import uz.javohir.pianotiles.game.Songs
import uz.javohir.pianotiles.ui.AppRoot
import uz.javohir.pianotiles.ui.PianoTheme

class MainActivity : ComponentActivity() {
    private var synth: PianoSynth? = null
    private var engine: GameEngine? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val prefs = GamePrefs(applicationContext)
        val state = AppState(prefs)
        val pianoSynth = PianoSynth()
        val ads = AdManager(applicationContext)
        ads.initialize()

        val allNotes = HashSet<Int>()
        for (song in Songs.all) {
            for (note in song.notes) {
                allNotes.add(note)
            }
        }
        pianoSynth.prepare(allNotes)

        val gameEngine = GameEngine(
            onNote = { semitone ->
                if (state.soundOn) {
                    pianoSynth.play(semitone)
                }
            },
            onHit = {
                window.decorView.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            },
            onFail = { score ->
                window.decorView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                state.onGameFinished(score)
            }
        )

        synth = pianoSynth
        engine = gameEngine

        setContent {
            PianoTheme {
                AppRoot(engine = gameEngine, state = state, ads = ads)
            }
        }

        hideSystemBars()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    override fun onStop() {
        super.onStop()
        val gameEngine = engine
        if (gameEngine != null && gameEngine.phase == Phase.Playing) {
            gameEngine.toMenu()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        synth?.release()
        synth = null
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
