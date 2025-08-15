package com.example.wumpusworld.model

import kotlin.random.Random

data class Pos(val x: Int, val y: Int) {
    fun neighbors(n: Int): List<Pos> = buildList {
        if (x > 0) add(Pos(x - 1, y))
        if (x < n - 1) add(Pos(x + 1, y))
        if (y > 0) add(Pos(x, y - 1))
        if (y < n - 1) add(Pos(x, y + 1))
    }
}

enum class Orientation { NORTH, EAST, SOUTH, WEST }
enum class MoveResult { OK, BUMP, DEAD, GOLD_COLLECTED, SHOT, SCREAM }

data class Percept(
    val breeze: Boolean = false,
    val stench: Boolean = false,
    val glitter: Boolean = false,
    val bump: Boolean = false,
    val scream: Boolean = false
)

data class Cell(
    val pos: Pos,
    var hasPit: Boolean = false,
    var hasWumpus: Boolean = false,
    var hasGold: Boolean = false
)

class World(
    val n: Int = 4,
    val pitProb: Double = 0.2,
    seed: Long? = null
) {
    private val rng = if (seed != null) Random(seed) else Random
    val cells: Array<Array<Cell>> = Array(n) { y -> Array(n) { x -> Cell(Pos(x, y)) } }

    var wumpusAlive = true
        private set

    init {
        generate()
    }

    private fun generate() {
        // Ensure start is safe
        val start = Pos(0, 0)

        // Place pits
        for (y in 0 until n) for (x in 0 until n) {
            val p = Pos(x, y)
            if (p != start && rng.nextDouble() < pitProb) {
                cells[y][x].hasPit = true
            }
        }

        // Place one Wumpus
        var w: Pos
        do { w = Pos(rng.nextInt(n), rng.nextInt(n)) } while (w == start || cells[w.y][w.x].hasPit)
        cells[w.y][w.x].hasWumpus = true

        // Place one Gold
        var g: Pos
        do { g = Pos(rng.nextInt(n), rng.nextInt(n)) } while (g == start || cells[g.y][g.x].hasPit || cells[g.y][g.x].hasWumpus)
        cells[g.y][g.x].hasGold = true
    }

    fun perceptAt(p: Pos): Percept {
        val c = cells[p.y][p.x]
        val neighbors = p.neighbors(n)
        val breeze = neighbors.any { cells[it.y][it.x].hasPit }
        val stench = neighbors.any { cells[it.y][it.x].hasWumpus && wumpusAlive }
        val glitter = c.hasGold
        return Percept(breeze = breeze, stench = stench, glitter = glitter)
    }

    fun killWumpusAt(p: Pos): Boolean {
        val c = cells[p.y][p.x]
        if (c.hasWumpus && wumpusAlive) {
            wumpusAlive = false
            c.hasWumpus = false
            return true
        }
        return false
    }
}
