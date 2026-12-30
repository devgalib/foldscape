package app.foldscape.data.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import app.foldscape.core.model.Look
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.serialization.builtins.ListSerializer
import java.io.IOException

/** The looks that the user has saved, newest first. Create exactly one per process. */
class LooksRepository(
    context: Context,
) {
    private val store: DataStore<List<Look>> =
        DataStoreFactory.create(
            serializer = JsonSerializer(ListSerializer(Look.serializer()), emptyList()),
            corruptionHandler = ReplaceFileCorruptionHandler { emptyList() },
            produceFile = { context.applicationContext.dataStoreFile("looks.json") },
        )

    val looks: Flow<List<Look>> =
        store.data.catch { error ->
            if (error !is IOException) throw error
            Log.w("LooksRepository", "looks are unreadable", error)
            emit(emptyList())
        }

    suspend fun add(look: Look) = change { looks -> (looks + look).sortedByDescending { it.id } }

    suspend fun rename(
        id: Long,
        name: String,
    ) = change { looks -> looks.map { if (it.id == id) it.copy(name = name.trim()) else it } }

    suspend fun remove(id: Long) = change { looks -> looks.filterNot { it.id == id } }

    private suspend fun change(transform: (List<Look>) -> List<Look>) {
        store.updateData { transform(it) }
    }
}
