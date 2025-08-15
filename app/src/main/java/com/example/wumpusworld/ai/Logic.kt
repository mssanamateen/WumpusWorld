package com.example.wumpusworld.ai

import com.example.wumpusworld.model.Pos
import com.example.wumpusworld.model.Percept
import kotlin.math.min

data class KB(
    val n: Int,
    val visited: MutableSet<Pos> = mutableSetOf(),
    val observations: MutableMap<Pos, Percept> = mutableMapOf(),
    var wumpusAlive: Boolean = true
) {
    fun frontier(): Set<Pos> =
        visited.flatMap { it.neighbors(n) }.toSet() - visited
}

data class InferenceResult(
    val safe: Set<Pos>,
    val risk: Map<Pos, Double>,
    val pitProb: Map<Pos, Double>,
    val wProb: Map<Pos, Double>,
    val modelCount: Int
)

object Reasoner {

    fun infer(kb: KB): InferenceResult {
        val n = kb.n
        val visited = kb.visited
        val obs = kb.observations

        val boundary = visited.flatMap { it.neighbors(n) }.toSet() - visited

        // Candidate sets for pits and wumpus (alive only)
        val pitCandidates = boundary.toList()
        val wCandidates = if (kb.wumpusAlive) boundary.toList() else emptyList()

        val pitIndex = pitCandidates.withIndex().associate { it.value to it.index }
        val wIndex = wCandidates.withIndex().associate { it.value to it.index }

        val pitCounts = IntArray(pitCandidates.size)
        val wCounts = IntArray(wCandidates.size)
        var models = 0

        // Helper predicates on assignments
        fun hasPit(assignment: Int, pos: Pos): Boolean {
            val i = pitIndex[pos] ?: return false
            return (assignment and (1 shl i)) != 0
        }
        fun wAt(w: Int, pos: Pos): Boolean {
            val i = wIndex[pos] ?: return false
            return i == w
        }

        // Precompute neighbors for speed
        val neighborsMap = HashMap<Pos, List<Pos>>(visited.size)
        visited.forEach { neighborsMap[it] = it.neighbors(n) }

        // Enumerate pits bitmask
        val pitTotal = 1 shl pitCandidates.size
        val wTotal = if (wCandidates.isNotEmpty()) wCandidates.size else 1 // 1 choice if wumpus dead

        outer@ for (pMask in 0 until pitTotal) {
            // prune with "no-breeze => no pit adjacent" quickly
            for ((vPos, p) in obs) {
                if (!p.breeze) {
                    val adj = neighborsMap.getOrPut(vPos) { vPos.neighbors(n) }
                    if (adj.any { hasPit(pMask, it) }) continue@outer // inconsistent
                }
            }

            // For each possible wumpus location (or single dummy choice if dead)
            for (wChoice in 0 until wTotal) {
                // Check consistency for all visited observations
                var consistent = true
                loop@ for ((vPos, p) in obs) {
                    val adj = neighborsMap.getOrPut(vPos) { vPos.neighbors(n) }
                    val breezeOK = p.breeze == adj.any { hasPit(pMask, it) }
                    if (!breezeOK) { consistent = false; break@loop }

                    if (wCandidates.isNotEmpty()) {
                        val stenchOK = p.stench == adj.any { wAt(wChoice, it) }
                        if (!stenchOK) { consistent = false; break@loop }
                    } else {
                        // wumpus dead -> no stench should be perceived
                        if (p.stench) { consistent = false; break@loop }
                    }
                }

                if (!consistent) continue

                // Passed: count as a model
                models++

                // Tally probabilities
                for ((i, pos) in pitCandidates.withIndex()) if ((pMask and (1 shl i)) != 0) pitCounts[i]++
                if (wCandidates.isNotEmpty()) wCounts[wChoice]++
            }
        }

        val pitProb = mutableMapOf<Pos, Double>()
        val wProb = mutableMapOf<Pos, Double>()
        val risk = mutableMapOf<Pos, Double>()
        val safe = mutableSetOf<Pos>()

        if (models == 0) {
            // Fallback: if no consistent models (rare), mark cells adjacent to any no-breeze & no-stench as safe
            for (v in visited) {
                val p = obs[v] ?: continue
                if (!p.breeze && !p.stench) {
                    for (u in v.neighbors(n)) if (u !in visited) {
                        safe.add(u); risk[u] = 0.0; pitProb[u] = 0.0; wProb[u] = 0.0
                    }
                }
            }
            return InferenceResult(safe, risk, pitProb, wProb, modelCount = 0)
        }

        for ((i, pos) in pitCandidates.withIndex()) {
            val pp = pitCounts[i].toDouble() / models
            pitProb[pos] = pp
        }
        for ((i, pos) in wCandidates.withIndex()) {
            val wp = wCounts[i].toDouble() / models
            wProb[pos] = wp
        }

        val frontier = kb.frontier()
        for (pos in frontier) {
            val pp = pitProb[pos] ?: 0.0
            val wp = wProb[pos] ?: 0.0
            val r = 1.0 - (1 - pp) * (1 - wp)
            risk[pos] = r
            if (r == 0.0) safe.add(pos)
        }

        return InferenceResult(safe, risk, pitProb, wProb, modelCount = models)
    }
}
