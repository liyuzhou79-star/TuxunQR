package com.tuxunqr.android.qr

/**
 * Recently-used create types (v1.0.63): the create page's type row
 * puts the types the user actually generated with most recently in
 * front, so a favourite type is one tap closer. This is a device
 * habit, not a user setting — it stays out of full backups on
 * purpose (same treatment as the create draft).
 *
 * Pure logic, one place: recording, ordering and the stored-string
 * format. The UI only renders [orderedTypes] and reports a
 * successful generation through [recordUse].
 */
object RecentCreateTypes {

    /** How many recent types are remembered at most. */
    const val MAX_RECENT = 3

    /**
     * Record one successful generation of [used]: it moves to the
     * front, duplicates drop out, the list stays capped. Recording
     * the same type twice in a row changes nothing.
     */
    fun recordUse(recent: List<String>, used: String): List<String> =
        (listOf(used) + recent.filterNot { it == used }).take(MAX_RECENT)

    /**
     * The order the type row renders: remembered types first (in
     * recency order, unknown keys dropped, duplicates removed),
     * then every remaining type in its original order. An empty
     * [recent] returns [all] unchanged, element for element.
     */
    fun orderedTypes(all: List<String>, recent: List<String>): List<String> {
        val known = recent.filter { it in all }.distinct()
        if (known.isEmpty()) return all
        return known + all.filterNot { it in known }
    }

    /** Stored form: the keys joined by commas, most recent first. */
    fun toStored(recent: List<String>): String = recent.joinToString(",")

    /**
     * Parse the stored form back. Blank or junk input yields an
     * empty list (the row then renders in its original order);
     * empty segments and duplicates drop out.
     */
    fun parseStored(raw: String?): List<String> =
        raw?.split(',')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?: emptyList()
}
