package com.fernandocorreia.loci.core.data.account

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.proto.loci.user.UserServiceClient
import com.fernandocorreia.proto.loci.user.deleteAccountRequest
import com.fernandocorreia.proto.loci.user.exportUserDataRequest
import javax.inject.Inject

/** Everything the account holds, as one JSON file. */
public class AccountExport(public val fileName: String, public val content: ByteArray)

public interface AccountDataRepository {
    public suspend fun export(): ApiResult<AccountExport>

    /** For good. This phone signs out with it. */
    public suspend fun deleteAccount(): ApiResult<Unit>

    public companion object {
        /** What the person types first, and what the server checks again. */
        public const val CONFIRMATION: String = "DELETE"
    }
}

internal class ConnectAccountDataRepository
@Inject
constructor(client: ProtocolClientInterface, private val sessions: Sessions) : AccountDataRepository {
    private val users = UserServiceClient(client)

    override suspend fun export(): ApiResult<AccountExport> =
        users.exportUserData(exportUserDataRequest {}).toResult().map {
            AccountExport(it.filename.ifEmpty { FILE_NAME }, it.data.toByteArray())
        }

    override suspend fun deleteAccount(): ApiResult<Unit> =
        sessions.endingWith(SignOutReason.AccountDeleted) {
            val request = deleteAccountRequest { confirmation = AccountDataRepository.CONFIRMATION }
            users.deleteAccount(request).toResult().map {}
        }

    private companion object {
        const val FILE_NAME = "loci-data-export.json"
    }
}
