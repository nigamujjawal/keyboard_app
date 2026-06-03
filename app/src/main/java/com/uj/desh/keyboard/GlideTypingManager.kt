package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.sqrt
import kotlin.math.abs

/**
 * GlideTypingManager — converts a finger swipe path into word candidates.
 *
 * Fixed issues vs previous version:
 * - Coordinate space: keyPositions must be in the SAME coordinate space as touch points.
 *   Both must be relative to the same parent Box (the inner keyboard Box).
 * - Minimum points check reduced to 2 (was 4 — too strict for short words).
 * - Added debug logging to diagnose empty results.
 */
class GlideTypingManager(private val context: Context) {

    private val touchPoints = mutableListOf<Offset>()
    private var keyPositions: Map<String, Rect> = emptyMap()

    fun updateKeyPositions(positions: Map<String, Rect>) {
        keyPositions = HashMap(positions) // snapshot
        Log.d("GlideTyping", "Key positions updated: ${positions.size} keys")
    }

    fun startGlide(start: Offset) {
        touchPoints.clear()
        touchPoints.add(start)
    }

    fun addPoint(point: Offset) {
        touchPoints.add(point)
    }

    fun finishGlide(limit: Int = 5): List<String> {
        Log.d("GlideTyping", "finishGlide: ${touchPoints.size} points, ${keyPositions.size} keys")
        if (touchPoints.size < 2) return emptyList()
        if (keyPositions.isEmpty()) {
            Log.w("GlideTyping", "keyPositions is EMPTY — coordinate space not set up yet")
            return emptyList()
        }
        val keySequence = extractKeySequence()
        Log.d("GlideTyping", "Key sequence: '$keySequence'")
        if (keySequence.length < 2) return emptyList()
        val results = scoreCandidates(keySequence, limit)
        Log.d("GlideTyping", "Candidates: $results")
        return results
    }

    fun clearPath() { touchPoints.clear() }

    fun getPathPoints(): List<Offset> = touchPoints.toList()

    // ── Key sequence extraction ───────────────────────────────────────────────

    private fun extractKeySequence(): String {
        if (keyPositions.isEmpty()) return ""
        val sb = StringBuilder()
        var lastKey = ""
        for (pt in touchPoints) {
            val nearest = nearestKey(pt) ?: continue
            if (nearest != lastKey) {
                sb.append(nearest)
                lastKey = nearest
            }
        }
        return sb.toString().lowercase()
    }

    private fun nearestKey(pt: Offset): String? {
        var best: String? = null
        var bestDist = Float.MAX_VALUE
        for ((key, rect) in keyPositions) {
            if (key.length != 1) continue
            val cx = rect.left + rect.width / 2f
            val cy = rect.top + rect.height / 2f
            val d = dist(pt.x, pt.y, cx, cy)
            if (d < bestDist) { bestDist = d; best = key }
        }
        return best
    }

    // ── Scoring ───────────────────────────────────────────────────────────────

    private fun scoreCandidates(keySeq: String, limit: Int): List<String> {
        val firstChar = keySeq.first()
        val lastChar  = keySeq.last()
        val secondChar = if (keySeq.length > 1) keySeq[1] else null
        val secondLastChar = if (keySeq.length > 2) keySeq[keySeq.length - 2] else null

        fun collapseDuplicates(s: String): String {
            if (s.isEmpty()) return ""
            val sb = StringBuilder()
            var last = s[0]
            sb.append(last)
            for (i in 1 until s.length) {
                val c = s[i]
                if (c != last) {
                    sb.append(c)
                    last = c
                }
            }
            return sb.toString()
        }

        fun keyCenter(c: Char): Offset? {
            val rect = keyPositions[c.toString()] ?: return null
            return Offset(rect.left + rect.width / 2f, rect.top + rect.height / 2f)
        }

        fun wordPath(word: String): List<Offset>? =
            word.map { keyCenter(it) ?: return null }

        fun normalize(path: List<Offset>): List<Offset> {
            if (path.size < 2) return path
            val minX = path.minOf { it.x }; val maxX = path.maxOf { it.x }
            val minY = path.minOf { it.y }; val maxY = path.maxOf { it.y }
            val rx = (maxX - minX).coerceAtLeast(1f)
            val ry = (maxY - minY).coerceAtLeast(1f)
            return path.map { Offset((it.x - minX) / rx, (it.y - minY) / ry) }
        }

        fun resample(path: List<Offset>, n: Int): List<Offset> {
            if (path.size <= 1) return List(n) { path.firstOrNull() ?: Offset.Zero }
            val totalLen = (1 until path.size).sumOf {
                dist(path[it - 1], path[it]).toDouble()
            }.toFloat()
            if (totalLen < 0.001f) return List(n) { path.first() }
            val step = totalLen / (n - 1)
            val result = mutableListOf(path.first())
            var accumulated = 0f
            var i = 1
            while (result.size < n && i < path.size) {
                val segLen = dist(path[i - 1], path[i])
                val needed = step * result.size - accumulated
                if (segLen >= needed) {
                    val t = needed / segLen
                    result.add(lerp(path[i - 1], path[i], t))
                    accumulated += needed
                } else {
                    accumulated += segLen
                    i++
                }
            }
            while (result.size < n) result.add(path.last())
            return result
        }

        val N = 16
        val touchNorm = normalize(resample(touchPoints, N))

        data class Candidate(val word: String, val score: Float)
        val results = mutableListOf<Candidate>()
        val wordList = DictionaryData.frequencyList
        val maxFreq = wordList.size.toFloat()

        wordList.forEachIndexed { idx, word ->
            val w = word.lowercase()
            if (w.length < 2) return@forEachIndexed
            
            // Tolerance matching for first and last character
            val firstMatched = w.first() == firstChar || (secondChar != null && w.first() == secondChar)
            val lastMatched = w.last() == lastChar || (secondLastChar != null && w.last() == secondLastChar)
            if (!firstMatched || !lastMatched) return@forEachIndexed

            // Subsequence check (collapsing adjacent duplicates in candidate word)
            val collapsedWord = collapseDuplicates(w)
            var seqIdx = 0
            for (ch in collapsedWord) {
                val found = keySeq.indexOf(ch, seqIdx)
                if (found == -1) return@forEachIndexed
                seqIdx = found + 1
            }

            val wPath = wordPath(w) ?: return@forEachIndexed
            val wNorm = normalize(resample(wPath, N))

            var msd = 0f
            for (k in 0 until N) msd += dist(touchNorm[k], wNorm[k])
            msd /= N

            val shapeScore = 1f / (1f + msd * 3f)
            val freqScore  = (maxFreq - idx) / maxFreq
            val lenRatio   = w.length.toFloat() / keySeq.length.coerceAtLeast(1)
            val lenScore   = 1f / (1f + abs(1f - lenRatio))

            results.add(Candidate(word, shapeScore * 0.6f + freqScore * 0.25f + lenScore * 0.15f))
        }

        return results.sortedByDescending { it.score }.take(limit).map { it.word }
    }

    private fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float {
        val dx = ax - bx; val dy = ay - by
        return sqrt(dx * dx + dy * dy)
    }
    private fun dist(a: Offset, b: Offset) = dist(a.x, a.y, b.x, b.y)
    private fun lerp(a: Offset, b: Offset, t: Float) =
        Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}