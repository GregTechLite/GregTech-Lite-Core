package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.rule.engine.core.api.AutocorrectDecision
import com.pinterest.ktlint.rule.engine.core.api.ElementType.BLOCK
import com.pinterest.ktlint.rule.engine.core.api.ElementType.EQ
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FUN
import com.pinterest.ktlint.rule.engine.core.api.ElementType.FUN_KEYWORD
import com.pinterest.ktlint.rule.engine.core.api.ElementType.LPAR
import com.pinterest.ktlint.rule.engine.core.api.ElementType.RPAR
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig
import com.pinterest.ktlint.rule.engine.core.api.IndentConfig.Companion.DEFAULT_INDENT_CONFIG
import com.pinterest.ktlint.rule.engine.core.api.Rule
import com.pinterest.ktlint.rule.engine.core.api.RuleAutocorrectApproveHandler
import com.pinterest.ktlint.rule.engine.core.api.RuleId
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.EditorConfig
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_SIZE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.INDENT_STYLE_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY_OFF
import com.pinterest.ktlint.rule.engine.core.api.firstChildLeafOrSelf20
import com.pinterest.ktlint.rule.engine.core.api.ifAutocorrectAllowed
import com.pinterest.ktlint.rule.engine.core.api.indentWithoutNewlinePrefix
import com.pinterest.ktlint.rule.engine.core.api.isWhiteSpace20
import com.pinterest.ktlint.rule.engine.core.api.lastChildLeafOrSelf20
import com.pinterest.ktlint.rule.engine.core.api.parent
import com.pinterest.ktlint.rule.engine.core.api.prevCodeLeaf
import com.pinterest.ktlint.rule.engine.core.api.prevLeaf
import com.pinterest.ktlint.rule.engine.core.api.remove
import com.pinterest.ktlint.rule.engine.core.api.upsertWhitespaceBeforeMe
import org.jetbrains.kotlin.com.intellij.lang.ASTNode
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtParameter

