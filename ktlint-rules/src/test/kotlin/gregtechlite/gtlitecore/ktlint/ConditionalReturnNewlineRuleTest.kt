package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import com.pinterest.ktlint.test.LintViolation
import org.junit.jupiter.api.Test

class ConditionalReturnNewlineRuleTest
{
    private val assertThat = assertThatRule { ConditionalReturnNewlineRule() }

    private companion object
    {
        const val MESSAGE = "Return with a value in an if/else or when branch must start on a new line"
    }

    @Test
    fun `return with a value after if condition starts on a new line`()
    {
        val code =
            """
            fun value(ready: Boolean): Int {
                if (ready) return 1
                return 0
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(ready: Boolean): Int {
                if (ready)
                    return 1
                return 0
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(2, 5, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `return with a value in both if branches starts on new lines`()
    {
        val code =
            """
            fun value(ready: Boolean): Int {
                if (ready) return 1 else return 0
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(ready: Boolean): Int {
                if (ready)
                    return 1
                else
                    return 0
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(2, 5, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `return with a value after when arrow starts on a new line`()
    {
        val code =
            """
            fun value(input: Int): Int {
                when (input) {
                    1 -> return 10
                    else -> return 20
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: Int): Int {
                when (input) {
                    1 ->
                        return 10
                    else ->
                        return 20
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolations(
                LintViolation(3, 9, MESSAGE),
                LintViolation(4, 9, MESSAGE),
            ).isFormattedAs(formattedCode)
    }

    @Test
    fun `bare return remains inline`()
    {
        val code =
            """
            fun value(ready: Boolean) {
                if (ready) return
            }
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }

    @Test
    fun `continue and break remain inline`()
    {
        val code =
            """
            fun values(input: List<Int>) {
                for (value in input) {
                    if (value == 0) continue
                    if (value < 0) break
                }
            }
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }

    @Test
    fun `return already on a new line is unchanged`()
    {
        val code =
            """
            fun value(ready: Boolean): Int {
                if (ready)
                    return 1
                return 0
            }
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }
}
