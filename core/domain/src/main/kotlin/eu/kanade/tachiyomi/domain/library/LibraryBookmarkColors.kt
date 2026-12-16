package eu.kanade.tachiyomi.domain.library

object LibraryBookmarkColors {
    private const val DEFAULT = 0
    private const val RED = 0xFFE53935.toInt()
    private const val ORANGE = 0xFFFB8C00.toInt()
    private const val YELLOW = 0xFFFDD835.toInt()
    private const val GREEN = 0xFF43A047.toInt()
    private const val BLUE = 0xFF1E88E5.toInt()
    private const val PURPLE = 0xFF8E24AA.toInt()
    private const val PINK = 0xFFEC407A.toInt()

    private val colorsByName: Map<String, Int> =
        mapOf(
            "default" to DEFAULT,
            "red" to RED,
            "orange" to ORANGE,
            "yellow" to YELLOW,
            "green" to GREEN,
            "blue" to BLUE,
            "purple" to PURPLE,
            "pink" to PINK,
        )

    fun colorForName(name: String): Int? = colorsByName[name.lowercase()]
}
