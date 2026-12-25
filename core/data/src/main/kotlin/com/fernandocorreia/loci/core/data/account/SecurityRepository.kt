package com.fernandocorreia.loci.core.data.account

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.EmailChange
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.SendOnce
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.changeEmailRequest
import com.fernandocorreia.proto.loci.auth.changePasswordRequest
import javax.inject.Inject

/** What the account signs in with. A wrong current password is `Kind.Unauthorized`. */
public interface SecurityRepository {
    /** The server signs every device out, so this phone signs out as well. */
    public suspend fun changePassword(current: String, new: String): ApiResult<Unit>

    /** Mails a link to [newEmail]. Nothing changes until it is opened. */
    public suspend fun changeEmail(password: String, newEmail: String): ApiResult<Unit>
}

internal class ConnectSecurityRepository
@Inject
constructor(@SendOnce client: ProtocolClientInterface, private val sessions: Sessions) : SecurityRepository {
    private val auth = AuthServiceClient(client)

    override suspend fun changePassword(current: String, new: String): ApiResult<Unit> =
        sessions.endingWith(SignOutReason.PasswordChanged) {
            val request = changePasswordRequest {
                oldPassword = current
                newPassword = new
            }
            auth.changePassword(request).toResult().map {}
        }

    override suspend fun changeEmail(password: String, newEmail: String): ApiResult<Unit> {
        val request = changeEmailRequest {
            this.password = password
            this.newEmail = EmailChange.normalise(newEmail)
        }
        return auth.changeEmail(request).toResult().map {}
    }
}
