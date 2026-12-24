package com.fernandocorreia.loci.detekt

import dev.detekt.api.RuleName
import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class LociRuleSetProvider : RuleSetProvider {
    override val ruleSetId: RuleSetId = RuleSetId("loci")

    override fun instance(): RuleSet =
        RuleSet(
            ruleSetId,
            mapOf(
                RuleName("AccountStateNeedsCleaner") to ::AccountStateNeedsCleaner,
                RuleName("NoHardcodedUiText") to ::NoHardcodedUiText,
                RuleName("NoNotNullAssertion") to ::NoNotNullAssertion,
                RuleName("UseAppClock") to ::UseAppClock,
            ),
        )
}
