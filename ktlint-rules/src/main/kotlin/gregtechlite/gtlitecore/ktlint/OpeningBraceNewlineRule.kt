package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.CLASS_BODY
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EOL_COMMENT
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FUNCTION_LITERAL
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LAMBDA_EXPRESSION
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LBRACE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.OBJECT_LITERAL
import com.pinterest.ktlint.rule.engine.core.api.ElementType.RBRACE
import com.pinterest.ktlint.rule.engine.core.api.ElementType.WHEN
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig.Companion.DEFAULT_INDENT_CONFIG
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_SIZE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_STYLE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import com.pinterest.ktlint.rule.engine.core.api.indentWithoutNewlinePrefix
import com.pinterest.ktlint.rule.engine.core.api.isWhiteSpace20
import com.pinterest.ktlint.rule.engine.core.api.nextLeaf
import com.pinterest.ktlint.rule.engine.core.api.parent
import com.pinterest.ktlint.rule.engine.core.api.prevLeaf
import com.pinterest.ktlint.rule.engine.core.api.remove
import com.pinterest.ktlint.rule.engine.core.api.replaceTextWith
import com.pinterest.ktlint.rule.engine.core.api.upsertWhitespaceAfterMe
import com.pinterest.ktlint.rule.engine.core.api.upsertWhitespaceBeforeMe
import org.jetbrains.kotlin.com.intellij.lang.ASTNode

class OpeningBraceNewlineRule
    : Rule(ruleId = RuleId("$GTLITE_RULE_SET_ID:opening-brace-newline"),
        about = GTLITE_RULE_ABOUT,
        usesEditorConfigProperties = setOf(INDENT_SIZE_PROPERTY, INDENT_STYLE_PROPERTY)), RuleAutocorrectApproveHandler
{
    private var indentConfig = DEFAULT_INDENT_CONFIG

    private companion object
    {
        const val MESSAGE = "Opening brace must be on a new line"
        const val EMPTY_MESSAGE = "Empty blocks must use inline braces"
    }

    override fun beforeFirstNode(editorConfig: EditorConfig)
    {
        indentConfig = IndentConfig(indentStyle = editorConfig[INDENT_STYLE_PROPERTY],
                                    tabWidth = editorConfig[INDENT_SIZE_PROPERTY])
    }

    override fun beforeVisitChildNodes(
        node: ASTNode,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
    {
        if (node.elementType != LBRACE) return

        val owner = node.openingBraceOwner() ?: return
        val closingBrace = node.parent?.findChildByType(RBRACE) ?: return
        val hasContent = generateSequence(node.nextLeaf) { it.nextLeaf }
            .takeWhile { it != closingBrace }
            .any { !it.isWhiteSpace20 }
        if (!hasContent) {
            visitEmptyBlock(node, closingBrace, emit)
            return
        }

        val ownerIndent = owner.indentWithoutNewlinePrefix
        val expectedWhiteSpace = "\n$ownerIndent"
        if (node.prevLeaf?.text == expectedWhiteSpace) return

        emit(node.startOffset, MESSAGE, true).ifAutocorrectAllowed {
            node.setWhitespaceBefore(expectedWhiteSpace)
            node.expandSingleLineBlock(ownerIndent, closingBrace)
        }
    }

    private fun visitEmptyBlock(
        node: ASTNode,
        closingBrace: ASTNode,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
    {
        val previousLeaf = node.prevLeaf
        if (previousLeaf?.isWhiteSpace20 == true && previousLeaf.prevLeaf?.elementType == EOL_COMMENT) return

        val innerLeaves = generateSequence(node.nextLeaf) { it.nextLeaf }
            .takeWhile { it != closingBrace }
            .toList()
        if (previousLeaf?.text == " " && innerLeaves.isEmpty()) return

        emit(node.startOffset, EMPTY_MESSAGE, true).ifAutocorrectAllowed {
            node.setWhitespaceBefore(" ")
            innerLeaves.forEach { it.remove() }
        }
    }

    private fun ASTNode.setWhitespaceBefore(whiteSpace: String)
    {
        val previousLeaf = prevLeaf
        if (previousLeaf?.isWhiteSpace20 == true)
        {
            previousLeaf.replaceTextWith(whiteSpace)
        }
        else
        {
            upsertWhitespaceBeforeMe(whiteSpace)
        }
    }

    private fun ASTNode.expandSingleLineBlock(ownerIndent: String,
                                              closingBrace: ASTNode)
    {
        val innerLeaves = generateSequence(nextLeaf) { it.nextLeaf }
            .takeWhile { it != closingBrace }
            .toList()
        if (innerLeaves.any { it.textContains('\n') }) return

        val childIndent = ownerIndent + indentConfig.indent
        upsertWhitespaceAfterMe("\n$childIndent")
        closingBrace.upsertWhitespaceBeforeMe("\n$ownerIndent")
    }

    private fun ASTNode.openingBraceOwner(): ASTNode? =
        when (parent?.elementType)
        {
            BLOCK ->
                parent?.parent?.takeUnless {
                    it.elementType == FUNCTION_LITERAL || it.elementType == LAMBDA_EXPRESSION
                }
            CLASS_BODY -> parent?.parent?.takeUnless { it.elementType == OBJECT_LITERAL }
            WHEN -> parent
            else -> null
        }
}
