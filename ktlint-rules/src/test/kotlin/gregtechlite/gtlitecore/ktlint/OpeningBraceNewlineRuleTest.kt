package gregtechlite.gtlitecore.ktlint

import com.pinterest.ktlint.test.KtLintAssertThat.Companion.assertThatRule
import com.pinterest.ktlint.test.LintViolation
import org.junit.jupiter.api.Test

class OpeningBraceNewlineRuleTest
{
    private val assertThat = assertThatRule { OpeningBraceNewlineRule() }

    private companion object {
        const val MESSAGE = "Opening brace must be on a new line"
        const val EMPTY_MESSAGE = "Empty blocks must use inline braces"
    }

    @Test
    fun `function body brace starts on a new line`()
    {
        val code =
            """
            fun foo() {
                println("foo")
            }
            """.trimIndent()
        val formattedCode =
            """
            fun foo()
            {
                println("foo")
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(1, 11, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `function body single-line block becomes multiline`()
    {
        val code =
            """
            fun value(input: Int): Int { return input }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: Int): Int
            {
                return input
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(1, 28, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `empty multiline function body collapses to inline braces`()
    {
        val code =
            """
            fun value(input: Int)
            {
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: Int) {}
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(2, 1, EMPTY_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `inline empty function body is unchanged`()
    {
        val code =
            """
            fun value(input: Int) {}
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }

    @Test
    fun `empty catch block uses inline braces`()
    {
        val code =
            """
            fun value()
            {
                try
                {
                    risky()
                }
                catch (_: Exception)
                {
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value()
            {
                try
                {
                    risky()
                }
                catch (_: Exception) {}
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(8, 5, EMPTY_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `empty class body uses inline braces`()
    {
        val code =
            """
            class Holder
            {
            }
            """.trimIndent()
        val formattedCode =
            """
            class Holder {}
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(2, 1, EMPTY_MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `block containing only a comment is not empty`()
    {
        val code =
            """
            fun foo()
            {
                // comment
            }
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }

    @Test
    fun `class body brace starts on a new line`()
    {
        val code =
            """
            class Holder {
                val value = 1
            }
            """.trimIndent()
        val formattedCode =
            """
            class Holder
            {
                val value = 1
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(1, 14, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `function body brace is indented with its enclosing class`()
    {
        val code =
            """
            class Holder
            {
                fun value() {
                    println("value")
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            class Holder
            {
                fun value()
                {
                    println("value")
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(3, 17, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `if body brace starts on a new line`()
    {
        val code =
            """
            fun value(ready: Boolean)
            {
                if (ready) {
                    println("ready")
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(ready: Boolean)
            {
                if (ready)
                {
                    println("ready")
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(3, 16, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `when body brace starts on a new line`()
    {
        val code =
            """
            fun value(input: Int)
            {
                when (input) {
                    1 -> println(1)
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: Int)
            {
                when (input)
                {
                    1 -> println(1)
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(3, 18, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `when entry body brace starts on a new line`()
    {
        val code =
            """
            fun value(input: Int)
            {
                when (input)
                {
                    1 -> {
                        println(1)
                    }
                    else -> println(2)
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: Int)
            {
                when (input)
                {
                    1 ->
                    {
                        println(1)
                    }
                    else -> println(2)
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(5, 14, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `lambda body brace stays on the same line`()
    {
        val code =
            """
            fun value(input: List<Int>): List<Int> {
                return input.map {
                    it + 1
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: List<Int>): List<Int>
            {
                return input.map {
                    it + 1
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolation(1, 40, MESSAGE)
            .isFormattedAs(formattedCode)
    }

    @Test
    fun `block inside lambda is formatted but lambda brace is untouched`()
    {
        val code =
            """
            fun value(input: List<Int>): List<Int> {
                return input.map {
                    if (it > 0) {
                        it
                    } else {
                        0
                    }
                }
            }
            """.trimIndent()
        val formattedCode =
            """
            fun value(input: List<Int>): List<Int>
            {
                return input.map {
                    if (it > 0)
                    {
                        it
                    } else
                    {
                        0
                    }
                }
            }
            """.trimIndent()

        assertThat(code)
            .hasLintViolations(
                LintViolation(1, 40, MESSAGE),
                LintViolation(3, 21, MESSAGE),
                LintViolation(5, 16, MESSAGE),
            ).isFormattedAs(formattedCode)
    }

    @Test
    fun `already formatted block has no violation`()
    {
        val code =
            """
            fun foo()
            {
                println("foo")
            }
            """.trimIndent()

        assertThat(code).hasNoLintViolations()
    }
}
