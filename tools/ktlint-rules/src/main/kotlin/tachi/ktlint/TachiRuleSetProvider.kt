package tachi.ktlint

import io.github.ktlint.core.cli.ruleset.core.api.RuleSetV2Provider
import io.github.ktlint.core.rule.engine.core.api.RuleSetId
import io.github.ktlint.core.rule.engine.core.api.RuleV2Provider

class TachiRuleSetProvider : RuleSetV2Provider(RuleSetId(RULE_SET_ID)) {
    override fun getRuleProviders(): Set<RuleV2Provider> =
        setOf(
            RuleV2Provider { BlankLineBeforeStatementRule() },
            RuleV2Provider { BlankLineAfterBlockRule() },
            RuleV2Provider { BlankLineAfterDeclarationsRule() },
            RuleV2Provider { ClassMemberOrderRule() },
            RuleV2Provider { OverloadsAdjacentRule() },
            RuleV2Provider { RawComponentRule() },
            RuleV2Provider { FixedGapRule() },
            RuleV2Provider { FixedShapeRule() },
        )
}

internal const val RULE_SET_ID = "tachi"
