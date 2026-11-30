package uz.javohir.pianotiles.game

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class Phase { Menu, Playing, Over }

class Tile(val lane: Int, var y: Float) {
    var hit: Boolean = false
}

class GameEngine(
    private val onNote: (Int) -> Unit,
    private val onHit: () -> Unit,
    private val onFail: (Int) -> Unit
) {
    companion object {
        const val LANES = 4
        const val ROWS = 4
    }

    var phase by mutableStateOf(Phase.Menu)
        private set

    var score by mutableIntStateOf(0)
        private set

    var frame by mutableLongStateOf(0L)
        private set

    var width: Float = 0f
    var height: Float = 0f

    val tiles: ArrayList<Tile> = ArrayList()
    val laneFlash: FloatArray = FloatArray(LANES)

    var missedTile: Tile? = null
        private set

    var wrongLane: Int = -1
        private set

    var song: Song = Songs.all[0]

    private var noteIndex: Int = 0
    private val random: Random = Random.Default

    val tileHeight: Float
        get() = height / ROWS

    val level: Int
        get() = 1 + score / 10

    fun start() {
        if (width <= 0f || height <= 0f) return
        tiles.clear()
        score = 0
        noteIndex = 0
        missedTile = null
        wrongLane = -1
        for (i in 0 until LANES) {
            laneFlash[i] = 0f
        }
        val th = tileHeight
        var y = height - th
        tiles.add(Tile(random.nextInt(LANES), y))
        while (y > -th) {
            y -= th
            tiles.add(Tile(random.nextInt(LANES), y))
        }
        phase = Phase.Playing
        frame++
    }

    fun toMenu() {
        tiles.clear()
        missedTile = null
        wrongLane = -1
        phase = Phase.Menu
        frame++
    }

    fun update(dt: Float) {
        if (phase != Phase.Playing) return
        val th = tileHeight
        val speed = height * min(0.85f + score * 0.014f, 2.6f)
        val dy = speed * dt

        for (i in tiles.indices) {
            tiles[i].y += dy
        }

        while (tiles.isNotEmpty() && tiles[tiles.size - 1].y > -th) {
            val top = tiles[tiles.size - 1]
            tiles.add(Tile(random.nextInt(LANES), top.y - th))
        }

        tiles.removeAll { tile -> tile.hit && tile.y >= height }

        for (i in 0 until LANES) {
            laneFlash[i] = max(0f, laneFlash[i] - dt * 3.5f)
        }

        val lowest = lowestUnhit()
        if (lowest != null && lowest.y >= height) {
            fail(lane = -1, shiftUp = true)
            return
        }
        frame++
    }

    fun tapAt(x: Float) {
        if (phase != Phase.Playing || width <= 0f) return
        val lane = (x / (width / LANES)).toInt().coerceIn(0, LANES - 1)
        tap(lane)
    }

    private fun tap(lane: Int) {
        val lowest = lowestUnhit() ?: return
        if (lowest.lane == lane) {
            lowest.hit = true
            score++
            laneFlash[lane] = 1f
            val notes = song.notes
            onNote(notes[noteIndex % notes.size])
            noteIndex++
            onHit()
            frame++
        } else {
            fail(lane = lane, shiftUp = false)
        }
    }

    private fun fail(lane: Int, shiftUp: Boolean) {
        missedTile = lowestUnhit()
        wrongLane = lane
        if (shiftUp) {
            val th = tileHeight
            for (i in tiles.indices) {
                tiles[i].y -= th
            }
        }
        phase = Phase.Over
        frame++
        onFail(score)
    }

    private fun lowestUnhit(): Tile? {
        for (i in tiles.indices) {
            val tile = tiles[i]
            if (!tile.hit) return tile
        }
        return null
    }
}
