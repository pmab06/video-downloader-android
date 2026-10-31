package com.pmab06.videodownloader

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class State { QUEUED, PREPARING, DOWNLOADING, PROCESSING, DONE, FAILED, CANCELED;

    val active get() = this == QUEUED || this == PREPARING || this == DOWNLOADING || this == PROCESSING
}

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val kind: Kind,
    val quality: Quality = Quality.BEST,
    val state: State = State.QUEUED,
    val progress: Float = 0f,
    val title: String? = null,
    val message: String? = null,
    val uri: String? = null,
    val folder: String? = null,
    /** Site em que o usuário precisa entrar para este download funcionar. */
    val loginSite: Cookies.Site? = null,
    val time: Long = System.currentTimeMillis(),
)

/** Fila compartilhada entre o serviço de download e a tela; os concluídos ficam no histórico. */
object Downloads {
    private const val HISTORY_SIZE = 40
    private val _tasks = MutableStateFlow<List<Task>>(emptyList())
    val tasks: StateFlow<List<Task>> = _tasks.asStateFlow()
    private var loaded = false

    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val json = Settings(context).history ?: return
        val restored = runCatching {
            val array = JSONArray(json)
            (0 until array.length()).map { fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
        _tasks.update { current -> current + restored.filter { r -> current.none { it.id == r.id } } }
    }

    fun get(id: String): Task? = _tasks.value.firstOrNull { it.id == id }

    fun add(task: Task) = _tasks.update { listOf(task) + it }

    fun update(context: Context, id: String, transform: (Task) -> Task) {
        _tasks.update { list -> list.map { if (it.id == id) transform(it) else it } }
        if (get(id)?.state?.active == false) save(context)
    }

    fun remove(context: Context, id: String) {
        _tasks.update { list -> list.filterNot { it.id == id } }
        save(context)
    }

    fun clearFinished(context: Context) {
        _tasks.update { list -> list.filter { it.state.active } }
        save(context)
    }

    private fun save(context: Context) {
        val finished = _tasks.value.filter { it.state == State.DONE || it.state == State.FAILED }.take(HISTORY_SIZE)
        Settings(context).history = JSONArray(finished.map(::toJson)).toString()
    }

    private fun toJson(t: Task) = JSONObject()
        .put("id", t.id).put("url", t.url).put("kind", t.kind.name).put("quality", t.quality.name)
        .put("state", t.state.name).put("title", t.title).put("message", t.message)
        .put("uri", t.uri).put("folder", t.folder).put("time", t.time).put("login", t.loginSite?.name)

    private fun fromJson(o: JSONObject) = Task(
        id = o.getString("id"),
        url = o.getString("url"),
        kind = Kind.valueOf(o.getString("kind")),
        quality = runCatching { Quality.valueOf(o.getString("quality")) }.getOrDefault(Quality.BEST),
        state = State.valueOf(o.getString("state")),
        progress = 100f,
        title = o.optString("title").ifEmpty { null },
        message = o.optString("message").ifEmpty { null },
        uri = o.optString("uri").ifEmpty { null },
        folder = o.optString("folder").ifEmpty { null },
        time = o.optLong("time"),
        loginSite = o.optString("login").ifEmpty { null }?.let { runCatching { Cookies.Site.valueOf(it) }.getOrNull() },
    )
}
