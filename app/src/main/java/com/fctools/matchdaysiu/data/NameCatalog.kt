package com.fctools.matchdaysiu.data

import java.text.Normalizer

/**
 * Custom player display-name overrides + Chinese name resolution.
 * Pure functions only; mirrors harmony `model/NameCatalog.ets` so both apps resolve names identically.
 */
object NameCatalog {

    /** Normalized lookup key: NFKD, strip diacritics, lowercase, separators collapsed to single spaces. */
    fun nameKey(text: String): String {
        val lowered = Normalizer.normalize(text, Normalizer.Form.NFKD)
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .lowercase()
        return lowered.split('-', '\'', '.', '’')
            .joinToString(" ")
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .joinToString(" ")
    }

    fun cleanCustomDisplay(value: String): String =
        value.replace(Regex("[\\r\\n\\t]"), " ").trim().take(24)

    fun customNameFor(overrides: McCustomNameOverrides, id: String, fallback: String): String {
        if (id.isNotEmpty()) {
            val byId = overrides.byId[id]
            if (byId != null && byId.display.isNotEmpty()) return byId.display
        }
        if (fallback.isNotEmpty()) {
            val byAlias = overrides.byAlias[nameKey(fallback)]
            if (byAlias != null && byAlias.display.isNotEmpty()) return byAlias.display
        }
        return ""
    }

    fun putCustomName(
        current: McCustomNameOverrides,
        id: String,
        fallback: String,
        clean: String,
        updatedAt: Long,
    ): McCustomNameOverrides {
        val aliasKey = if (fallback.isNotEmpty()) nameKey(fallback) else ""
        val entry = McCustomNameOverride(
            display = clean,
            updatedAt = updatedAt,
            source = fallback,
            aliasKey = aliasKey,
        )
        val nextById = HashMap(current.byId)
        val nextByAlias = HashMap(current.byAlias)
        if (id.isNotEmpty()) nextById[id] = entry
        if (aliasKey.isNotEmpty()) nextByAlias[aliasKey] = entry
        return McCustomNameOverrides(version = 1, byId = nextById, byAlias = nextByAlias)
    }

    fun removeCustomName(current: McCustomNameOverrides, id: String, fallback: String): McCustomNameOverrides {
        val aliasKey = if (fallback.isNotEmpty()) nameKey(fallback) else ""
        val nextById = HashMap(current.byId)
        val nextByAlias = HashMap(current.byAlias)
        if (id.isNotEmpty()) nextById.remove(id)
        if (aliasKey.isNotEmpty()) nextByAlias.remove(aliasKey)
        return McCustomNameOverrides(version = 1, byId = nextById, byAlias = nextByAlias)
    }

    fun listCustomNames(current: McCustomNameOverrides): List<McCustomNameView> {
        val out = ArrayList<McCustomNameView>()
        val coveredAlias = HashSet<String>()
        for ((id, entry) in current.byId) {
            val alias = entry.aliasKey
            if (alias.isNotEmpty()) coveredAlias.add(alias)
            out.add(
                McCustomNameView(
                    id = id,
                    aliasKey = alias,
                    display = entry.display,
                    source = entry.source,
                    updatedAt = entry.updatedAt,
                )
            )
        }
        for ((aliasKey, entry) in current.byAlias) {
            if (coveredAlias.contains(aliasKey)) continue
            out.add(
                McCustomNameView(
                    id = "",
                    aliasKey = aliasKey,
                    display = entry.display,
                    source = if (entry.source.isNotEmpty()) entry.source else aliasKey,
                    updatedAt = entry.updatedAt,
                )
            )
        }
        out.sortByDescending { it.updatedAt }
        return out
    }

    /** Defensive parse of the persisted JSON; bad entries are dropped instead of breaking the app. */
    fun parseCustomNames(text: String?): McCustomNameOverrides {
        if (text.isNullOrEmpty()) return McCustomNameOverrides()
        return try {
            val parsed = DataRepository.gson.fromJson(text, McCustomNameOverrides::class.java)
                ?: return McCustomNameOverrides()
            val byId = LinkedHashMap<String, McCustomNameOverride>()
            for ((id, entry) in parsed.byId) {
                val clean = cleanCustomDisplay(entry.display)
                if (clean.isNotEmpty()) {
                    byId[id] = McCustomNameOverride(
                        display = clean,
                        updatedAt = entry.updatedAt,
                        source = entry.source,
                        aliasKey = entry.aliasKey,
                    )
                }
            }
            val byAlias = LinkedHashMap<String, McCustomNameOverride>()
            for ((key, entry) in parsed.byAlias) {
                val clean = cleanCustomDisplay(entry.display)
                if (clean.isNotEmpty()) {
                    byAlias[key] = McCustomNameOverride(
                        display = clean,
                        updatedAt = entry.updatedAt,
                        source = entry.source,
                        aliasKey = key,
                    )
                }
            }
            McCustomNameOverrides(version = 1, byId = byId, byAlias = byAlias)
        } catch (e: Exception) {
            McCustomNameOverrides()
        }
    }

