package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.storage.SessionStore
import com.fernandocorreia.loci.core.storage.StoredSession
import com.fernandocorreia.proto.loci.auth.DeviceSession
import com.fernandocorreia.proto.loci.auth.deviceSession
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64

internal val NOW: Instant = Instant.parse("2026-12-24T12:00:00Z")
internal val clock: Clock = Clock.fixed(NOW, ZoneOffset.UTC)

/** An unsigned token whose payload carries only `exp`. */
internal fun jwt(secondsLeft: Long): String {
    val payload = """{"exp":${NOW.epochSecond + secondsLeft}}"""
    return "e30." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray()) + "."
}

internal fun session(access: String = jwt(3600), refresh: String = "r1", user: String = "u1") =
    StoredSession(access, refresh, user, "ana")

internal class MemoryStore(var session: StoredSession? = null) : SessionStore {
    var unreadable = false

    override suspend fun read(): StoredSession? = if (unreadable) throw IOException("locked") else session

    override suspend fun replace(session: StoredSession?) {
        if (unreadable && session != null) throw IOException("locked")
        this.session = session
    }

    override suspend fun update(change: (StoredSession?) -> StoredSession?): StoredSession? =
        change(read()).also { session = it }
}

internal class FakeServer(var onRefresh: suspend (String) -> TokenRefreshResult = { TokenRefreshResult.Unavailable }) :
    SessionServer {
    val refreshes = mutableListOf<String>()
    var onLogout: suspend (access: String, refresh: String) -> Unit = { _, _ -> }

    override suspend fun refresh(refreshToken: String): TokenRefreshResult {
        refreshes += refreshToken
        return onRefresh(refreshToken)
    }

    override suspend fun logout(accessToken: String, refreshToken: String) = onLogout(accessToken, refreshToken)

    var onDevices: suspend (access: String, refresh: String) -> ApiResult<Unit> = { _, _ -> ApiResult.Ok(Unit) }

    override suspend fun devices(accessToken: String, refreshToken: String): ApiResult<List<DeviceSession>> =
        onDevices(accessToken, refreshToken).map { listOf(deviceSession { id = "d1" }) }

    override suspend fun endOtherDevices(accessToken: String, refreshToken: String): ApiResult<Unit> =
        onDevices(accessToken, refreshToken)
}
