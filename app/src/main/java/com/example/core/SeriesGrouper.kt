package com.example.core

import com.example.data.local.FranchiseEntity
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull

data class SeriesGroup(
    val representative: FranchiseEntity,
    val displayTitle: String,
    val memberIds: List<Long>,
    val totalSizeBytes: Long,
    val hasNewUpdate: Boolean,
    val releaseCount: Int,
    val storageState: String
)

object SeriesGrouper {
    private val json = Json { ignoreUnknownKeys = true }
    private val allowedFormats = setOf("TV", "TV_SHORT", "MOVIE", "SPECIAL", "OVA", "ONA")

    fun buildGroups(
        franchises: List<FranchiseEntity>,
        overrides: Map<Long, Long> = emptyMap()
    ): List<SeriesGroup> {
        if (franchises.isEmpty()) return emptyList()

        val parents = mutableMapOf<Int, Int>()
        val titles = mutableMapOf<Int, String>()
        val prequels = mutableMapOf<Int, MutableSet<Int>>()
        val formats = mutableMapOf<Int, String>()

        fun find(x: Int): Int {
            val p = parents.getOrPut(x) { x }
            if (p != x) parents[x] = find(p)
            return parents[x]!!
        }

        fun join(a: Int, b: Int) {
            parents[find(a)] = find(b)
        }

        for (entry in franchises) {
            val aid = entry.anilistId ?: continue
            find(aid)
            titles[aid] = entry.displayTitle
            val raw = entry.metadataJson ?: continue
            runCatching {
                val obj = json.parseToJsonElement(raw).jsonObject
                formats[aid] = obj["format"]?.jsonPrimitive?.content ?: entry.format ?: "TV"
                val edges = obj["relations"]?.jsonObject?.get("edges")?.jsonArray ?: return@runCatching
                for (edgeEl in edges) {
                    val edge = edgeEl.jsonObject
                    val relation = edge["relationType"]?.jsonPrimitive?.content ?: continue
                    if (relation != "PREQUEL" && relation != "SEQUEL") continue
                    val node = edge["node"]?.jsonObject ?: continue
                    val nid = node["id"]?.jsonPrimitive?.intOrNull ?: continue
                    val nodeFormat = node["format"]?.jsonPrimitive?.content ?: continue
                    if (nodeFormat !in allowedFormats) continue
                    if ((formats[aid] == "ONA") != (nodeFormat == "ONA")) continue
                    formats.putIfAbsent(nid, nodeFormat)
                    join(aid, nid)
                    val t = node["title"]?.jsonObject
                    val nt = t?.get("english")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                        ?: t?.get("romaji")?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                        ?: entry.displayTitle
                    titles.putIfAbsent(nid, nt)
                    val later = if (relation == "PREQUEL") aid else nid
                    val earlier = if (relation == "PREQUEL") nid else aid
                    prequels.getOrPut(later) { mutableSetOf() }.add(earlier)
                }
            }
        }

        val components = mutableMapOf<Int, MutableSet<Int>>()
        parents.keys.forEach { aid -> components.getOrPut(find(aid)) { mutableSetOf() }.add(aid) }

        val grouped = linkedMapOf<String, MutableList<FranchiseEntity>>()
        for (entry in franchises) {
            val key = if (entry.anilistId != null) "p:${find(entry.anilistId)}" else "l:${entry.id}"
            grouped.getOrPut(key) { mutableListOf() }.add(entry)
        }

        val groups = grouped.map { (key, members) ->
            val (rep, title) = if (key.startsWith("p:")) {
                val rootKey = key.removePrefix("p:").toInt()
                val comp = components[rootKey].orEmpty()
                val tv = comp.filter { formats[it] == "TV" || formats[it] == "TV_SHORT" }.toSet()
                val roots = if (tv.isNotEmpty()) {
                    tv.filter { (prequels[it].orEmpty().intersect(tv)).isEmpty() }.ifEmpty { tv.toList() }
                } else {
                    comp.filter { (prequels[it].orEmpty().intersect(comp)).isEmpty() }.ifEmpty { comp.toList() }
                }
                val rootId = roots.minOrNull()
                val r = members.firstOrNull { it.anilistId == rootId } ?: members.minBy { it.id }
                r to (rootId?.let { titles[it] } ?: r.displayTitle)
            } else {
                members.first() to members.first().displayTitle
            }
            SeriesGroup(
                representative = rep,
                displayTitle = title,
                memberIds = members.map { it.id },
                totalSizeBytes = members.sumOf { it.totalSizeBytes },
                hasNewUpdate = members.any { it.hasNewUpdate && it.updateDisposition == "new" },
                releaseCount = members.size,
                storageState = computeStorageState(members)
            )
        }.toMutableList()

        // Apply manual user grouping overrides
        for ((sourceId, targetId) in overrides) {
            val left = groups.firstOrNull { sourceId in it.memberIds } ?: continue
            val right = groups.firstOrNull { targetId in it.memberIds } ?: continue
            if (left === right) continue
            val idx = groups.indexOf(right)
            val combinedMembers = franchises.filter { it.id in (right.memberIds + left.memberIds) }
            groups[idx] = right.copy(
                memberIds = right.memberIds + left.memberIds,
                totalSizeBytes = right.totalSizeBytes + left.totalSizeBytes,
                hasNewUpdate = right.hasNewUpdate || left.hasNewUpdate,
                releaseCount = right.releaseCount + left.releaseCount,
                storageState = computeStorageState(combinedMembers)
            )
            groups.remove(left)
        }
        return groups
    }

    private fun computeStorageState(members: List<FranchiseEntity>): String {
        val onDisk = members.any { it.storageState == "ON_DISK" || it.storageState == "PARTIALLY_ON_DISK" }
        return when {
            onDisk && members.any { it.storageState == "PARTIALLY_ON_DISK" || it.storageState == "WATCHED_REMOVED" } -> "PARTIALLY_ON_DISK"
            onDisk -> "ON_DISK"
            members.any { it.storageState == "WATCHED_REMOVED" } -> "WATCHED_REMOVED"
            else -> "NOT_DOWNLOADED"
        }
    }
}