class FunctionSignatureWrappingRule
    : Rule(ruleId = RuleId("$GTLITE_RULE_SET_ID:function-signature-wrapping"),
        about = GTLITE_RULE_ABOUT,
        usesEditorConfigProperties = setOf(MAX_LINE_LENGTH_PROPERTY, INDENT_SIZE_PROPERTY,
                                           INDENT_STYLE_PROPERTY)), RuleAutocorrectApproveHandler
{
    private var maxLineLength = MAX_LINE_LENGTH_PROPERTY.defaultValue
    private var indentConfig = DEFAULT_INDENT_CONFIG

    private companion object
    {
        const val WRAP_MESSAGE = "Function signature exceeds max_line_length; place each parameter on an indented line"
        const val SINGLE_LINE_MESSAGE = "Function signature fits within max_line_length; collapse parameters to a single line"
    }

    override fun beforeFirstNode(editorConfig: EditorConfig)
    {
        maxLineLength = editorConfig[MAX_LINE_LENGTH_PROPERTY]
        indentConfig = IndentConfig(indentStyle = editorConfig[INDENT_STYLE_PROPERTY],
                                    tabWidth = editorConfig[INDENT_SIZE_PROPERTY])
    }

    override fun beforeVisitChildNodes(
        node: ASTNode,
        emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
    {
        if (node.elementType != FUN || maxLineLength == MAX_LINE_LENGTH_PROPERTY_OFF) return

        val function = node.psi as? KtNamedFunction ?: return
        val parameterList = function.valueParameterList ?: return
        val parameters = parameterList.parameters
        if (parameters.size <= 1) return
        if (parameterList.text.contains("//") || parameterList.text.contains("/*")) return
        if (parameters.any { it.textContains('\n') }) return

        val leftParenthesis = parameterList.node.findChildByType(LPAR) ?: return
        val rightParenthesis = parameterList.node.findChildByType(RPAR) ?: return
        val projectedLength = projectedSignatureLength(node, leftParenthesis, rightParenthesis, parameters) ?: return

        if (projectedLength > maxLineLength)
        {
            val parameterIndent = node.indentWithoutNewlinePrefix + indentConfig.indent
            if (parameters.matchesIndentedLayout(parameterIndent, rightParenthesis)) return
            emit(node.startOffset, WRAP_MESSAGE, true).ifAutocorrectAllowed {
                formatIndented(parameters, rightParenthesis, parameterIndent)
            }
        }
        else
        {
            if (parameters.matchesSingleLineLayout(rightParenthesis)) return
            emit(node.startOffset, SINGLE_LINE_MESSAGE, true).ifAutocorrectAllowed {
                formatSingleLine(parameters, rightParenthesis)
            }
        }
    }

    private fun projectedSignatureLength(functionNode: ASTNode,
                                         leftParenthesis: ASTNode,
                                         rightParenthesis: ASTNode,
                                         parameters: List<KtParameter>): Int?
    {
        val functionKeyword = functionNode.findChildByType(FUN_KEYWORD) ?: return null
        val signatureEnd = functionNode.signatureEndOffset() ?: return null
        val fileText = functionNode.rootText()
        val lineStart =
            if (functionKeyword.startOffset == 0)
            {
                0
            }
            else
            {
                fileText.lastIndexOf('\n', functionKeyword.startOffset - 1) + 1
            }
        val prefix = fileText.substring(lineStart, leftParenthesis.startOffset)
        val suffix = fileText.substring(rightParenthesis.startOffset + rightParenthesis.textLength, signatureEnd)
        if (prefix.contains('\n') || suffix.contains('\n')) return null

        val parametersLength = parameters.sumOf { it.text.length } + (parameters.size - 1) * ", ".length
        return prefix.length + "(".length + parametersLength + ")".length + suffix.length
    }

    private fun ASTNode.signatureEndOffset(): Int?
    {
        val boundary = findChildByType(BLOCK) ?: findChildByType(EQ)
        val lastSignatureLeaf =
            if (boundary != null)
            {
                boundary.prevCodeLeaf ?: return null
            }
            else
            {
                lastChildLeafOrSelf20
            }
        return lastSignatureLeaf.startOffset + lastSignatureLeaf.textLength
    }

    private fun ASTNode.rootText(): String
    {
        var root = this
        while (root.parent != null)
        {
            root = root.parent!!
        }
        return root.text
    }

    private fun formatIndented(parameters: List<KtParameter>,
                               rightParenthesis: ASTNode,
                               parameterIndent: String)
    {
        parameters.forEach { parameter ->
            parameter.node.upsertWhitespaceBeforeMe("\n$parameterIndent")
        }
        rightParenthesis.prevLeaf
            ?.takeIf { it.isWhiteSpace20 }
            ?.remove()
    }

    private fun formatSingleLine(parameters: List<KtParameter>, rightParenthesis: ASTNode)
    {
        parameters.forEachIndexed { index, parameter ->
            if (index == 0)
            {
                parameter.node.firstChildLeafOrSelf20.prevLeaf
                    ?.takeIf { it.isWhiteSpace20 }
                    ?.remove()
            }
            else
            {
                parameter.node.upsertWhitespaceBeforeMe(" ")
            }
        }
        rightParenthesis.prevLeaf
            ?.takeIf { it.isWhiteSpace20 }
            ?.remove()
    }

    private fun List<KtParameter>.matchesIndentedLayout(parameterIndent: String,
                                                        rightParenthesis: ASTNode): Boolean
        = all { parameter ->
            val whiteSpace = parameter.node.firstChildLeafOrSelf20.prevLeaf
            whiteSpace != null && whiteSpace.isWhiteSpace20 && whiteSpace.text == "\n$parameterIndent"
        } && rightParenthesis.prevLeaf?.isWhiteSpace20 != true

    private fun List<KtParameter>.matchesSingleLineLayout(rightParenthesis: ASTNode): Boolean
    {
        if (first().node.firstChildLeafOrSelf20.prevLeaf?.elementType != LPAR)
            return false
        if (drop(1).any { parameter ->
                val whiteSpace = parameter.node.prevLeaf
                whiteSpace == null || !whiteSpace.isWhiteSpace20 || whiteSpace.text != " "
            })
        {
            return false
        }
        return rightParenthesis.prevLeaf?.isWhiteSpace20 != true
    }
}
