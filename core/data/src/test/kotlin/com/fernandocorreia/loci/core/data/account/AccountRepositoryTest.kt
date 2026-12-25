package com.fernandocorreia.loci.core.data.account

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.data.FakeSessions
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.ProfileField
import com.fernandocorreia.loci.core.domain.account.Region
import com.fernandocorreia.loci.core.domain.account.Units
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.proto.loci.common.response
import com.fernandocorreia.proto.loci.user.UpdateUserProfileRequest
import com.fernandocorreia.proto.loci.user.getUserProfileResponse
import com.fernandocorreia.proto.loci.user.updateProfileParams
import com.fernandocorreia.proto.loci.user.userProfile
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AccountRepositoryTest {
    private val client = FakeClient()
    private val sessions = FakeSessions()
    private val clock = Clock.fixed(Instant.EPOCH, ZoneId.of("Europe/Lisbon"))
    private val repository = ConnectAccountRepository(client, sessions, clock)
    private val sent
        get() = (client.sent.last() as UpdateUserProfileRequest).params

    @Test
    fun readsEveryFieldAndFillsInTheRegion() = runTest {
        client.replies["GetUserProfile"] = getUserProfileResponse {
            profile = userProfile {
                email = "ana@example.com"
                username = "ana"
                phoneNumber = "+351912345678"
                aboutYou = "Walks a lot"
            }
        }
        val profile = (repository.profile() as ApiResult.Ok).value
        assertEquals("ana@example.com", profile.email)
        assertEquals(ProfileField.entries.toSet(), profile.fields.keys)
        assertEquals("+351912345678", profile.fields[ProfileField.Phone])
        assertEquals("Walks a lot", profile.fields[ProfileField.AboutYou])
        assertEquals("", profile.fields[ProfileField.City])
        assertEquals(Region("Europe/Lisbon", Units.Metric, "EUR"), profile.region)
    }

    @Test
    fun sendsEachFieldInItsPlaceAndNoOther() = runTest {
        client.replies["UpdateUserProfile"] = response {}
        repository.update(ProfileField.entries.associateWith { it.name })
        val all = updateProfileParams {
            displayName = "DisplayName"
            firstname = "FirstName"
            lastname = "LastName"
            username = "Username"
            phoneNumber = "Phone"
            city = "City"
            country = "Country"
            aboutYou = "AboutYou"
        }
        assertEquals(all, sent)
        repository.update(mapOf(ProfileField.City to "Porto"))
        assertEquals(updateProfileParams { city = "Porto" }, sent)
    }

    @Test
    fun theRegionSendsItsThreeFields() = runTest {
        client.replies["UpdateUserProfile"] = response {}
        repository.update(Region("Asia/Tokyo", Units.Imperial, "JPY"))
        val expected = updateProfileParams {
            timezone = "Asia/Tokyo"
            units = "imperial"
            currency = "JPY"
        }
        assertEquals(expected, sent)
        assertNull(sessions.name)
    }

    @Test
    fun onlyAUsernameTheServerTookReachesTheSession() = runTest {
        client.replies["UpdateUserProfile"] = ConnectException(Code.ALREADY_EXISTS, "username taken")
        assertTrue(repository.update(mapOf(ProfileField.Username to "anna")) is ApiResult.Err)
        assertNull(sessions.name)
        client.replies["UpdateUserProfile"] = response {}
        repository.update(mapOf(ProfileField.City to "Porto"))
        assertNull(sessions.name)
        repository.update(mapOf(ProfileField.Username to "anna"))
        assertEquals("anna", sessions.name)
    }

    @Test
    fun aNewUsernameArrivesThoughThePersonLeftThePage() = runTest {
        client.replies["UpdateUserProfile"] = response {}
        val reply = CompletableDeferred<Unit>()
        client.before = { reply.await() }
        val page = launch { repository.update(mapOf(ProfileField.Username to "anna")) }
        runCurrent()
        page.cancel()
        reply.complete(Unit)
        page.join()
        assertEquals("anna", sessions.name)
    }

    @Test
    fun aLateReplyDoesNotRenameTheNextAccount() = runTest {
        client.replies["UpdateUserProfile"] = response {}
        client.before = { sessions.phase.value = SessionPhase.SignedIn("u2", "ben") }
        repository.update(mapOf(ProfileField.Username to "anna"))
        assertNull(sessions.name)
    }
}
