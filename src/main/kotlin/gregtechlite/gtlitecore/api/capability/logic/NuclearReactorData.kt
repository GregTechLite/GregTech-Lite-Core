package gregtechlite.gtlitecore.api.capability.logic

data class NuclearReactorData(val targetTemperature: Double,
                              val safetyTemperature: Double,
                              val meltTemperature: Double,
                              val coreHeatCapacity: Double,
                              val outputMode: NuclearReactorOutputMode,
                              val passiveCoolingCoefficient: Double,
                              val naturalExponent: Double,
                              val hyperbolaPower: Double,
                              val parallelLimit: Int,
                              val baseTemperature: Double = NuclearReactorConstants.BASE_TEMPERATURE)
