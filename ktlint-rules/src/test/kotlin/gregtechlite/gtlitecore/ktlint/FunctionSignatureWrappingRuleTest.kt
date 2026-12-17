package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class FunctionSignatureWrappingRuleTest
{
    private val assertThat = assertThatRule { FunctionSignatureWrappingRule() }

    private companion object
    {
        const val SINGLE_LINE_MESSAGE =
            "Function signature fits within max_line_length; collapse parameters to a single line"
        const val HANGING_MESSAGE =
            "Function signature exceeds max_line_length; align parameters in hanging layout"
        const val INDENTED_MESSAGE =
            "Hanging parameter layout exceeds max_line_length; place each parameter on an indented line"
    }

    @Test
    fun `signature within max line length remains on one line`()
    {
        val code =
            """
            fun value(first: Int, second: Int): Int = first + second
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 60)
            .hasNoLintViolations()
    }

    @Test
    fun `signature exceeding max line length uses hanging layout when hanging fits`()
    {
        val code =
            """
            fun value(first: Int, second: String, third: Boolean): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(first: Int,
                      second: String,
                      third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasLintViolation(1, 1, HANGING_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `signature uses indented layout when hanging exceeds max line length`()
    {
        val code =
            """
            fun value(first: Int, second: String, third: Boolean): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(
                first: Int,
                second: String,
                third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 29)
            .hasLintViolation(1, 1, INDENTED_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `hanging signature within max line length is unchanged`()
    {
        val code =
            """
            fun value(first: Int,
                      second: String,
                      third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasNoLintViolations()
    }

    @Test
    fun `indented signature within max line length is unchanged`()
    {
        val code =
            """
            fun value(
                first: Int,
                second: String,
                third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 29)
            .hasNoLintViolations()
    }

    @Test
    fun `indented layout is reflowed to hanging when hanging fits`()
    {
        val code =
            """
            fun value(
                first: Int,
                second: String,
                third: Boolean): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(first: Int,
                      second: String,
                      third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasLintViolation(1, 1, HANGING_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `hanging layout is reflowed to indented when hanging exceeds max`()
    {
        val code =
            """
            fun value(first: Int,
                      second: String,
                      third: Boolean): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(
                first: Int,
                second: String,
                third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 29)
            .hasLintViolation(1, 1, INDENTED_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `indented signature at max line length collapses to a single line`()
    {
        val code =
            """
            fun value(
                first: Int,
                second: Long): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(first: Int, second: Long): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 40)
            .hasLintViolation(1, 1, SINGLE_LINE_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `multiline signature within max line length collapses to a single line`()
    {
        val code =
            """
            fun value(
                first: Int,
                second: Long
            ): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(first: Int, second: Long): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 40)
            .hasLintViolation(1, 1, SINGLE_LINE_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `hanging signature within max line length collapses to a single line`()
    {
        val code =
            """
            fun value(first: Int,
                      second: Long): Int = 0
            """.trimIndent()
        val formattedCode =
            """
            fun value(first: Int, second: Long): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 40)
            .hasLintViolation(1, 1, SINGLE_LINE_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `indented layout is calculated from the indented line`()
    {
        val code =
            """
            class Holder {
                fun value(first: Int, second: String, third: Boolean): Int = 0
            }
            """.trimIndent()
        val formattedCode =
            """
            class Holder {
                fun value(
                    first: Int,
                    second: String,
                    third: Boolean): Int = 0
            }
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 33)
            .hasLintViolation(2, 5, INDENTED_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `example function signature uses hanging layout when hanging fits`()
    {
        val code =
            """
            object Loader {
                fun loadBlockModel(iconType: MaterialIconType, iconSet: MaterialIconSet, variant: String? = null): ModelResourceLocation
                {
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            object Loader {
                fun loadBlockModel(iconType: MaterialIconType,
                                   iconSet: MaterialIconSet,
                                   variant: String? = null): ModelResourceLocation
                {
                }
            }
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 120)
            .hasLintViolation(2, 5, HANGING_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `long function type parameter uses indented layout when hanging exceeds max`()
    {
        val code =
            """
            class Holder {
                override fun beforeVisitChildNodes(node: ASTNode, emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
                {
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            class Holder {
                override fun beforeVisitChildNodes(
                    node: ASTNode,
                    emit: (offset: Int, errorMessage: String, canBeAutoCorrected: Boolean) -> AutocorrectDecision)
                {
                }
            }
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 120)
            .hasLintViolation(2, 5, INDENTED_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `trailing expression body counts toward hanging line width`()
    {
        val code =
            """
            fun value(first: Int, second: Int): Int = 1234567890
            """.trimIndent()
        val formattedCode =
            """
            fun value(
                first: Int,
                second: Int): Int = 1234567890
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 35)
            .hasLintViolation(1, 1, INDENTED_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `single parameter is unchanged`()
    {
        val code =
            """
            fun value(first: Int): Int = first
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 10)
            .hasNoLintViolations()
    }

    @Test
    fun `parameter list with comments is skipped`()
    {
        val code =
            """
            fun value(first: Int, /* comment */ second: Int): Int = first + second
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 20)
            .hasNoLintViolations()
    }
}
