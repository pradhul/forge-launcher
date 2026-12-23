package com.pradhul.forge.wallpaper

data class OverlayIconSpec(
    val cell: Int,
    val label: String,
    val packageName: String,
    val activityName: String,
    val userSerial: Long
)

data class OverlayApp(
    val label: String,
    val icon: Any? = null
)

data class OverlaySnapshot(
    val time: String,
    val date: String,
    val apps: List<OverlayApp>
) {
    companion object {
        fun empty(time: String = "", date: String = "") =
            OverlaySnapshot(time, date, List(OverlayLayout.COLUMNS) { OverlayApp("") })
    }
}

object OverlayLayout {
    const val COLUMNS = 4

    /** Bottom row of the home grid (cells 0..3, left to right). */
    fun bottomRow(icons: List<OverlayIconSpec>, columns: Int = COLUMNS): List<OverlayIconSpec?> {
        val byCell = icons.filter { it.cell in 0 until columns }.associateBy { it.cell }
        return (0 until columns).map { byCell[it] }
    }
}
