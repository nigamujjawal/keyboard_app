package com.uj.desh.keyboard

import android.content.Context
import android.util.Log
import io.github.mightguy.spellcheck.symspell.common.DictionaryItem
import io.github.mightguy.spellcheck.symspell.common.Murmur3HashFunction
import io.github.mightguy.spellcheck.symspell.common.SpellCheckSettings
import io.github.mightguy.spellcheck.symspell.common.Verbosity
import io.github.mightguy.spellcheck.symspell.common.WeightedDamerauLevenshteinDistance
import io.github.mightguy.spellcheck.symspell.impl.InMemoryDataHolder
import io.github.mightguy.spellcheck.symspell.impl.SymSpellCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "SuggestionEngine"

object SuggestionEngine {

    // ─── State ──────────────────────────────────────────────────────────────
    @Volatile private var initialized = false
    @Volatile private var loading     = false

    // ─── SymSpell internals ─────────────────────────────────────────────────
    private lateinit var dataHolder:  InMemoryDataHolder
    private lateinit var spellCheck:  SymSpellCheck

    // ─── Trie for instant prefix completions ────────────────────────────────
    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        var frequency: Double = 0.0
        var isWord: Boolean = false
    }
    private val trieRoot = TrieNode()

    // ────────────────────────────────────────────────────────────────────────
    // Public API
    // ────────────────────────────────────────────────────────────────────────

    /** Call once from Application.onCreate() or from the keyboard service. */
    fun init(context: Context) {
        if (initialized || loading) return
        loading = true
        // Load dictionaries off the main thread so the keyboard never blocks
        CoroutineScope(Dispatchers.IO).launch {
            try {
                buildEngine(context.applicationContext)
                initialized = true
                Log.i(TAG, "✅ SuggestionEngine ready")
            } catch (e: Exception) {
                Log.e(TAG, "❌ SuggestionEngine init failed: ${e.message}", e)
            } finally {
                loading = false
            }
        }
    }

    /**
     * Returns up to 5 suggestions for [text]:
     *   1. Prefix completions sorted by frequency (from both EN + HI dictionaries)
     *   2. SymSpell auto-corrections (edit-distance ≤ 2)
     */
    fun suggest(text: String): List<String> {
        if (!initialized || text.isEmpty()) return emptyList()
        return try {
            val prefix  = findByPrefix(text, limit = 5)
            val correct = symSpellLookup(text, maxEditDistance = 2)
            // Prefix completions first; corrections fill remaining slots
            (prefix + correct).distinct().take(5)
        } catch (e: Exception) {
            Log.w(TAG, "suggest() error: ${e.message}")
            emptyList()
        }
    }

    // ────────────────────────────────────────────────────────────────────────
    // Internal helpers
    // ────────────────────────────────────────────────────────────────────────

    private fun buildEngine(ctx: Context) {
        val settings = SpellCheckSettings.builder()
            .maxEditDistance(2.0)
            .prefixLength(7)
            .build()

        dataHolder = InMemoryDataHolder(settings, Murmur3HashFunction())

        val distance = WeightedDamerauLevenshteinDistance(
            settings.deletionWeight.toDouble(),
            settings.insertionWeight.toDouble(),
            settings.replaceWeight.toDouble(),
            settings.transpositionWeight.toDouble(),
            null
        )
        spellCheck = SymSpellCheck(dataHolder, distance, settings)

        // Load English dictionary
        loadFile(ctx, "frequency_dictionary_en.txt")
        // Load Hindi dictionary
        loadFile(ctx, "frequency_dictionary_hi.txt")

        Log.i(TAG, "Dictionaries loaded into SymSpell + Trie")
    }

    private fun loadFile(ctx: Context, fileName: String) {
        var count = 0
        try {
            ctx.assets.open(fileName).bufferedReader().use { reader ->
                reader.forEachLine { line ->
                    val parts = line.trim().split("\\s+".toRegex())
                    if (parts.size >= 2) {
                        val word  = parts[0]
                        val freq  = parts[1].toDoubleOrNull() ?: return@forEachLine
                        // Feed into SymSpell (for auto-correction)
                        dataHolder.addItem(DictionaryItem(word, freq, -1.0))
                        // Feed into Trie (for instant prefix completions)
                        insertTrie(word, freq)
                        count++
                    }
                }
            }
            Log.i(TAG, "Loaded $count entries from $fileName")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $fileName: ${e.message}")
        }
    }

    // ── Trie ────────────────────────────────────────────────────────────────

    private fun insertTrie(word: String, frequency: Double) {
        if (word.isEmpty()) return
        var node = trieRoot
        for (ch in word.lowercase()) {
            node = node.children.getOrPut(ch) { TrieNode() }
        }
        node.isWord = true
        if (frequency > node.frequency) node.frequency = frequency
    }

    private fun findByPrefix(prefix: String, limit: Int): List<String> {
        var node = trieRoot
        val lc = prefix.lowercase()
        for (ch in lc) {
            node = node.children[ch] ?: return emptyList()
        }
        val results = mutableListOf<Pair<String, Double>>()
        collectWords(node, StringBuilder(lc), results, limit * 4)   // over-collect, then trim
        return results.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    private fun collectWords(
        node: TrieNode,
        path: StringBuilder,
        out: MutableList<Pair<String, Double>>,
        cap: Int
    ) {
        if (out.size >= cap) return
        if (node.isWord) out.add(path.toString() to node.frequency)
        // Visit high-frequency children first for a better early-exit cut-off
        for ((ch, child) in node.children) {
            path.append(ch)
            collectWords(child, path, out, cap)
            path.deleteCharAt(path.length - 1)
            if (out.size >= cap) return
        }
    }

    // ── SymSpell lookup ─────────────────────────────────────────────────────

    private fun symSpellLookup(text: String, maxEditDistance: Int): List<String> {
        return try {
            spellCheck.lookup(text.lowercase(), Verbosity.CLOSEST, maxEditDistance.toDouble())
                ?.map { it.term }
                ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
