package com.puzzle.sliding

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.abs
import kotlin.math.min

class PuzzleView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    interface PuzzleListener {
        fun onMovesChanged(moves: Int)
        fun onPuzzleSolved(moves: Int)
    }

    companion object {
        const val SIZE = 4
        const val TOTAL = SIZE * SIZE
        const val EMPTY = TOTAL - 1  // 15 = empty tile index value
    }

    // ── State ────────────────────────────────────────────────────────────────
    private val board = IntArray(TOTAL) { it }  // board[position] = tileValue
    private var emptyPos = TOTAL - 1            // position of empty cell
    private var moves = 0
    private var isSolved = false

    // ── Drawing ──────────────────────────────────────────────────────────────
    private var fullBitmap: Bitmap? = null
    private val tiles = arrayOfNulls<Bitmap>(TOTAL)  // pre-cut tile bitmaps
    private val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 36f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }
    private val bgPaint = Paint().apply {
        color = Color.parseColor("#1A1A2E")
    }
    private val emptyPaint = Paint().apply {
        color = Color.parseColor("#0D0D1A")
    }
    private val cornerRadius = 12f

    // ── Animation ────────────────────────────────────────────────────────────
    private var animatingPos: Int = -1
    private var animOffsetX: Float = 0f
    private var animOffsetY: Float = 0f
    private var isAnimating = false

    // ── Hint ─────────────────────────────────────────────────────────────────
    private var hintPos: Int = -1
    private var hintAlpha: Float = 0f

    // ── Layout ───────────────────────────────────────────────────────────────
    private var tileSize = 0
    private var boardLeft = 0f
    private var boardTop = 0f
    private var listener: PuzzleListener? = null

    // ── Public API ───────────────────────────────────────────────────────────

    fun setPuzzleImage(bitmap: Bitmap) {
        // Center-crop to square
        val side = min(bitmap.width, bitmap.height)
        val x = (bitmap.width - side) / 2
        val y = (bitmap.height - side) / 2
        fullBitmap = Bitmap.createBitmap(bitmap, x, y, side, side)
        rebuildTiles()
        invalidate()
    }

    fun setListener(l: PuzzleListener) { listener = l }

    fun shuffle() {
        if (isAnimating) return
        isSolved = false
        hintPos = -1
        // Reset to solved state first
        for (i in 0 until TOTAL) board[i] = i
        emptyPos = TOTAL - 1

        // Make 200 random valid moves (guaranteed solvable)
        repeat(200) {
            val neighbors = validNeighbors(emptyPos)
            val target = neighbors.random()
            board[emptyPos] = board[target]
            board[target] = EMPTY
            emptyPos = target
        }
        moves = 0
        listener?.onMovesChanged(0)
        invalidate()
    }

    fun showHint() {
        if (isSolved || isAnimating) return
        // Find the tile that is most "wrong" and adjacent to empty
        val neighbors = validNeighbors(emptyPos)
        // Pick first neighbor that isn't in its correct spot
        hintPos = neighbors.firstOrNull { pos -> board[pos] != pos } ?: neighbors.first()
        hintAlpha = 1f
        animateHintFade()
    }

    // ── Touch ─────────────────────────────────────────────────────────────────

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_UP) return true
        if (isAnimating || isSolved) return true

        val col = ((event.x - boardLeft) / tileSize).toInt()
        val row = ((event.y - boardTop) / tileSize).toInt()
        if (col < 0 || col >= SIZE || row < 0 || row >= SIZE) return true

        val touchedPos = row * SIZE + col
        if (touchedPos == emptyPos) return true

        // Find if touched tile is in same row or column as empty
        val emptyRow = emptyPos / SIZE
        val emptyCol = emptyPos % SIZE
        val touchRow = touchedPos / SIZE
        val touchCol = touchedPos % SIZE

        when {
            touchRow == emptyRow -> slideLine(
                from = touchedPos,
                step = if (touchCol < emptyCol) 1 else -1,
                count = abs(emptyCol - touchCol)
            )
            touchCol == emptyCol -> slideLine(
                from = touchedPos,
                step = if (touchRow < emptyRow) SIZE else -SIZE,
                count = abs(emptyRow - touchRow)
            )
        }
        return true
    }

    /** Slide multiple tiles in a line toward the empty space */
    private fun slideLine(from: Int, step: Int, count: Int) {
        var pos = from
        repeat(count) {
            val next = pos + step
            board[emptyPos] = board[pos]
            board[pos] = EMPTY
            emptyPos = pos
            pos = next
            moves++
        }
        listener?.onMovesChanged(moves)
        hintPos = -1
        animateTileSlide(from, step * count)
        checkSolved()
    }

    private fun animateTileSlide(fromPos: Int, totalStep: Int) {
        // Simple: just trigger invalidate quickly (no complex per-tile anim)
        invalidate()
    }

    private fun animateHintFade() {
        val anim = ValueAnimator.ofFloat(1f, 0f).apply {
            duration = 800
            interpolator = DecelerateInterpolator()
            addUpdateListener { va ->
                hintAlpha = va.animatedValue as Float
                invalidate()
            }
        }
        anim.start()
    }

    // ── Drawing ───────────────────────────────────────────────────────────────

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val padding = 16
        val boardSize = min(w, h) - padding * 2
        tileSize = boardSize / SIZE
        boardLeft = (w - boardSize) / 2f
        boardTop = (h - boardSize) / 2f
        rebuildTiles()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (tileSize == 0) return

        // Background
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val ts = tileSize.toFloat()

        for (pos in 0 until TOTAL) {
            val tileValue = board[pos]
            val col = pos % SIZE
            val row = pos / SIZE
            val left = boardLeft + col * ts
            val top = boardTop + row * ts

            if (tileValue == EMPTY) {
                // Draw empty cell
                val rect = RectF(left + 3f, top + 3f, left + ts - 3f, top + ts - 3f)
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, emptyPaint)
                continue
            }

            val tileBmp = tiles[tileValue]
            val rect = RectF(left + 3f, top + 3f, left + ts - 3f, top + ts - 3f)

            if (tileBmp != null) {
                // Clip to rounded rect
                canvas.save()
                val clipPath = Path()
                clipPath.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
                canvas.clipPath(clipPath)
                canvas.drawBitmap(tileBmp, null, rect, tilePaint)
                canvas.restore()
            } else {
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, Paint().apply {
                    color = Color.GRAY
                })
            }

            // Border
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

            // Hint highlight
            if (pos == hintPos && hintAlpha > 0f) {
                val hintPaint = Paint().apply {
                    color = Color.argb((hintAlpha * 120).toInt(), 255, 220, 0)
                    style = Paint.Style.FILL
                }
                canvas.save()
                val clipPath = Path()
                clipPath.addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
                canvas.clipPath(clipPath)
                canvas.drawRect(rect, hintPaint)
                canvas.restore()
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun rebuildTiles() {
        val bmp = fullBitmap ?: return
        if (tileSize == 0) return

        val srcSize = bmp.width / SIZE
        for (i in 0 until TOTAL - 1) {
            val srcCol = i % SIZE
            val srcRow = i / SIZE
            val src = Bitmap.createBitmap(bmp, srcCol * srcSize, srcRow * srcSize, srcSize, srcSize)
            tiles[i] = Bitmap.createScaledBitmap(src, tileSize - 6, tileSize - 6, true)
            src.recycle()
        }
        tiles[TOTAL - 1] = null  // empty tile
    }

    private fun validNeighbors(pos: Int): List<Int> {
        val row = pos / SIZE
        val col = pos % SIZE
        val result = mutableListOf<Int>()
        if (row > 0) result.add(pos - SIZE)
        if (row < SIZE - 1) result.add(pos + SIZE)
        if (col > 0) result.add(pos - 1)
        if (col < SIZE - 1) result.add(pos + 1)
        return result
    }

    private fun checkSolved() {
        if ((0 until TOTAL).all { board[it] == it }) {
            isSolved = true
            listener?.onPuzzleSolved(moves)
        }
    }
}
