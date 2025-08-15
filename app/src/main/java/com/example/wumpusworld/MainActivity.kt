package com.example.wumpusworld
import android.util.Log
import android.graphics.Color
import android.view.View
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.wumpusworld.model.Pos
import com.example.wumpusworld.ui.GameUiState
import com.example.wumpusworld.ui.GameViewModel
import com.example.wumpusworld.ui.GridAdapter
import android.widget.Button
import android.widget.TextView




class MainActivity : AppCompatActivity() {

    private val vm: GameViewModel by viewModels()
    private lateinit var adapter: GridAdapter
    private lateinit var grid: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        grid = findViewById<RecyclerView>(R.id.grid)
        val msg = findViewById<TextView>(R.id.txtMsg)
        val btnAuto = findViewById<Button>(R.id.btnAuto)
        val btnLeft = findViewById<Button>(R.id.btnLeft)
        val btnRight = findViewById<Button>(R.id.btnRight)
        val btnShoot = findViewById<Button>(R.id.btnShoot)
        val btnReset = findViewById<Button>(R.id.btnReset)

        grid.layoutManager = GridLayoutManager(this, 4)

        adapter = GridAdapter(4) { pos: Pos -> vm.onCellClicked(pos) }
        grid.adapter = adapter

        vm.ui.observe(this, Observer { ui ->
            render(ui, msg)
        })

        btnAuto.setOnClickListener { vm.autoStep() }
        btnLeft.setOnClickListener { vm.onTurnLeft() }
        btnRight.setOnClickListener { vm.onTurnRight() }
        btnShoot.setOnClickListener { vm.onShoot() }
        btnReset.setOnClickListener { recreate() } // simplest reset
    }

    private fun render(ui: GameUiState, msgView: TextView) {
        msgView.text = ui.message
        adapter.submitList(ui.grid)
        if (ui.gameOver) {
            msgView.textSize = 32f
            msgView.setBackgroundColor(Color.parseColor("#AA000000"))
            msgView.bringToFront()
            grid.visibility = View.GONE
        } else {
            msgView.textSize = 20f
            msgView.setBackgroundColor(Color.TRANSPARENT)
            grid.visibility = View.VISIBLE
        }

        Log.d("Wumpus", "Message: ${ui.message}")

    }
}
