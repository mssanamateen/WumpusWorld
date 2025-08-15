package com.example.wumpusworld.ai

import com.example.wumpusworld.model.*

data class AgentState(
    var pos: Pos = Pos(0, 0),
    var orientation: Orientation = Orientation.EAST,
    var hasArrow: Boolean = true,
    var hasGold: Boolean = false,
)

class AgentController(
    private val world: World,
    val kb: KB = KB(n = world.n)
) {
    val state = AgentState()

    init {
        kb.visited += state.pos
        kb.observations[state.pos] = world.perceptAt(state.pos)
    }

    /** Choose next target: prefer any inferred safe, unvisited frontier; else lowest risk frontier. */
    fun chooseNextCell(): Pos? {
        val inf = Reasoner.infer(kb)
        val safe = inf.safe - kb.visited
        if (safe.isNotEmpty()) {
            // Greedy: nearest safe by BFS distance
            return safe.minByOrNull { bfsDistance(state.pos, it) ?: Int.MAX_VALUE }
        }
        // No certain safe cell: pick minimal risk (optionally threshold)
        val frontier = kb.frontier()
        val candidate = frontier.minByOrNull { inf.risk[it] ?: 1.0 }
        return candidate
    }

    /** Simple BFS on walkable = visited + known-safe (risk==0). */
    fun bfsPath(from: Pos, to: Pos, knownSafe: Set<Pos> = emptySet()): List<Pos>? {
        val walkable = kb.visited + knownSafe + setOf(to)
        val q = ArrayDeque<Pos>()
        val parent = mutableMapOf<Pos, Pos?>()
        q += from; parent[from] = null
        while (q.isNotEmpty()) {
            val u = q.removeFirst()
            if (u == to) break
            for (v in u.neighbors(kb.n)) {
                if (v !in walkable || parent.containsKey(v)) continue
                parent[v] = u; q += v
            }
        }
        if (!parent.containsKey(to)) return null
        val path = mutableListOf<Pos>()
        var cur: Pos? = to
        while (cur != null) { path += cur; cur = parent[cur] }
        return path.reversed()
    }

    fun bfsDistance(from: Pos, to: Pos): Int? = bfsPath(from, to)?.size

    /** Execute one auto step: move along a safe path if possible; otherwise step into lowest-risk frontier (risky). */
    fun autoStep(): MoveResult {
        val inf = Reasoner.infer(kb)
        val next = chooseNextCell() ?: return MoveResult.OK
        val safeTo = if (next in inf.safe) next else null
        val path = if (safeTo != null) bfsPath(state.pos, safeTo, inf.safe) else listOf(next)

        // Move 1 step (or directly to 'next' if adjacent)
        val stepTo = if (path != null && path.size >= 2) path[1] else next
        return moveTo(stepTo)
    }

    fun moveTo(p: Pos): MoveResult {
        val n = world.n
        // Check bounds
        if (p.x !in 0 until n || p.y !in 0 until n) return MoveResult.BUMP

        state.pos = p
        kb.visited += p
        val percept = world.perceptAt(p)
        kb.observations[p] = percept

        // Death?
        val cell = world.cells[p.y][p.x]
        if (cell.hasPit) return MoveResult.DEAD
        if (cell.hasWumpus && world.wumpusAlive) return MoveResult.DEAD

        // Gold?
        if (cell.hasGold && !state.hasGold) {
            state.hasGold = true
            cell.hasGold = false
            return MoveResult.GOLD_COLLECTED
        }

        return MoveResult.OK
    }

    /** Shoot in current orientation; if the arrow path hits the Wumpus, kill it and record scream. */
    fun shoot(): MoveResult {
        if (!state.hasArrow) return MoveResult.OK
        state.hasArrow = false

        var p = state.pos
        val n = world.n
        fun advance(q: Pos): Pos? = when (state.orientation) {
            Orientation.NORTH -> if (q.y > 0) Pos(q.x, q.y - 1) else null
            Orientation.SOUTH -> if (q.y < n - 1) Pos(q.x, q.y + 1) else null
            Orientation.WEST  -> if (q.x > 0) Pos(q.x - 1, q.y) else null
            Orientation.EAST  -> if (q.x < n - 1) Pos(q.x + 1, q.y) else null
        }

        var q = advance(p)
        while (q != null) {
            if (world.killWumpusAt(q)) {
                kb.wumpusAlive = false
                // Mark stench = false in future inferences automatically
                return MoveResult.SCREAM
            }
            q = advance(q)
        }
        return MoveResult.SHOT
    }

    fun turnLeft() {
        state.orientation = when (state.orientation) {
            Orientation.NORTH -> Orientation.WEST
            Orientation.WEST -> Orientation.SOUTH
            Orientation.SOUTH -> Orientation.EAST
            Orientation.EAST -> Orientation.NORTH
        }
    }

    fun turnRight() {
        state.orientation = when (state.orientation) {
            Orientation.NORTH -> Orientation.EAST
            Orientation.EAST -> Orientation.SOUTH
            Orientation.SOUTH -> Orientation.WEST
            Orientation.WEST -> Orientation.NORTH
        }
    }
    fun hasSucceeded(): Boolean {
        // Agent succeeds if it has gold AND is back at starting position
        return state.hasGold && state.pos == Pos(0, 0)
    }

}
