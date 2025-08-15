package com.example.wumpusworld.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.wumpusworld.ai.AgentController
import com.example.wumpusworld.ai.KB
import com.example.wumpusworld.model.*

data class UiCell(
    val pos: Pos,
    val visited: Boolean,
    val percept: Percept?,
    val agentHere: Boolean,
    val hasGold: Boolean,
    val dead: Boolean
)

data class GameUiState(
    val n: Int,
    val grid: List<UiCell>,
    val orientation: Orientation,
    val message: String = "",
    val gameOver: Boolean = false,
    val hasGold: Boolean = false
)

class GameViewModel : ViewModel() {
    val world = World(n = 4, pitProb = 0.2)
    val controller = AgentController(world, KB(n = world.n))

    private val _ui = MutableLiveData<GameUiState>()
    val ui: LiveData<GameUiState> = _ui

    init { refresh("Welcome to Wumpus World!") }

    private fun refresh(message: String? = null) {
        val currentState = _ui.value
        val n = world.n

        val grid = buildList {
            for (y in 0 until n) for (x in 0 until n) {
                val p = Pos(x, y)
                val visited = p in controller.kb.visited
                val percept = controller.kb.observations[p]
                add(
                    UiCell(
                        pos = p,
                        visited = visited,
                        percept = percept,
                        agentHere = (p == controller.state.pos),
                        hasGold = world.cells[y][x].hasGold,
                        dead = (!world.wumpusAlive && world.cells[y][x].hasWumpus)
                    )
                )
            }
        }

        _ui.value = GameUiState(
            n = n,
            grid = grid,
            orientation = controller.state.orientation,
            message = message ?: currentState?.message.orEmpty(), // ✅ Keep old message if null
            gameOver = currentState?.gameOver ?: false,           // ✅ Preserve gameOver state
            hasGold = controller.state.hasGold
        )
    }


    fun onCellClicked(p: Pos) {
        if (_ui.value?.gameOver == true) return
        val result = controller.moveTo(p)
        handle(result)
    }

    fun autoStep() { handle(controller.autoStep()) }

    fun onTurnLeft() { controller.turnLeft(); refresh() }
    fun onTurnRight() { controller.turnRight(); refresh() }

    fun onShoot() { handle(controller.shoot()) }

    private fun handle(result: MoveResult) {
        var gameOver = _ui.value?.gameOver ?: false
        val msg = when (result) {
            MoveResult.OK -> {
                if (controller.hasSucceeded()) {
                    gameOver = true
                    "🎉 Agent succeeded! Gold returned home."
                } else {
                    "Moved."
                }
            }
            MoveResult.BUMP -> "Bumped into wall!"
            MoveResult.DEAD -> {
                gameOver = true
                "💀 You died! Game over."
            }
            MoveResult.GOLD_COLLECTED -> "Picked up GOLD! 🎉 Return to start."
            MoveResult.SHOT -> "Arrow shot. Silence..."
            MoveResult.SCREAM -> "You hear a SCREAM! Wumpus is dead."
        }

        _ui.value = _ui.value?.copy(message = msg, gameOver = gameOver)
        refresh(msg) // ✅ No new message here, so old one stays
    }



    fun reset() {
        val n = world.n
        val newWorld = World(n = n, pitProb = 0.2)
        val newController = AgentController(newWorld, KB(n = n))
        // Replace
        // (We can’t reassign 'world' as val; in a full app make ViewModel fields var or wrap in a GameSession)
        // For brevity in the tutorial, we create a fresh VM in Activity on Reset.
    }
}
