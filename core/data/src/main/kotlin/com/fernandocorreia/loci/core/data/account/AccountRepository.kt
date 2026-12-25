package com.fernandocorreia.loci.core.data.account

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.ProfileField
import com.fernandocorreia.loci.core.domain.account.Region
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.proto.loci.user.UpdateProfileParams
import com.fernandocorreia.proto.loci.user.UpdateProfileParamsKt
import com.fernandocorreia.proto.loci.user.UserProfile
import com.fernandocorreia.proto.loci.user.UserServiceClient
import com.fernandocorreia.proto.loci.user.getUserProfileRequest
import com.fernandocorreia.proto.loci.user.updateProfileParams
import com.fernandocorreia.proto.loci.user.updateUserProfileRequest
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** The account's own details, as the settings pages show them. */
public data class AccountProfile(val email: String, val fields: Map<ProfileField, String>, val region: Region)

public interface AccountRepository {
    public suspend fun profile(): ApiResult<AccountProfile>

    /** Sends [changes] and nothing else; see `ProfileEdits`. A new username reaches the session. */
    public suspend fun update(changes: Map<ProfileField, String>): ApiResult<Unit>

    public suspend fun update(region: Region): ApiResult<Unit>
}

internal class ConnectAccountRepository
@Inject
constructor(client: ProtocolClientInterface, private val sessions: Sessions, private val clock: Clock) :
    AccountRepository {
    private val users = UserServiceClient(client)

    override suspend fun profile(): ApiResult<AccountProfile> =
        users.getUserProfile(getUserProfileRequest {}).toResult().map { it.profile.toAccount() }

    /** Goes on when the person leaves the page: the server may have taken the name already. */
    override suspend fun update(changes: Map<ProfileField, String>): ApiResult<Unit> =
        withContext(NonCancellable) {
            val account = signedInId()
            val result = send(updateProfileParams { changes.forEach { (field, value) -> set(field, value) } })
            val username = changes[ProfileField.Username]
            val isSameAccount = signedInId() == account
            if (result is ApiResult.Ok && username != null && isSameAccount) sessions.renamed(username)
            result
        }

    override suspend fun update(region: Region): ApiResult<Unit> =
        send(
            updateProfileParams {
                timezone = region.timeZone
                units = region.units.code
                currency = region.currency
            }
        )

    private fun signedInId(): String? = (sessions.phase.value as? SessionPhase.SignedIn)?.userId

    private suspend fun send(changed: UpdateProfileParams): ApiResult<Unit> =
        users.updateUserProfile(updateUserProfileRequest { params = changed }).toResult().map {}

    private fun UserProfile.toAccount() =
        AccountProfile(
            email = email,
            fields = ProfileField.entries.associateWith { get(it) },
            region = Region.of(timezone, units, currency, clock.zone),
        )
}

private fun UserProfile.get(field: ProfileField): String =
    when (field) {
        ProfileField.DisplayName -> displayName
        ProfileField.FirstName -> firstname
        ProfileField.LastName -> lastname
        ProfileField.Username -> username
        ProfileField.Phone -> phoneNumber
        ProfileField.City -> city
        ProfileField.Country -> country
        ProfileField.AboutYou -> aboutYou
    }

private fun UpdateProfileParamsKt.Dsl.set(field: ProfileField, value: String) {
    when (field) {
        ProfileField.DisplayName -> displayName = value
        ProfileField.FirstName -> firstname = value
        ProfileField.LastName -> lastname = value
        ProfileField.Username -> username = value
        ProfileField.Phone -> phoneNumber = value
        ProfileField.City -> city = value
        ProfileField.Country -> country = value
        ProfileField.AboutYou -> aboutYou = value
    }
}
