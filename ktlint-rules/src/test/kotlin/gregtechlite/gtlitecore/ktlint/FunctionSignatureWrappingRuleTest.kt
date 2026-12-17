package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.rule.engine.core.api.editorconfig.MAX_LINE_LENGTH_PROPERTY
import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import org.junit.jupiter.api.Test

class FunctionSignatureWrappingRuleTest
{
    private val assertThat = assertThatRule { FunctionSignatureWrappingRule() }

    private companion object
    {
        const val WRAP_MESSAGE = "Function signature exceeds max_line_length; place each parameter on an indented line"
        const val SINGLE_LINE_MESSAGE = "Function signature fits within max_line_length; collapse parameters to a single line"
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
    fun `signature exceeding max line length uses indented layout`()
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
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasLintViolation(1, 1, WRAP_MESSAGE)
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
    fun `indented signature above max line length is unchanged`()
    {
        val code =
            """
            fun value(
                first: Int,
                second: String,
                third: Boolean): Int = 0
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasNoLintViolations()
    }

    @Test
    fun `hanging layout exceeding max line length is reflowed to indented layout`()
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
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 50)
            .hasLintViolation(1, 1, WRAP_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `hanging layout within max line length collapses to a single line`()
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
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 60)
            .hasLintViolation(2, 5, WRAP_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `example function signature is wrapped because of its indentation`()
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
                fun loadBlockModel(
                    iconType: MaterialIconType,
                    iconSet: MaterialIconSet,
                    variant: String? = null): ModelResourceLocation
                {
                }
            }
            """.trimIndent()

        assertThat(code)
            .withEditorConfigOverride(MAX_LINE_LENGTH_PROPERTY to 120)
            .hasLintViolation(2, 5, WRAP_MESSAGE)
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
