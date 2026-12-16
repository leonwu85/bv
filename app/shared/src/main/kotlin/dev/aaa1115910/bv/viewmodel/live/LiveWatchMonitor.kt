package dev.aaa1115910.bv.viewmodel.live

import dev.aaa1115910.biliapi.repositories.LiveWatchSession
import dev.aaa1115910.biliapi.repositories.WatchChallenge
import dev.aaa1115910.biliapi.repositories.WatchRoom
import kotlinx.coroutines.*

/** Main-thread owner. A room or account change always starts a fresh sequence. */
internal class LiveWatchMonitor(private val scope: CoroutineScope) {
    private var job: Job? = null
    private var activeRoom: WatchRoom? = null
    private var generation = 0L

    fun stop() {
        generation++
        activeRoom = null
        job?.cancel()
        job = null
    }

    fun update(
        room: WatchRoom,
        playing: Boolean,
        allowed: () -> Boolean,
        device: suspend () -> String?,
        send: suspend (LiveWatchSession, Int, WatchChallenge?) -> WatchChallenge,
        wait: suspend (Long) -> Unit = { delay(it) }
    ) {
        if (!playing || !room.valid || !allowed()) {
            if (activeRoom != null) stop()
            return
        }
        if (activeRoom == room) return
        stop()
        activeRoom = room
        val token = generation
        job = scope.launch {
            try {
                val id = device()?.takeIf { it.isNotBlank() } ?: return@launch
                val session = LiveWatchSession(room, id)
                var previous: WatchChallenge? = null
                var sequence = 0
                while (isActive && token == generation && allowed()) {
                    val next = send(session, sequence, previous)
                    if (!isActive || token != generation || !allowed()) return@launch
                    previous = next
                    sequence++
                    wait(next.interval * 1000L)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Do not log signed URLs or retry every media-state tick after a rejection.
            }
        }
    }
}
