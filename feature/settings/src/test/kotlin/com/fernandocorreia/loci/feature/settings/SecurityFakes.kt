package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.data.account.AccountDataRepository
import com.fernandocorreia.loci.core.data.account.AccountExport
import com.fernandocorreia.loci.core.data.account.SecurityRepository
import com.fernandocorreia.loci.core.data.account.TwoFactorRepository
import com.fernandocorreia.loci.core.data.account.TwoFactorSetup
import com.fernandocorreia.loci.core.data.account.TwoFactorStatus
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.Devices
import com.fernandocorreia.proto.loci.auth.DeviceSession

internal val CODES = List(10) { "ABCDE-FGH${it}K" }
internal val SETUP =
    TwoFactorSetup(
        "otpauth://totp/Loci:ana@example.com?secret=JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP&issuer=Loci",
        "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP",
    )

internal class FakeSecurity : SecurityRepository {
    val sent = mutableListOf<String>()
    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun changePassword(current: String, new: String): ApiResult<Unit> {
        sent += "$current $new"
        return answer()
    }

    override suspend fun changeEmail(password: String, newEmail: String): ApiResult<Unit> {
        sent += "$password $newEmail"
        return answer()
    }
}

internal class FakeTwoFactor : TwoFactorRepository {
    val sent = mutableListOf<Any>()
    var onStatus: () -> ApiResult<TwoFactorStatus> = {
        ApiResult.Ok(TwoFactorStatus(isOn = false, codesLeft = 0, isRequired = false))
    }
    var onCode: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun status(): ApiResult<TwoFactorStatus> = onStatus()

    override suspend fun begin(): ApiResult<TwoFactorSetup> = ApiResult.Ok(SETUP)

    override suspend fun confirm(code: String): ApiResult<List<String>> = codes("confirm $code")

    override suspend fun renewCodes(code: String): ApiResult<List<String>> = codes("renew $code")

    override suspend fun turnOff(answer: MfaAnswer): ApiResult<Unit> {
        sent += answer
        return onCode()
    }

    private suspend fun codes(asked: String): ApiResult<List<String>> {
        sent += asked
        return when (val reply = onCode()) {
            is ApiResult.Ok -> ApiResult.Ok(CODES)
            is ApiResult.Err -> reply
        }
    }
}

internal class FakeDevices(var list: List<DeviceSession>) : Devices {
    val sent = mutableListOf<String>()
    var onList: () -> ApiResult<List<DeviceSession>> = { ApiResult.Ok(list) }
    var onEnd: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun list(): ApiResult<List<DeviceSession>> = onList()

    override suspend fun end(id: String): ApiResult<Unit> {
        sent += id
        return onEnd().also { if (it is ApiResult.Ok) list = list.filterNot { device -> device.id == id } }
    }

    override suspend fun endOthers(): ApiResult<Unit> {
        sent += "others"
        return onEnd().also { if (it is ApiResult.Ok) list = list.filter { device -> device.current } }
    }
}

internal class FakeAccountData : AccountDataRepository {
    var exports = 0
    var deletions = 0
    var onExport: () -> ApiResult<AccountExport> = {
        ApiResult.Ok(AccountExport("loci-data-export.json", "{}".encodeToByteArray()))
    }
    var onDelete: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun export(): ApiResult<AccountExport> {
        exports++
        return onExport()
    }

    override suspend fun deleteAccount(): ApiResult<Unit> {
        deletions++
        return onDelete()
    }
}
