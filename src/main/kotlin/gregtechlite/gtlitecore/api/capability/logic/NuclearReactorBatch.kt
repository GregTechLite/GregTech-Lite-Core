package gregtechlite.gtlitecore.api.capability.logic

data class NuclearReactorBatch(val rods: Int,
                               val totalEnergy: Double,
                               val remainingEnergy: Double,
                               val innateRelease: Double,
                               val exchangeCapacity: Double,
                               val lossCoefficient: Double)

enum class NuclearReactorBatchSource
{
    NONE,
    INITIAL,
    CURRENT,
    CANDIDATE
}
