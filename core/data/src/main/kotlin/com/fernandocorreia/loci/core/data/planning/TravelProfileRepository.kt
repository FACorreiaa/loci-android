package com.fernandocorreia.loci.core.data.planning

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.profile.ProfileServiceClient
import com.fernandocorreia.proto.loci.profile.UserPreferenceProfile
import com.fernandocorreia.proto.loci.profile.deleteUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.getUserPreferenceProfilesRequest
import com.fernandocorreia.proto.loci.profile.setDefaultProfileRequest
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** [stored] is all the server has. An update sends back what the form does not show. */
public data class TravelProfile(
    val id: String,
    val draft: TravelProfileDraft,
    val stored: UserPreferenceProfile = UserPreferenceProfile.getDefaultInstance(),
)

/**
 * How the person travels. Searches use the default profile, and fail without one, so a default is only ever replaced by
 * another.
 */
public interface TravelProfileRepository {
    /** The default one first. */
    public suspend fun profiles(): ApiResult<List<TravelProfile>>

    /** The first one becomes the default whatever the [draft] says. */
    public suspend fun create(draft: TravelProfileDraft): ApiResult<Unit>

    /**
     * `NotFound` means that the server refused to link an interest or a tag: it takes only built-in interests and the
     * person's own tags. Nothing is saved then.
     */
    public suspend fun update(profile: TravelProfile, draft: TravelProfileDraft): ApiResult<Unit>

    public suspend fun makeDefault(id: String): ApiResult<Unit>

    /** The server refuses the default one. */
    public suspend fun delete(id: String): ApiResult<Unit>
}

internal class ConnectTravelProfileRepository @Inject constructor(client: ProtocolClientInterface) :
    TravelProfileRepository {
    private val profiles = ProfileServiceClient(client)

    override suspend fun profiles(): ApiResult<List<TravelProfile>> =
        profiles.getUserPreferenceProfiles(getUserPreferenceProfilesRequest {}).toResult().map { reply ->
            reply.profilesList.map { TravelProfile(it.id, it.toDraft(), it) }
        }

    override suspend fun create(draft: TravelProfileDraft): ApiResult<Unit> =
        withContext(NonCancellable) {
            profiles.createUserPreferenceProfile(draft.toCreateRequest()).toResult().map {}
        }

    /** The default is changed on its own: inside an update the server refuses it as a name that is taken. */
    override suspend fun update(profile: TravelProfile, draft: TravelProfileDraft): ApiResult<Unit> =
        withContext(NonCancellable) {
            val saved = profiles.updateUserPreferenceProfile(draft.toUpdateRequest(profile.stored)).toResult().map {}
            val becomesDefault = draft.isDefault && !profile.draft.isDefault
            if (saved is ApiResult.Ok && becomesDefault) makeDefault(profile.id) else saved
        }

    override suspend fun makeDefault(id: String): ApiResult<Unit> =
        profiles.setDefaultProfile(setDefaultProfileRequest { profileId = id }).toResult().map {}

    override suspend fun delete(id: String): ApiResult<Unit> =
        profiles.deleteUserPreferenceProfile(deleteUserPreferenceProfileRequest { profileId = id }).toResult().map {}
}
