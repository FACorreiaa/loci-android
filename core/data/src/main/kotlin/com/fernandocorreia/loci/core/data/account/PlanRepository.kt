package com.fernandocorreia.loci.core.data.account

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.SessionEndCleaner
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.entitlement.v1.EntitlementServiceClient
import com.fernandocorreia.proto.loci.entitlement.v1.getEntitlementsRequest
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The account's plan, shared by every screen that shows it. */
public interface PlanRepository {
    /** Null until the server has said. */
    public val plan: StateFlow<Entitlements?>

    /** Asks the server, unless it answered in the last five minutes. */
    public suspend fun refreshIfStale()
}

@Singleton
internal class ConnectPlanRepository @Inject constructor(client: ProtocolClientInterface, private val clock: Clock) :
    PlanRepository, SessionEndCleaner {
    private val entitlements = EntitlementServiceClient(client)
    private val lock = Mutex()
    private val current = MutableStateFlow<Entitlements?>(null)
    private var answeredAt: Instant? = null

    /** Counts the sessions that ended, so that a late reply is not shown to the next account. */
    private var ended = 0

    override val plan: StateFlow<Entitlements?> = current.asStateFlow()

    override suspend fun refreshIfStale() {
        val asking = lock.withLock { ended.takeUnless { isFresh() } } ?: return
        val reply = entitlements.getEntitlements(getEntitlementsRequest {}).toResult()
        lock.withLock {
            if (ended == asking && reply is ApiResult.Ok) {
                answeredAt = clock.instant()
                current.value =
                    with(reply.value) { Entitlements(plan, listsUsed, listsLimit, placesSaved, placesLimit) }
            }
        }
    }

    override suspend fun clean(): Unit = lock.withLock {
        ended++
        answeredAt = null
        current.value = null
    }

    private fun isFresh(): Boolean = answeredAt?.plus(FRESH)?.isAfter(clock.instant()) == true

    private companion object {
        val FRESH: Duration = Duration.ofMinutes(5)
    }
}
