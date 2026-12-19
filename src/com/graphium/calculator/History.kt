package com.graphium.calculator

import android.content.Context

/** The last calculations, newest first, kept in the app's private preferences. */
object History {
    class Entry(val expression: String, val result: String)

    private const val PREFS = "history"
    private const val KEY = "entries"
    private const val MAX = 50
    private const val SEPARATOR = '\t'

    fun load(context: Context): List<Entry> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "")
            .orEmpty()
            .lines()
            .mapNotNull { line ->
                val parts = line.split(SEPARATOR)
                if (parts.size == 2 && parts[0].isNotEmpty()) Entry(parts[0], parts[1]) else null
            }

    fun add(context: Context, expression: String, result: String) {
        // The same calculation twice in a row is kept once.
        val entries = load(context).toMutableList()
        if (entries.firstOrNull()?.let { it.expression == expression && it.result == result } == true) return
        entries.add(0, Entry(expression, result))
        save(context, entries.take(MAX))
    }

    fun clear(context: Context) = save(context, emptyList())

    private fun save(context: Context, entries: List<Entry>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, entries.joinToString("\n") { "${it.expression}$SEPARATOR${it.result}" })
            .apply()
    }
}
