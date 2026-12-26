package com.fernandocorreia.loci.core.data.account

import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.SignOutReason
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/**
 * A [call] that ends the session on the server when it works, so this phone signs out with it. Both happen or neither,
 * even if the person leaves the page on the way, and never to an account that signed in meanwhile.
 */
internal suspend fun Sessions.endingWith(
    reason: SignOutReason,
    call: suspend () -> ApiResult<Unit>,
): ApiResult<Unit> =
    withContext(NonCancellable) {
        val account = signedInId()
        val result = call()
        if (result is ApiResult.Ok && signedInId() == account) signOut(reason)
        result
    }

internal fun Sessions.signedInId(): String? = (phase.value as? SessionPhase.SignedIn)?.userId
