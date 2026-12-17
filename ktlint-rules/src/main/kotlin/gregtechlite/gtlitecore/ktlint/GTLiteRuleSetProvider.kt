package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.cli.ruleset.core.api.RuleSetProviderV3
import com.pinterest.ktlint.rule.engine.core.api.RuleProvider
import com.pinterest.ktlint.rule.engine.core.api.RuleSetId

class GTLiteRuleSetProvider : RuleSetProviderV3(RuleSetId(GTLITE_RULE_SET_ID))
{
    override fun getRuleProviders(): Set<RuleProvider>
        = setOf(RuleProvider { ConditionalReturnNewlineRule() },
                RuleProvider { FunctionSignatureWrappingRule() },
                RuleProvider { OpeningBraceNewlineRule() })
}
