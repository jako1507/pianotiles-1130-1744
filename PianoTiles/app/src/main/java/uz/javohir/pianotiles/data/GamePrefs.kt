package uz.javohir.pianotiles.data

import android.content.Context

class GamePrefs(context: Context) {
    companion object {
        private const val FILE_NAME = "piano_tiles_prefs"
        private const val KEY_BEST = "best_score"
        private const val KEY_SOUND = "sound_on"
        private const val KEY_SONG = "song_index"
    }

    private val prefs = context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var bestScore: Int
        get() = prefs.getInt(KEY_BEST, 0)
        set(value) {
            prefs.edit().putInt(KEY_BEST, value).apply()
        }

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SOUND, value).apply()
        }

    var songIndex: Int
        get() = prefs.getInt(KEY_SONG, 0)
        set(value) {
            prefs.edit().putInt(KEY_SONG, value).apply()
        }
}
