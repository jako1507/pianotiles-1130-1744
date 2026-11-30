package uz.javohir.pianotiles.game

class Song(val name: String, val notes: IntArray)

/**
 * Notes are semitone offsets from middle C (C4 = 0).
 */
object Songs {
    val all: List<Song> = listOf(
        Song(
            name = "Twinkle",
            notes = intArrayOf(
                0, 0, 7, 7, 9, 9, 7,
                5, 5, 4, 4, 2, 2, 0,
                7, 7, 5, 5, 4, 4, 2,
                7, 7, 5, 5, 4, 4, 2,
                0, 0, 7, 7, 9, 9, 7,
                5, 5, 4, 4, 2, 2, 0
            )
        ),
        Song(
            name = "Ode to Joy",
            notes = intArrayOf(
                4, 4, 5, 7, 7, 5, 4, 2, 0, 0, 2, 4, 4, 2, 2,
                4, 4, 5, 7, 7, 5, 4, 2, 0, 0, 2, 4, 2, 0, 0,
                2, 2, 4, 0, 2, 4, 5, 4, 0, 2, 4, 5, 4, 2, 0, 2, -5,
                4, 4, 5, 7, 7, 5, 4, 2, 0, 0, 2, 4, 2, 0, 0
            )
        ),
        Song(
            name = "Birthday",
            notes = intArrayOf(
                0, 0, 2, 0, 5, 4,
                0, 0, 2, 0, 7, 5,
                0, 0, 12, 9, 5, 4, 2,
                10, 10, 9, 5, 7, 5
            )
        )
    )
}
