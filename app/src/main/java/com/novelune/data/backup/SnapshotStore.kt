package com.novelune.data.backup

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID

/** Local app-private snapshots. Files are written atomically; nothing is automatically deleted. */
class SnapshotStore(private val directory: File) {
    data class Snapshot(val id: String, val name: String, val createdAt: Long)

    companion object {
        const val MAX_SNAPSHOTS = 30
        const val MAX_BYTES = 25 * 1024 * 1024
        private const val MAGIC = 0x4E565331
        private val ID = Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")
    }

    private fun fileFor(id: String): File {
        require(ID.matches(id)) { "Invalid snapshot identifier" }
        return File(directory, "$id.snapshot")
    }

    @Synchronized fun create(name: String, json: String, now: Long = System.currentTimeMillis()): Snapshot {
        val cleanName = name.trim().take(80).ifEmpty { "Snapshot" }
        val bytes = json.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_BYTES) { "Snapshot is too large (25 MB maximum)." }
        if (!directory.exists() && !directory.mkdirs()) throw IOException("Could not create snapshot directory")
        // Count corrupt files too: the limit must never result in overwriting or silent deletion.
        check((directory.listFiles()?.count { it.name.endsWith(".snapshot") } ?: 0) < MAX_SNAPSHOTS) {
            "Snapshot limit reached. Delete a snapshot first."
        }
        val snapshot = Snapshot(UUID.randomUUID().toString(), cleanName, now)
        val target = fileFor(snapshot.id)
        val temp = File(directory, "${snapshot.id}.tmp")
        try {
            FileOutputStream(temp).use { file ->
                val output = DataOutputStream(file)
                output.writeInt(MAGIC)
                output.writeUTF(cleanName)
                output.writeLong(now)
                output.writeInt(bytes.size)
                output.write(bytes)
                output.flush()
                file.fd.sync()
            }
            if (!temp.renameTo(target)) throw IOException("Could not save snapshot")
        } finally {
            temp.delete()
        }
        return snapshot
    }

    private fun readHeader(input: DataInputStream, id: String): Pair<Snapshot, Int> {
        if (input.readInt() != MAGIC) throw IOException("Invalid snapshot")
        val name = input.readUTF()
        val timestamp = input.readLong()
        val size = input.readInt()
        if (size !in 0..MAX_BYTES) throw IOException("Invalid snapshot size")
        return Snapshot(id, name, timestamp) to size
    }

    @Synchronized fun list(): List<Snapshot> = directory.listFiles().orEmpty().mapNotNull { file ->
        val id = file.name.removeSuffix(".snapshot")
        if (!file.name.endsWith(".snapshot") || !ID.matches(id)) return@mapNotNull null
        try {
            DataInputStream(FileInputStream(file)).use { input ->
                val (snapshot, size) = readHeader(input, id)
                if (input.available() < size) null
                else snapshot
            }
        } catch (_: Exception) { null }
    }.sortedWith(compareByDescending<Snapshot> { it.createdAt }.thenBy { it.id })

    @Synchronized fun load(id: String): String = DataInputStream(FileInputStream(fileFor(id))).use { input ->
        val (_, size) = readHeader(input, id)
        val bytes = ByteArray(size)
        input.readFully(bytes)
        String(bytes, Charsets.UTF_8)
    }

    @Synchronized fun delete(id: String): Boolean = fileFor(id).delete()
}
