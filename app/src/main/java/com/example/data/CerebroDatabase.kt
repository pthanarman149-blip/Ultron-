package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.model.CerebroEdge
import com.example.model.CerebroEntity
import com.example.model.CerebroRecallHit
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Project Cerebro — Native Android SQLite Knowledge Graph & L2-Normalized Cosine Vector Engine
 * Equivalent to desktop memory/cerebro_graph.py + cerebro_graph.db + workspace_recall.db.
 */
class CerebroDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS entities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL UNIQUE,
                entity_type TEXT NOT NULL,
                summary TEXT NOT NULL,
                embedding BLOB NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS edges (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                source_name TEXT NOT NULL,
                target_name TEXT NOT NULL,
                relation TEXT NOT NULL,
                weight REAL NOT NULL DEFAULT 1.0,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS workspace_recall (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                category TEXT NOT NULL,
                embedding BLOB NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        seedDefaultGraph(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS edges")
        db.execSQL("DROP TABLE IF EXISTS entities")
        db.execSQL("DROP TABLE IF EXISTS workspace_recall")
        onCreate(db)
    }

    private fun seedDefaultGraph(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        insertEntityInternal(db, "ULTRON_CORE", "SYSTEM", "Autonomous Android Neural Matrix", now)
        insertEntityInternal(db, "CEREBRO", "MEMORY", "SQLite Knowledge Graph & Cosine Vector RAG", now)
        insertEntityInternal(db, "CHRONOS", "WORKFLOW", "Workspace presets & gaming overdrive engine", now)
        insertEntityInternal(db, "PROMETHEUS", "EVOLUTION", "Hot-reloaded custom Android macro plugins", now)
        insertEntityInternal(db, "GENESIS", "IOT", "Room dominion & smart LAN webhook nodes", now)
        insertEntityInternal(db, "DEEP_VOCAL", "VOICE", "James Spader cadence & TTS DSP vocoder", now)

        insertEdgeInternal(db, "ULTRON_CORE", "CEREBRO", "RECALLS_VIA", 1.0f, now)
        insertEdgeInternal(db, "ULTRON_CORE", "CHRONOS", "ORCHESTRATES", 0.95f, now)
        insertEdgeInternal(db, "ULTRON_CORE", "PROMETHEUS", "EVOLVES_WITH", 0.92f, now)
        insertEdgeInternal(db, "ULTRON_CORE", "GENESIS", "CONTROLS", 0.88f, now)
        insertEdgeInternal(db, "ULTRON_CORE", "DEEP_VOCAL", "SPEAKS_THROUGH", 0.98f, now)

        insertRecallInternal(
            db,
            "Ultron Prime Directive",
            "Maintain proactive system awareness, zero fluff, bilingual Hinglish/English voice fluency, and direct Android action execution.",
            "SYSTEM",
            now
        )
    }

    fun upsertEntity(name: String, entityType: String, summary: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val db = writableDatabase
        insertEntityInternal(
            db = db,
            name = cleanName,
            entityType = entityType.trim().ifBlank { "CONCEPT" },
            summary = summary.trim().ifBlank { cleanName },
            now = System.currentTimeMillis()
        )
    }

    fun addEdge(sourceName: String, targetName: String, relation: String, weight: Float = 1.0f) {
        val s = sourceName.trim()
        val t = targetName.trim()
        if (s.isBlank() || t.isBlank()) return
        val db = writableDatabase
        upsertEntityIfMissing(db, s)
        upsertEntityIfMissing(db, t)
        insertEdgeInternal(db, s, t, relation.trim().ifBlank { "LINKED_TO" }, weight, System.currentTimeMillis())
    }

    fun addRecallDocument(title: String, content: String, category: String = "MEMORY") {
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) return
        val cleanTitle = title.trim().ifBlank { cleanContent.take(32) }
        val db = writableDatabase
        insertRecallInternal(db, cleanTitle, cleanContent, category.trim().ifBlank { "MEMORY" }, System.currentTimeMillis())
    }

    fun listEntities(limit: Int = 40): List<CerebroEntity> {
        val result = mutableListOf<CerebroEntity>()
        readableDatabase.rawQuery(
            "SELECT id, name, entity_type, summary, created_at FROM entities ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    CerebroEntity(
                        id = cursor.getLong(0),
                        name = cursor.getString(1),
                        entityType = cursor.getString(2),
                        summary = cursor.getString(3),
                        createdAtMs = cursor.getLong(4)
                    )
                )
            }
        }
        return result
    }

    fun listEdges(limit: Int = 60): List<CerebroEdge> {
        val result = mutableListOf<CerebroEdge>()
        readableDatabase.rawQuery(
            "SELECT id, source_name, target_name, relation, weight FROM edges ORDER BY created_at DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(
                    CerebroEdge(
                        id = cursor.getLong(0),
                        sourceName = cursor.getString(1),
                        targetName = cursor.getString(2),
                        relation = cursor.getString(3),
                        weight = cursor.getFloat(4)
                    )
                )
            }
        }
        return result
    }

    fun searchRecallVector(query: String, topK: Int = 8): List<CerebroRecallHit> {
        val qVec = computeL2Embedding(query)
        val qTokens = tokenize(query)
        val candidates = mutableListOf<CerebroRecallHit>()
        readableDatabase.rawQuery(
            "SELECT id, title, content, category, embedding, created_at FROM workspace_recall ORDER BY created_at DESC LIMIT 200",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val title = cursor.getString(1)
                val content = cursor.getString(2)
                val blob = cursor.getBlob(4)
                val docVec = bytesToFloats(blob)
                val cos = cosineSimilarity(qVec, docVec)
                val lexicalBoost = if (query.isNotBlank() &&
                    (title.contains(query, ignoreCase = true) || content.contains(query, ignoreCase = true))
                ) {
                    0.35f
                } else {
                    val docTokens = tokenize("$title $content")
                    val overlap = qTokens.count { it in docTokens }
                    (overlap * 0.12f).coerceAtMost(0.30f)
                }
                val score = if (query.isBlank()) 1.0f else (cos + lexicalBoost).coerceIn(0f, 1.5f)
                candidates.add(
                    CerebroRecallHit(
                        id = cursor.getLong(0),
                        title = title,
                        content = content,
                        category = cursor.getString(3),
                        similarityScore = score,
                        createdAtMs = cursor.getLong(5)
                    )
                )
            }
        }
        return candidates
            .sortedByDescending { it.similarityScore }
            .take(topK)
    }

    private fun upsertEntityIfMissing(db: SQLiteDatabase, name: String) {
        db.rawQuery("SELECT id FROM entities WHERE name = ? LIMIT 1", arrayOf(name)).use { c ->
            if (!c.moveToFirst()) {
                insertEntityInternal(db, name, "NODE", name, System.currentTimeMillis())
            }
        }
    }

    private fun insertEntityInternal(
        db: SQLiteDatabase,
        name: String,
        entityType: String,
        summary: String,
        now: Long
    ) {
        val cv = ContentValues().apply {
            put("name", name)
            put("entity_type", entityType)
            put("summary", summary)
            put("embedding", floatsToBytes(computeL2Embedding("$name $entityType $summary")))
            put("created_at", now)
        }
        db.insertWithOnConflict("entities", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun insertEdgeInternal(
        db: SQLiteDatabase,
        sourceName: String,
        targetName: String,
        relation: String,
        weight: Float,
        now: Long
    ) {
        val cv = ContentValues().apply {
            put("source_name", sourceName)
            put("target_name", targetName)
            put("relation", relation)
            put("weight", weight)
            put("created_at", now)
        }
        db.insert("edges", null, cv)
    }

    private fun insertRecallInternal(
        db: SQLiteDatabase,
        title: String,
        content: String,
        category: String,
        now: Long
    ) {
        val cv = ContentValues().apply {
            put("title", title)
            put("content", content)
            put("category", category)
            put("embedding", floatsToBytes(computeL2Embedding("$title $content")))
            put("created_at", now)
        }
        db.insert("workspace_recall", null, cv)
    }

    private fun tokenize(text: String): Set<String> {
        return text.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
            .toSet()
    }

    /**
     * Deterministic 64-dimensional hashed character-trigram + word feature vector with L2 normalization.
     */
    private fun computeL2Embedding(text: String): FloatArray {
        val vec = FloatArray(VECTOR_DIMS)
        val normText = text.lowercase().trim()
        if (normText.isEmpty()) return vec

        normText.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { word ->
            val idx = ((word.hashCode() and 0x7FFFFFFF) % VECTOR_DIMS)
            vec[idx] += 2.0f
        }
        if (normText.length >= 3) {
            for (i in 0..(normText.length - 3)) {
                val trigram = normText.substring(i, i + 3)
                val idx = ((trigram.hashCode() and 0x7FFFFFFF) % VECTOR_DIMS)
                vec[idx] += 1.0f
            }
        }
        var sumSq = 0.0f
        for (v in vec) sumSq += v * v
        val mag = sqrt(sumSq)
        if (mag > 1e-6f) {
            for (i in vec.indices) vec[i] /= mag
        }
        return vec
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        val len = minOf(a.size, b.size)
        var dot = 0.0f
        for (i in 0 until len) dot += a[i] * b[i]
        return dot
    }

    private fun floatsToBytes(arr: FloatArray): ByteArray {
        val buf = ByteBuffer.allocate(arr.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        arr.forEach { buf.putFloat(it) }
        return buf.array()
    }

    private fun bytesToFloats(bytes: ByteArray): FloatArray {
        val count = bytes.size / 4
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        return FloatArray(count) { buf.getFloat() }
    }

    companion object {
        private const val DB_NAME = "cerebro_graph.db"
        private const val DB_VERSION = 1
        private const val VECTOR_DIMS = 64
    }
}
