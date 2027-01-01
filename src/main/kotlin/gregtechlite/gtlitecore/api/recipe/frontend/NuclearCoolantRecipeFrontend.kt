package gregtechlite.gtlitecore.api.recipe.frontend

import gregtech.api.unification.material.Material
import net.minecraftforge.fluids.Fluid

private val innerCoolants = linkedMapOf<Fluid, NuclearCoolant>()

object NuclearCoolantRecipeFrontend : Map<Fluid, NuclearCoolant> by innerCoolants
{
    fun clear() = innerCoolants.clear() // TODO: Why linked hash map cannot access clear? make it sense.

    internal fun register(coolant: NuclearCoolant)
    {
        require(coolant.coldTemperature > 0.0) { "Cold coolant temperature must be positive: ${coolant.coolant.name}" }
        require(coolant.overheat.temperature > coolant.coldTemperature) { "Overheat coolant temperature must be above the cold coolant temperature: ${coolant.coolant.name}" }
        require(coolant.supercritical.temperature > coolant.overheat.temperature) { "Supercritical coolant temperature must be above the overheat coolant temperature: ${coolant.coolant.name}" }
        require(coolant.overheat.energyDensity > 0.0) { "Overheat energy density must be positive: ${coolant.coolant.name}" }
        require(coolant.supercritical.energyDensity > coolant.overheat.energyDensity) { "Supercritical energy density must be above the overheat energy density: ${coolant.coolant.name}" }
        require(coolant.conductivity > 0.0) { "Coolant conductivity must be positive: ${coolant.coolant.name}" }
        require(coolant.overheat.fluid != coolant.coolant && coolant.supercritical.fluid != coolant.coolant) { "Coolant output must differ from the coolant input: ${coolant.coolant.name}" }
        require(coolant.overheat.fluid != coolant.supercritical.fluid) { "Overheat and supercritical coolant outputs must differ: ${coolant.coolant.name}" }
        val previousCoolant = innerCoolants.put(coolant.coolant, coolant)
        require(previousCoolant == null) { "Duplicate coolant: ${coolant.coolant.name}" }
    }
}

fun registerCoolant(coolant: Material,
                    overheat: NuclearCoolantData,
                    supercritical: NuclearCoolantData,
                    conductivity: Double)
{
    NuclearCoolantRecipeFrontend.register(NuclearCoolant(coolant.fluid, 300.0, overheat, supercritical, conductivity))
}
