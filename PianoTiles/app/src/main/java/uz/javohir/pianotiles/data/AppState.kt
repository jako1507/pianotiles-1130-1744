package uz.javohir.pianotiles.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import uz.javohir.pianotiles.game.Songs

class AppState(private val prefs: GamePrefs) {
    var best by mutableIntStateOf(prefs.bestScore)
        private set

    var soundOn by mutableStateOf(prefs.soundOn)
        private set

    var songIndex by mutableIntStateOf(prefs.songIndex.coerceIn(0, Songs.all.size - 1))
        private set

    var lastScore by mutableIntStateOf(0)
        private set

    var newRecord by mutableStateOf(false)
        private set

    private var gamesSinceAd: Int = 0

    fun onGameFinished(score: Int) {
        lastScore = score
        newRecord = score > best
        if (newRecord) {
            best = score
            prefs.bestScore = score
        }
        gamesSinceAd++
    }

    fun toggleSound() {
        soundOn = !soundOn
        prefs.soundOn = soundOn
    }

    fun selectSong(index: Int) {
        songIndex = index.coerceIn(0, Songs.all.size - 1)
        prefs.songIndex = songIndex
    }

    /** Returns true once every 3 finished games, meaning an interstitial ad should be shown. */
    fun consumeAdSlot(): Boolean {
        if (gamesSinceAd >= 3) {
            gamesSinceAd = 0
            return true
        }
        return false
    }
}
