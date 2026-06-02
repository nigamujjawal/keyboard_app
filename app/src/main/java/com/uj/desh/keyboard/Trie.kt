package com.uj.desh.keyboard

class Trie {
    private data class Node(
        val children: HashMap<Char, Node> = HashMap(),
        val results: MutableList<PromotedApp> = mutableListOf()
    )

    private val root = Node()

    fun insert(keyword: String, app: PromotedApp) {
        var node = root
        for (ch in keyword.lowercase()) {
            node = node.children.getOrPut(ch) { Node() }
            if (!node.results.contains(app)) {
                node.results.add(app)
            }
        }
    }

    fun search(prefix: String): List<PromotedApp> {
        var node = root
        for (ch in prefix.lowercase()) {
            node = node.children[ch] ?: return emptyList()
        }
        return node.results
    }

    fun clear() {
        root.children.clear()
        root.results.clear()
    }
}