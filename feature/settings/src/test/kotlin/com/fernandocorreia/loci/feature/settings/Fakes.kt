package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.data.account.AccountProfile
import com.fernandocorreia.loci.core.data.account.AccountRepository
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.ProfileField
import com.fernandocorreia.loci.core.domain.account.Region
import com.fernandocorreia.loci.core.domain.account.Units

internal val LISBON = Region("Europe/Lisbon", Units.Metric, "EUR")

internal val ANA: Map<ProfileField, String> =
    ProfileField.entries.associateWith { "" } +
        mapOf(
            ProfileField.DisplayName to "Ana Martins",
            ProfileField.FirstName to "Ana",
            ProfileField.LastName to "Martins",
            ProfileField.Username to "ana",
            ProfileField.City to "Lisbon",
        )

internal fun <T> refused(kind: ApiError.Kind, message: String? = null): ApiResult<T> =
    ApiResult.Err(ApiError(kind, message))

/** Records what it was asked, and answers what the test set. */
internal class FakeAccount : AccountRepository {
    val sent = mutableListOf<Any>()
    var onProfile: suspend () -> ApiResult<AccountProfile> = {
        ApiResult.Ok(AccountProfile("ana@example.com", ANA, LISBON))
    }
    var onUpdate: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun profile(): ApiResult<AccountProfile> = onProfile()

    override suspend fun update(changes: Map<ProfileField, String>): ApiResult<Unit> {
        sent += changes
        return onUpdate()
    }

    override suspend fun update(region: Region): ApiResult<Unit> {
        sent += region
        return onUpdate()
    }
}
