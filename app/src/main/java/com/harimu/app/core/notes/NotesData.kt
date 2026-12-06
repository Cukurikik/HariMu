package com.harimu.app.core.notes

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Catatan lokal (G2-I, S-2) — grup baru "Produktivitas".
 *
 * Sepenuhnya lokal (Room v7): tanpa akun, tanpa kunci, tanpa jaringan.
 * `pinned` disimpan sebagai INTEGER 0/1 (Room tidak punya kolom BOOLEAN).
 */
@Entity(
    tableName = "notes",
    indices = [Index(value = ["pinned", "updatedAt"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String = "",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Tugas lokal (G2-I, S-2).
 *
 * `dueAt` null berarti tanpa tenggat; `remind` hanya bermakna bila `dueAt`
 * terisi (pengingat dijadwalkan tepat pada `dueAt` lewat WorkManager).
 * `priority`: 0 rendah, 1 normal, 2 tinggi. `completedAt` null bila belum
 * selesai — diisi saat `done` berubah false → true, dikosongkan sebaliknya.
 */
@Entity(
    tableName = "todos",
    indices = [
        Index(value = ["done", "dueAt"]),
        Index(value = ["createdAt"])
    ]
)
data class TodoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val detail: String = "",
    val dueAt: Long? = null,
    val remind: Boolean = false,
    val done: Boolean = false,
    val priority: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun count(): Int
}

@Dao
interface TodosDao {
    /**
     * Belum selesai dulu; di dalamnya yang bertenggat dulu (null terakhir),
     * lalu yang terbaru dibuat; yang sudah selesai paling bawah.
     */
    @Query(
        "SELECT * FROM todos ORDER BY done ASC, " +
            "CASE WHEN dueAt IS NULL THEN 1 ELSE 0 END, dueAt ASC, createdAt DESC"
    )
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT * FROM todos WHERE id = :id")
    suspend fun getById(id: Long): TodoEntity?

    @Insert
    suspend fun insert(todo: TodoEntity): Long

    @Update
    suspend fun update(todo: TodoEntity)

    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM todos")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM todos WHERE done = 0")
    suspend fun countUndone(): Int
}