    fun canonicalNameFrom(
        text: String,
        overrides: McCustomNameOverrides,
        names: McNamesFile,
        zhNames: McZhNamesFile,
        isZh: Boolean,
    ): String {
        if (text.isEmpty()) return text
        val key = nameKey(text)
        val customAlias = overrides.byAlias[key]
        if (customAlias != null && customAlias.display.isNotEmpty()) return customAlias.display
        if (isZh) {
            val zhHit = (zhNames.aliases ?: emptyMap())[key]
            if (!zhHit.isNullOrEmpty()) return zhHit
        }
        return (names.aliases ?: emptyMap())[key] ?: text
    }

    fun playerNameFrom(
        id: String,
        fallback: String,
        overrides: McCustomNameOverrides,
        names: McNamesFile,
        zhNames: McZhNamesFile,
        isZh: Boolean,
    ): String {
        val custom = customNameFor(overrides, id, fallback)
        if (custom.isNotEmpty()) return custom
        val canonical = canonicalNameFrom(fallback, overrides, names, zhNames, isZh)
        if (isZh) {
            val byId = (zhNames.players ?: emptyMap())[id]
            if (!byId.isNullOrEmpty()) return byId
            val byName = (zhNames.aliases ?: emptyMap())[nameKey(canonical)]
            if (!byName.isNullOrEmpty()) return byName
        }
        val entry = (names.players ?: emptyMap())[id]
        if (entry != null && !entry.name.isNullOrEmpty()) return entry.name ?: canonical
        return canonical
    }

    fun playerShortFrom(
        id: String,
        fallback: String,
        overrides: McCustomNameOverrides,
        names: McNamesFile,
        zhNames: McZhNamesFile,
        isZh: Boolean,
    ): String {
        val custom = customNameFor(overrides, id, fallback)
        if (custom.isNotEmpty()) {
            val parts = custom.split("·")
            return if (parts.size > 1) parts.last() else custom
        }
        val full = playerNameFrom(id, fallback, overrides, names, zhNames, isZh)
        if (isZh) {
            val zh = (zhNames.players ?: emptyMap())[id] ?: (zhNames.aliases ?: emptyMap())[nameKey(full)]
            if (!zh.isNullOrEmpty()) {
                val parts = zh.split("·")
                return if (parts.size > 1) parts.last() else zh
            }
        }
        if (full.length <= 12) return full
        val words = full.split(" ")
        if (words.size > 1 && words.last().length > 1) return words.last()
        return full
    }

    fun coachNameFrom(id: String, fallback: String, zhNames: McZhNamesFile, isZh: Boolean): String {
        if (!isZh || fallback.isEmpty()) return fallback
        val byId = (zhNames.coaches ?: emptyMap())[id]
        if (!byId.isNullOrEmpty()) return byId
        val byName = (zhNames.coaches ?: emptyMap())[nameKey(fallback)]
        return if (byName.isNullOrEmpty()) fallback else byName
    }

    fun clubNameFrom(raw: String, zhNames: McZhNamesFile, isZh: Boolean): String {
        if (!isZh || raw.isEmpty()) return raw
        val key = nameKey(raw)
        val hit = (zhNames.clubs ?: emptyMap())[key]
        if (!hit.isNullOrEmpty()) return hit
        val alias = (zhNames.aliases ?: emptyMap())[key]
        return alias ?: raw
    }
}

/** Persisted custom display-name override for one player (addressable by id and/or normalized alias). */
data class McCustomNameOverride(
    var display: String = "",
    var updatedAt: Long = 0L,
    var source: String = "",
    var aliasKey: String = "",
)

data class McCustomNameOverrides(
    var version: Int = 1,
    var byId: MutableMap<String, McCustomNameOverride> = mutableMapOf(),
    var byAlias: MutableMap<String, McCustomNameOverride> = mutableMapOf(),
)

/** One row of the custom-name management list. */
data class McCustomNameView(
    val id: String,
    val aliasKey: String,
    val display: String,
    val source: String,
    val updatedAt: Long,
)
