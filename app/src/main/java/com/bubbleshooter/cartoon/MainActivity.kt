.pointerInput(
    board,
    currentColor,
    gameOver,
    levelComplete
) {
    awaitEachGesture {

        val down = awaitFirstDown(
            requireUnconsumed = false
        )

        aimPoint = down.position
        aiming = true

        var released = false

        while (!released) {

            val event = awaitPointerEvent()

            val change = event.changes.firstOrNull()

            if (change != null) {
                aimPoint = change.position
                released = !change.pressed
            } else {
                released = true
            }
        }

        val column = (
            aimPoint.x / (size.width.toFloat() / COLS)
        ).toInt()

        shoot(column)

        aiming = false
    }
}
