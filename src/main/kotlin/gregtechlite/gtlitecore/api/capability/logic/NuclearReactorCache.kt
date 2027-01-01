package gregtechlite.gtlitecore.api.capability.logic

import gregtechlite.gtlitecore.api.recipe.frontend.NuclearCoolant
import gregtechlite.gtlitecore.api.recipe.frontend.NuclearFuelStats

data class NuclearReactorFuelCache(val stats: NuclearFuelStats, val availableRods: Int)

data class NuclearReactorCoolantCache(val coolant: NuclearCoolant, val availableAmouunt: Int, val outputCapacity: Int)
