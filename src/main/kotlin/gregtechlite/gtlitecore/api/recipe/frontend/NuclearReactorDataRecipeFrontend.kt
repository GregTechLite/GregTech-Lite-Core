package gregtechlite.gtlitecore.api.recipe.frontend

import gregtech.api.unification.OreDictUnifier
import gregtech.api.unification.material.Material
import gregtech.api.unification.material.Materials
import gregtech.api.unification.material.Materials.Steam
import gregtechlite.gtlitecore.api.LOGGER
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.LeadBismuthEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.LithiumBerylliumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.LithiumSodiumPotassiumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SodiumPotassiumEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SupercriticalLeadBismuthEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SupercriticalLithiumBerylliumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SupercriticalLithiumSodiumPotassiumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SupercriticalSodiumPotassiumEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SupercriticalSteam
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SuperheatedLeadBismuthEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SuperheatedLithiumBerylliumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SuperheatedLithiumSodiumPotassiumFluorides
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SuperheatedSodiumPotassiumEutatic
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.SuperheatedSteam
import kotlin.math.sqrt

internal object NuclearReactorDataRecipeFrontend
{
    private const val BASE_ROD_ENERGY = 10_000_000.0
    private const val BASE_ROD_INNATE_RELEASE = 1_000.0
    private const val BASE_ROD_EXCHANGE_CAPACITY = 100.0
    private const val LOSS_COEFFICIENT_EXCESS = 0.03

    private data class FuelMaterial(val material: Material, val power: Double)

    private val fuelMaterials = listOf(
        FuelMaterial(Materials.Thorium, 1.0),
        FuelMaterial(Materials.Protactinium, 1.25),
        FuelMaterial(Materials.Uranium, 1.5),
        FuelMaterial(Materials.Neptunium, 2.0),
        FuelMaterial(Materials.Plutonium239, 2.5),
        FuelMaterial(Materials.Americium, 4.0),
        FuelMaterial(Materials.Curium, 5.0),
        FuelMaterial(Materials.Berkelium, 7.0),
        FuelMaterial(Materials.Californium, 8.5),
        FuelMaterial(Materials.Einsteinium, 10.0),
        FuelMaterial(Materials.Fermium, 14.0),
        FuelMaterial(Materials.Mendelevium, 16.0),
        FuelMaterial(Materials.Naquadah, 3.0),
        FuelMaterial(Materials.NaquadahEnriched, 6.0),
        FuelMaterial(Materials.Naquadria, 11.0),
        FuelMaterial(GTLiteMaterials.MOX, 3.5)
    )

    internal fun init()
    {
        NuclearFuelRecipeFrontend.clear()
        NuclearCoolantRecipeFrontend.clear()
        registerFuels()
        registerCoolants()
    }

    private fun registerFuels()
    {
        for (fuel in fuelMaterials)
        {
            for (rodType in NuclearFuelRodType.entries)
            {
                val fuelStack = OreDictUnifier.get(rodType.fuelPrefix, fuel.material)
                val depletedStack = OreDictUnifier.get(rodType.depletedPrefix, fuel.material)
                if (fuelStack.isEmpty || depletedStack.isEmpty)
                {
                    LOGGER.error("Missing nuclear fuel items for {} {}; skipped.", fuel.material, rodType)
                    continue
                }
                val energyFactor = rodType.energyFactor
                val stats = NuclearFuelStats(
                    totalEnergy = BASE_ROD_ENERGY * fuel.power * energyFactor,
                    innateRelease = BASE_ROD_INNATE_RELEASE * fuel.power * energyFactor,
                    exchangeCapacity = BASE_ROD_EXCHANGE_CAPACITY * fuel.power * rodType.exchangeFactor,
                    // Higher power fuels keep the same base release ratio and get a lower loss tax.
                    lossCoefficient = 1.0 + LOSS_COEFFICIENT_EXCESS / sqrt(fuel.power))
                NuclearFuelRecipeFrontend.register(NuclearFuel(fuel.material, rodType, fuelStack, depletedStack, stats))
            }
        }
    }

    private fun registerCoolants()
    {
        registerCoolant(Steam,
                        NuclearCoolantData(SuperheatedSteam.fluid, 500.0, 40.0),
                        NuclearCoolantData(SupercriticalSteam.fluid, 900.0, 200.0),
                        4.0)
        registerCoolant(SodiumPotassiumEutatic,
                        NuclearCoolantData(SuperheatedSodiumPotassiumEutatic.fluid, 600.0, 220.0),
                        NuclearCoolantData(SupercriticalSodiumPotassiumEutatic.fluid, 1000.0, 260.0),
                        2.5)
        registerCoolant(LeadBismuthEutatic,
                        NuclearCoolantData(SuperheatedLeadBismuthEutatic.fluid, 650.0, 180.0),
                        NuclearCoolantData(SupercriticalLeadBismuthEutatic.fluid, 1150.0, 400.0),
                        1.5)
        registerCoolant(LithiumBerylliumFluorides,
                        NuclearCoolantData(SuperheatedLithiumBerylliumFluorides.fluid, 550.0, 140.0),
                        NuclearCoolantData(SupercriticalLithiumBerylliumFluorides.fluid, 950.0, 160.0),
                        6.0)
        registerCoolant(LithiumSodiumPotassiumFluorides,
                        NuclearCoolantData(SuperheatedLithiumSodiumPotassiumFluorides.fluid, 600.0, 170.0),
                        NuclearCoolantData(SupercriticalLithiumSodiumPotassiumFluorides.fluid, 1050.0, 300.0),
                        4.0)
    }
}
