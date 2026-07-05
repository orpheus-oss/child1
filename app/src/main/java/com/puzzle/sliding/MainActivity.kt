package com.puzzle.sliding

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity(), PuzzleView.PuzzleListener {

    private lateinit var puzzleView: PuzzleView
    private lateinit var tvMoves: TextView
    private lateinit var tvBest: TextView
    private lateinit var btnShuffle: Button
    private lateinit var btnHint: Button

    private var bestScore: Int = Int.MAX_VALUE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        puzzleView = findViewById(R.id.puzzleView)
        tvMoves = findViewById(R.id.tvMoves)
        tvBest = findViewById(R.id.tvBest)
        btnShuffle = findViewById(R.id.btnShuffle)
        btnHint = findViewById(R.id.btnHint)

        // Load image from assets
        val bitmap = loadBitmapFromAssets("child.jpg")
        puzzleView.setPuzzleImage(bitmap)
        puzzleView.setListener(this)

        btnShuffle.setOnClickListener {
            puzzleView.shuffle()
            tvMoves.text = "이동: 0"
        }

        btnHint.setOnClickListener {
            puzzleView.showHint()
        }

        // Auto shuffle on start
        puzzleView.post {
            puzzleView.shuffle()
        }
    }

    private fun loadBitmapFromAssets(filename: String): Bitmap {
        return assets.open(filename).use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }

    override fun onMovesChanged(moves: Int) {
        tvMoves.text = "이동: $moves"
    }

    override fun onPuzzleSolved(moves: Int) {
        if (moves < bestScore) {
            bestScore = moves
            tvBest.text = "최고: $bestScore"
            tvBest.visibility = View.VISIBLE
        }

        AlertDialog.Builder(this)
            .setTitle("🎉 완성!")
            .setMessage("${moves}번 만에 퍼즐을 완성했어요!\n\n${getBadge(moves)}")
            .setPositiveButton("다시 하기") { _, _ ->
                puzzleView.shuffle()
                tvMoves.text = "이동: 0"
            }
            .setNegativeButton("계속 보기", null)
            .show()
    }

    private fun getBadge(moves: Int): String = when {
        moves <= 40  -> "⭐⭐⭐ 천재!"
        moves <= 80  -> "⭐⭐ 잘했어요!"
        moves <= 120 -> "⭐ 완성!"
        else         -> "👍 수고했어요!"
    }
}
