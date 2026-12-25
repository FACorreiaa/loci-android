package com.fernandocorreia.loci.core.data.account

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.SendOnce
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.beginMFAEnrollmentRequest
import com.fernandocorreia.proto.loci.auth.confirmMFAEnrollmentRequest
import com.fernandocorreia.proto.loci.auth.disableMFARequest
import com.fernandocorreia.proto.loci.auth.getMFAStatusRequest
import com.fernandocorreia.proto.loci.auth.regenerateRecoveryCodesRequest
import javax.inject.Inject

/** [isRequired] by the server's rules for this account, so it cannot be turned off. */
public data class TwoFactorStatus(val isOn: Boolean, val codesLeft: Int, val isRequired: Boolean)

/** For the authenticator app: [uri] in a QR code or a link, or [secret] typed in. */
public data class TwoFactorSetup(val uri: String, val secret: String)

/** The second factor. A server without it answers `Kind.Unimplemented`. Neither secret nor codes are ever stored. */
public interface TwoFactorRepository {
    public suspend fun status(): ApiResult<TwoFactorStatus>

    /** Nothing changes until [confirm]. */
    public suspend fun begin(): ApiResult<TwoFactorSetup>

    /** The recovery codes. The server shows them this once. */
    public suspend fun confirm(code: String): ApiResult<List<String>>

    /** New recovery codes; the old ones stop working. Only with a [code] from the app. */
    public suspend fun renewCodes(code: String): ApiResult<List<String>>

    public suspend fun turnOff(answer: MfaAnswer): ApiResult<Unit>
}

internal class ConnectTwoFactorRepository
@Inject
constructor(client: ProtocolClientInterface, @SendOnce once: ProtocolClientInterface) : TwoFactorRepository {
    private val auth = AuthServiceClient(client)

    /** Five wrong codes lock the account's second factor for a quarter of an hour. */
    private val guessing = AuthServiceClient(once)

    override suspend fun status(): ApiResult<TwoFactorStatus> =
        auth.getMFAStatus(getMFAStatusRequest {}).toResult().map {
            TwoFactorStatus(it.enabled, it.recoveryCodesRemaining, it.requiredByPolicy)
        }

    override suspend fun begin(): ApiResult<TwoFactorSetup> =
        auth.beginMFAEnrollment(beginMFAEnrollmentRequest {}).toResult().map {
            TwoFactorSetup(it.provisioningUri, it.secret)
        }

    override suspend fun confirm(code: String): ApiResult<List<String>> =
        guessing.confirmMFAEnrollment(confirmMFAEnrollmentRequest { this.code = code }).toResult().map {
            it.recoveryCodesList.toList()
        }

    override suspend fun renewCodes(code: String): ApiResult<List<String>> =
        guessing.regenerateRecoveryCodes(regenerateRecoveryCodesRequest { this.code = code }).toResult().map {
            it.recoveryCodesList.toList()
        }

    override suspend fun turnOff(answer: MfaAnswer): ApiResult<Unit> {
        // One of the two: the server refuses the other one empty.
        val request = disableMFARequest {
            when (answer) {
                is MfaAnswer.Code -> code = answer.code
                is MfaAnswer.Recovery -> recoveryCode = answer.code
            }
        }
        return guessing.disableMFA(request).toResult().map {}
    }
}
