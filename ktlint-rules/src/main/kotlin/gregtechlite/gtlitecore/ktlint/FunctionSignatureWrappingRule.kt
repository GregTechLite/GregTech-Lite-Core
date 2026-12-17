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
import com.pinterest.ktlint.rule.engine.core.api.column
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
        const val SINGLE_LINE_MESSAGE =
            "Function signature fits within max_line_length; collapse parameters to a single line"
        const val HANGING_MESSAGE =
            "Function signature exceeds max_line_length; align parameters in hanging layout"
        const val INDENTED_MESSAGE =
            "Hanging parameter layout exceeds max_line_length; place each parameter on an indented line"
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
        val widths = projectedSignatureWidths(node, leftParenthesis, rightParenthesis, parameters) ?: return

        when
        {
            widths.singleLineLength <= maxLineLength -> {
                if (parameters.matchesSingleLineLayout(rightParenthesis)) return
                emit(node.startOffset, SINGLE_LINE_MESSAGE, true).ifAutocorrectAllowed {
                    formatSingleLine(parameters, rightParenthesis)
                }
            }
            widths.hangingMaxLineLength <= maxLineLength -> {
                val hangingIndent = " ".repeat(leftParenthesis.column)
                if (parameters.matchesHangingLayout(hangingIndent, rightParenthesis)) return
                emit(node.startOffset, HANGING_MESSAGE, true).ifAutocorrectAllowed {
                    formatHanging(parameters, rightParenthesis, hangingIndent)
                }
            }
            else -> {
                val parameterIndent = node.indentWithoutNewlinePrefix + indentConfig.indent
                if (parameters.matchesIndentedLayout(parameterIndent, rightParenthesis)) return
                emit(node.startOffset, INDENTED_MESSAGE, true).ifAutocorrectAllowed {
                    formatIndented(parameters, rightParenthesis, parameterIndent)
                }
            }
        }
    }

    private fun projectedSignatureWidths(functionNode: ASTNode,
                                         leftParenthesis: ASTNode,
                                         rightParenthesis: ASTNode,
                                         parameters: List<KtParameter>): SignatureWidths?
    {
        val functionKeyword = functionNode.findChildByType(FUN_KEYWORD) ?: return null
        val boundary = functionNode.findChildByType(BLOCK) ?: functionNode.findChildByType(EQ)
        val lastSignatureLeaf =
            if (boundary != null)
            {
                boundary.prevCodeLeaf ?: return null
            }
            else
            {
                functionNode.lastChildLeafOrSelf20
            }
        val signatureEnd = lastSignatureLeaf.startOffset + lastSignatureLeaf.textLength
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
        val singleLineLength = prefix.length + "(".length + parametersLength + ")".length + suffix.length

        val trailingExpressionLength =
            if (boundary?.elementType == EQ)
            {
                val lineEnd = fileText.indexOf('\n', signatureEnd).let { if (it < 0) fileText.length else it }
                val contentEnd =
                    if (lineEnd > signatureEnd && fileText[lineEnd - 1] == '\r') lineEnd - 1 else lineEnd
                fileText.substring(signatureEnd, contentEnd).length
            }
            else
            {
                0
            }

        val hangingIndentLength = leftParenthesis.column
        var hangingMaxLineLength = hangingIndentLength + parameters.first().text.length + ",".length
        for (index in 1 until parameters.lastIndex)
        {
            hangingMaxLineLength =
                maxOf(hangingMaxLineLength, hangingIndentLength + parameters[index].text.length + ",".length)
        }
        hangingMaxLineLength =
            maxOf(hangingMaxLineLength,
                  hangingIndentLength + parameters.last().text.length + ")".length + suffix.length +
                      trailingExpressionLength)

        return SignatureWidths(singleLineLength, hangingMaxLineLength)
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

    private fun formatHanging(parameters: List<KtParameter>,
                              rightParenthesis: ASTNode,
                              hangingIndent: String)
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
                parameter.node.upsertWhitespaceBeforeMe("\n$hangingIndent")
            }
        }
        rightParenthesis.prevLeaf
            ?.takeIf { it.isWhiteSpace20 }
            ?.remove()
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

    private fun formatSingleLine(parameters: List<KtParameter>,
                                 rightParenthesis: ASTNode)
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

    private fun List<KtParameter>.matchesHangingLayout(hangingIndent: String,
                                                       rightParenthesis: ASTNode): Boolean
    {
        if (first().node.firstChildLeafOrSelf20.prevLeaf?.elementType != LPAR)
            return false
        if (drop(1).any { parameter ->
                val whiteSpace = parameter.node.prevLeaf
                whiteSpace == null || !whiteSpace.isWhiteSpace20 || whiteSpace.text != "\n$hangingIndent"
            })
        {
            return false
        }
        return rightParenthesis.prevLeaf?.isWhiteSpace20 != true
    }

    private fun List<KtParameter>.matchesIndentedLayout(parameterIndent: String,
                                                        rightParenthesis: ASTNode): Boolean =
        all { parameter ->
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

    private data class SignatureWidths(val singleLineLength: Int, val hangingMaxLineLength: Int)
}
