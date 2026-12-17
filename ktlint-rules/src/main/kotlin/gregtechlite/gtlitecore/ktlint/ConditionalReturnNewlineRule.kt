package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.ElementType.ELSE_KEYWORD
import com.pinterest.ktlint.rule.engine.core.api.ElementType.IF
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHEN_ENTRY
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_SIZE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_STYLE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import com.pinterest.ktlint.rule.engine.core.api.indentWithoutNewlinePrefix
import com.pinterest.ktlint.rule.engine.core.api.isWhiteSpace20
import com.pinterest.ktlint.rule.engine.core.api.isWhiteSpaceWithNewline20
import com.pinterest.ktlint.rule.engine.core.api.prevLeaf
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig.Companion.DEFAULT_INDENT_CONFIG
import com.pinterest.ktlint.rule.engine.core.api.upsertWhitespaceBeforeMe
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtWhenEntry

class ConditionalReturnNewlineRule
    : Rule(ruleId = RuleId("$GTLITE_RULE_SET_ID:conditional-return-newline"),
        about = GTLITE_RULE_ABOUT,
        usesEditorConfigProperties = setOf(INDENT_SIZE_PROPERTY, INDENT_STYLE_PROPERTY)), RuleAutocorrectApproveHandler
{
    private var indentConfig = DEFAULT_INDENT_CONFIG

    private companion object
    {
        const val MESSAGE = "Return with a value in an if/else or when branch must start on a new line"
    }

    override fun beforeFirstNode(editorConfig: EditorConfig) {
        indentConfig = IndentConfig(indentStyle = editorConfig[INDENT_STYLE_PROPERTY],
                                    tabWidth = editorConfig[INDENT_SIZE_PROPERTY])
    }

    override fun beforeVisitChildNodes(
        node: ASTNode,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
    {
        when (node.elementType)
        {
            IF -> {
                val ifExpression = node.psi as? KtIfExpression ?: return
                val branches = listOfNotNull(ifExpression.then, ifExpression.`else`)
                    .filter { it.isValueReturn() && !it.node.isPrecededByNewline() }
                if (branches.isEmpty()) return
                emit(node.startOffset, MESSAGE, true).ifAutocorrectAllowed {
                    val indent = node.indentWithoutNewlinePrefix + indentConfig.indent
                    branches.forEach { it.node.upsertWhitespaceBeforeMe("\n$indent") }
                    node.findChildByType(ELSE_KEYWORD)?.upsertWhitespaceBeforeMe("\n${node.indentWithoutNewlinePrefix}")
                }
            }
            WHEN_ENTRY -> {
                val whenEntry = node.psi as? KtWhenEntry ?: return
                val branch = whenEntry.expression?.takeIf { it.isValueReturn() } ?: return
                if (branch.node.isPrecededByNewline()) return
                emit(node.startOffset, MESSAGE, true).ifAutocorrectAllowed {
                    val indent = node.indentWithoutNewlinePrefix + indentConfig.indent
                    branch.node.upsertWhitespaceBeforeMe("\n$indent")
                }
            }
        }
    }

    private fun KtExpression?.isValueReturn(): Boolean = this is KtReturnExpression && returnedExpression != null

    private fun ASTNode.isPrecededByNewline(): Boolean = prevLeaf?.isWhiteSpaceWithNewline20 == true
}
