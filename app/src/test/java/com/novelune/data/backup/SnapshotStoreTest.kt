package com.novelune.data.backup

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SnapshotStoreTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun createListLoadAndDelete() {
        val store = SnapshotStore(folder.newFolder())
        val first = store.create("First", "{\"hello\":\"é\"}", 1)
        val second = store.create("Second", "{}", 2)
        assertEquals(listOf(second, first), store.list())
        assertEquals("{\"hello\":\"é\"}", store.load(first.id))
        assertTrue(store.delete(first.id))
        assertEquals(listOf(second), store.list())
    }

    @Test fun unsafeIdsAreRejected() {
        val store = SnapshotStore(folder.newFolder())
        try { store.delete("../other"); fail("expected rejection") }
        catch (_: IllegalArgumentException) { }
    }

    @Test fun truncatedSnapshotIsNotListedOrLoaded() {
        val dir = folder.newFolder()
        val store = SnapshotStore(dir)
        val snapshot = store.create("Name", "{\"books\":[]}")
        val file = dir.resolve("${snapshot.id}.snapshot")
        file.writeBytes(file.readBytes().dropLast(2).toByteArray())
        assertTrue(store.list().isEmpty())
        try { store.load(snapshot.id); fail("expected EOF") }
        catch (_: java.io.EOFException) { }
    }

    @Test fun limitNeverDeletesExistingSnapshots() {
        val store = SnapshotStore(folder.newFolder())
        repeat(SnapshotStore.MAX_SNAPSHOTS) { store.create("Snapshot $it", "{}") }
        try { store.create("Extra", "{}"); fail("expected limit") }
        catch (_: IllegalStateException) { }
        assertEquals(SnapshotStore.MAX_SNAPSHOTS, store.list().size)
    }
}
