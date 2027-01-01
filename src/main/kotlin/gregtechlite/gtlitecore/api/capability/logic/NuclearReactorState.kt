package gregtechlite.gtlitecore.api.capability.logic

data class NuclearReactorState(val coreHeat: Double,
                               val batch: NuclearReactorBatch?,
                               val meltdown: Boolean)
