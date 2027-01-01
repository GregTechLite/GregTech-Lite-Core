package gregtechlite.gtlitecore.api.recipe.frontend

import gregtech.api.unification.material.Material
import gregtech.api.unification.ore.OrePrefix
import gregtechlite.gtlitecore.api.unification.ore.GTLiteOrePrefix
import net.minecraft.item.Item
import net.minecraft.item.ItemStack
import net.minecraftforge.fluids.Fluid

data class NuclearFuelStats(val totalEnergy: Double,
                            val innateRelease: Double,
                            val exchangeCapacity: Double,
                            val lossCoefficient: Double)

enum class NuclearFuelRodType(val fuelPrefix: OrePrefix,
                              val depletedPrefix: OrePrefix,
                              val energyFactor: Double,
                              val exchangeFactor: Double)
{
    SINGLE(GTLiteOrePrefix.fuelRod, GTLiteOrePrefix.fuelRodDepleted, 1.0, 1.0),
    ENRICHED(GTLiteOrePrefix.fuelRodEnriched, GTLiteOrePrefix.fuelRodEnrichedDepleted, 2.0, 1.75),
    HIGH_DENSITY(GTLiteOrePrefix.fuelRodHighDensity, GTLiteOrePrefix.fuelRodHighDensityDepleted, 4.0, 2.5)
}

data class NuclearFuelKey(val item: Item, val metadata: Int)

data class NuclearFuel(val material: Material,
                       val rodType: NuclearFuelRodType,
                       val fuel: ItemStack,
                       val depleted: ItemStack,
                       val stats: NuclearFuelStats)
{
    val key: NuclearFuelKey
        get() = NuclearFuelKey(fuel.item, fuel.itemDamage)

    val id: String
        get() = "${fuel.item.registryName}@${fuel.itemDamage}"
}

data class NuclearCoolantData(val fluid: Fluid, val temperature: Double, val energyDensity: Double)

data class NuclearCoolant(val coolant: Fluid,
                          val coldTemperature: Double,
                          val overheat: NuclearCoolantData,
                          val supercritical: NuclearCoolantData,
                          val conductivity: Double)
