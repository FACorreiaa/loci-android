package com.fernandocorreia.loci.core.data.account

import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.proto.loci.auth.DisableMFARequest
import com.fernandocorreia.proto.loci.auth.confirmMFAEnrollmentResponse
import com.fernandocorreia.proto.loci.auth.getMFAStatusResponse
import com.fernandocorreia.proto.loci.auth.regenerateRecoveryCodesResponse
import com.fernandocorreia.proto.loci.common.response
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TwoFactorRepositoryTest {
    private val client = FakeClient()
    private val once = FakeClient()
    private val repository = ConnectTwoFactorRepository(client, once)

    @Test
    fun onlyTheClientThatNeverRepeatsCarriesACode() = runTest {
        client.replies["GetMFAStatus"] = getMFAStatusResponse {
            enabled = true
            recoveryCodesRemaining = 9
        }
        once.replies["ConfirmMFAEnrollment"] = confirmMFAEnrollmentResponse { recoveryCodes += "AAAAA-BBBBB" }
        once.replies["RegenerateRecoveryCodes"] = regenerateRecoveryCodesResponse { recoveryCodes += "CCCCC-DDDDD" }
        once.replies["DisableMFA"] = response {}
        assertEquals(ApiResult.Ok(TwoFactorStatus(isOn = true, codesLeft = 9, isRequired = false)), repository.status())
        assertEquals(ApiResult.Ok(listOf("AAAAA-BBBBB")), repository.confirm("123456"))
        assertEquals(ApiResult.Ok(listOf("CCCCC-DDDDD")), repository.renewCodes("123456"))
        assertEquals(ApiResult.Ok(Unit), repository.turnOff(MfaAnswer.Code("123456")))
        assertEquals(3, once.sent.size)
        assertEquals(1, client.sent.size)
    }

    /** An empty field would fail the server's checks. */
    @Test
    fun turningOffSendsOneOfTheTwoCodes() = runTest {
        once.replies["DisableMFA"] = response {}
        repository.turnOff(MfaAnswer.of(" 123 456 "))
        repository.turnOff(MfaAnswer.of("abcde-fghjk "))
        val (app, recovery) = once.sent.map { it as DisableMFARequest }
        assertEquals("123456", app.code)
        assertFalse(app.hasRecoveryCode())
        assertEquals("abcde-fghjk", recovery.recoveryCode)
        assertFalse(recovery.hasCode())
    }

    @Test
    fun sixDigitsAreFromTheApp() {
        assertEquals(MfaAnswer.Code("123456"), MfaAnswer.of("123 456"))
        assertTrue(MfaAnswer.of("1234567") is MfaAnswer.Recovery)
        assertTrue(MfaAnswer.of("AB2345") is MfaAnswer.Recovery)
    }
}
