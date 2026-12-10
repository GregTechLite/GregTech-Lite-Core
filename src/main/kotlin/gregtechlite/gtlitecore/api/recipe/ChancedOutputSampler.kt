package gregtechlite.gtlitecore.api.recipe

import gregtech.api.GTValues
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.ln1p
import kotlin.math.sqrt

/**
 * Draws the amount of successes of many independent chance rolls in one go, so a recipe multiplied by a large
 * parallel count never has to roll (or even materialise) one entry per operation.
 *
 * GT rolls a chance with a 1/10000 granularity: `ChancedOutputLogic#passesChance` accepts when
 * `nextInt(10000) <= chance`, which makes the effective probability `(chance + 1) / 10000`.
 *
 * @author RainyYC
 */
object ChancedOutputSampler
{
    private const val MAX_CHANCE = 10_000

    /** Below this expected amount, jumping from success to success is cheaper than the beta split. */
    private const val SPARSE_EXPECTED_SUCCESSES = 16.0

    /** Rolls a single chance, matching [gregtech.api.recipes.chance.output.ChancedOutputLogic] exactly. */
    fun singleSuccess(chance: Int): Boolean = chance > 0 && GTValues.RNG.nextInt(MAX_CHANCE) <= chance

    /**
     * Draws `Binomial(trials, p)` exactly, without a cap: the result is the same distribution as rolling
     * `trials` independent chances, so callers never see a truncated amount.
     */
    fun binomialSuccesses(trials: Int, chance: Int): Int
    {
        if (trials <= 0 || chance <= 0) return 0
        if (chance >= MAX_CHANCE - 1) return trials
        val probability = (chance + 1).toDouble() / MAX_CHANCE
        return sampleBinomial(trials, probability)
    }

    private fun sampleBinomial(trials: Int, probability: Double): Int
    {
        if (trials <= 0 || probability <= 0.0) return 0
        if (probability >= 1.0) return trials
        // Mirror the distribution for probabilities above one half, which keeps the beta split fast.
        if (probability > 0.5) return trials - sampleBinomial(trials, 1.0 - probability)

        if (trials * probability < SPARSE_EXPECTED_SUCCESSES) return sparseBinomial(trials, probability)

        // Split at the kth order statistic of `trials` uniform draws. Conditional on U_(k), either fewer than k
        // draws are <= p, or exactly k are and the remaining draws are uniformly rescaled.
        val k = trials / 2 + 1
        val x = beta(k.toDouble(), (trials - k + 1).toDouble())
        return if (x > probability)
        {
            sampleBinomial(k - 1, probability / x)
        }
        else
        {
            k + sampleBinomial(trials - k, (probability - x) / (1.0 - x))
        }
    }

    private fun sparseBinomial(trials: Int, probability: Double): Int
    {
        val logFailure = ln1p(-probability)
        var consumed = 0.0
        var successes = 0
        while (true)
        {
            val uniform = GTValues.RNG.nextDouble()
            consumed += floor(ln1p(-uniform) / logFailure) + 1.0
            if (consumed > trials) return successes
            successes++
        }
    }

    private fun beta(alpha: Double, beta: Double): Double
    {
        val first = gammaUnitShape(alpha)
        val second = gammaUnitShape(beta)
        return first / (first + second)
    }

    /** Marsaglia-Tsang Gamma(shape, 1) rejection sampler; all call sites have shape >= 1. */
    private fun gammaUnitShape(shape: Double): Double
    {
        val d = shape - 1.0 / 3.0
        val c = 1.0 / sqrt(9.0 * d)
        while (true)
        {
            val normal = GTValues.RNG.nextGaussian()
            val base = 1.0 + c * normal
            if (base <= 0.0) continue
            val v = base * base * base
            val uniform = GTValues.RNG.nextDouble()
            val normal2 = normal * normal
            if (uniform < 1.0 - 0.0331 * normal2 * normal2
                || ln(uniform) < 0.5 * normal2 + d * (1.0 - v + ln(v)))
            {
                return d * v
            }
        }
    }

    /** Saturated `count * multiplier`, so an uncountable amount cannot overflow into a negative count. */
    fun saturatedCount(count: Int, multiplier: Int): Int
    {
        val total = count.toLong() * multiplier.toLong()
        return total.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
    }

    /** Saturated `amount * multiplier` for int-backed fluid amounts. */
    fun saturatedAmount(amount: Int, multiplier: Int): Int = saturatedCount(amount, multiplier)
}
