package com.miti99.loto.game

/**
 * Pure decision of which row events one change to the marks causes.
 *
 * [Trackers] remember what was already announced, so an event fires once per
 * time a row really reaches that state, not on every later change.
 */
object RowEvents {

    data class Trackers(
        /** Rows whose Kinh was announced and which are still complete. */
        val celebrated: Set<Int> = emptySet(),
        /** Rows that must not announce "Chờ" while they stay one number away. */
        val notifiedWaiting: Set<Int> = emptySet(),
    )

    data class Waiting(val row: Int, val number: Int)

    data class Result(
        val trackers: Trackers,
        /** Rows this change completed, top-down. */
        val completed: List<Int>,
        /** 1 = normal, 2 = big celebration. Meaningful with [kinhRow] only. */
        val celebrationTier: Int,
        /** Rows that just became one number away, top-down. */
        val newlyWaiting: List<Waiting>,
    ) {
        /** The one row the dialog congratulates when several complete at once. */
        val kinhRow: Int? get() = completed.lastOrNull()
    }

    /**
     * Trackers for a board that is loaded rather than played into: what is
     * already on it counts as announced.
     */
    fun alreadyAnnounced(grid: List<List<Int>>, crossed: List<List<Boolean>>): Trackers {
        val complete = grid.indices.filter { PlayerCard.isRowComplete(grid, crossed, it) }
        val waiting = grid.indices.filter { PlayerCard.getWaitingNumber(grid, crossed, it) != null }
        return Trackers(celebrated = complete.toSet(), notifiedWaiting = (complete + waiting).toSet())
    }

    fun detect(
        grid: List<List<Int>>,
        crossed: List<List<Boolean>>,
        trackers: Trackers,
    ): Result {
        val complete = grid.indices.filter { PlayerCard.isRowComplete(grid, crossed, it) }.toSet()
        val waiting = grid.indices.mapNotNull { row ->
            PlayerCard.getWaitingNumber(grid, crossed, row)?.let { Waiting(row, it) }
        }

        // Tier 2 on the 2nd bingo, or on the 1st while another row is one
        // number away; a 9-row card rarely gets further than that.
        val tier = if (complete.size >= 2 || waiting.isNotEmpty()) 2 else 1

        return Result(
            // Only rows complete right now stay celebrated: one that was undone
            // may win again, since its earlier Kinh came from a wrong mark.
            // Complete rows count as notified: falling back from complete to
            // one number away is an untick, which is not news.
            trackers = Trackers(complete, complete + waiting.map { it.row }),
            completed = complete.filter { it !in trackers.celebrated },
            celebrationTier = tier,
            newlyWaiting = waiting.filter {
                it.row !in trackers.notifiedWaiting && it.row !in trackers.celebrated
            },
        )
    }
}
