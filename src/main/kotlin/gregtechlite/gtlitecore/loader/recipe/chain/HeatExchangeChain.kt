package gregtechlite.gtlitecore.loader.recipe.chain

import gregtech.api.GTValues.L
import gregtech.api.unification.material.Materials.DistilledWater
import gregtechlite.gtlitecore.api.extension.addRecipe
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.HOT_COOLANT_TURBINE_FUELS
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.SUPERCRITICAL_FLUID_TURBINE_FUELS
import gregtechlite.gtlitecore.api.s
import gregtechlite.gtlitecore.api.t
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

internal object HeatExchangeChain
{

    // @formatter:off

    fun init()
    {
        // TODO: balance?
        // Energy per mB of hot coolant follows NuclearCoolantRegistry:
        // Steam 40/200, NaK 220/260, LBE 180/400, FLiBe 140/160, FLiNaK 170/300 (overheat/supercritical).

        // Superheated Steam
        HOT_COOLANT_TURBINE_FUELS.addRecipe {
            fluidInputs(SuperheatedSteam.getFluid(320))
            fluidOutputs(DistilledWater.getFluid(2))
            EUt(128)
            duration(100.t)
        }

        // Superheated Eutatic Sodium Potassium
        HOT_COOLANT_TURBINE_FUELS.addRecipe {
            fluidInputs(SuperheatedSodiumPotassiumEutatic.getFluid(L))
            fluidOutputs(SodiumPotassiumEutatic.getFluid(L))
            EUt(500)
            duration(22.s)
        }

        // Superheated Eutatic Lead Bismuth
        HOT_COOLANT_TURBINE_FUELS.addRecipe {
            fluidInputs(SuperheatedLeadBismuthEutatic.getFluid(L))
            fluidOutputs(LeadBismuthEutatic.getFluid(L))
            EUt(450)
            duration(20.s)
        }

        // Superheated Lithium Sodium Potassium Fluorides
        HOT_COOLANT_TURBINE_FUELS.addRecipe {
            fluidInputs(SuperheatedLithiumSodiumPotassiumFluorides.getFluid(L))
            fluidOutputs(LithiumSodiumPotassiumFluorides.getFluid(L))
            EUt(425)
            duration(20.s)
        }

        // Superheated Lithium Beryllium Fluorides
        HOT_COOLANT_TURBINE_FUELS.addRecipe {
            fluidInputs(SuperheatedLithiumBerylliumFluorides.getFluid(L))
            fluidOutputs(LithiumBerylliumFluorides.getFluid(L))
            EUt(350)
            duration(20.s)
        }

        // Supercritical Steam
        SUPERCRITICAL_FLUID_TURBINE_FUELS.addRecipe {
            fluidInputs(SupercriticalSteam.getFluid(640))
            fluidOutputs(DistilledWater.getFluid(4))
            EUt(1280)
            duration(100.t)
        }

        // Supercritical Eutatic Sodium Potassium
        SUPERCRITICAL_FLUID_TURBINE_FUELS.addRecipe {
            fluidInputs(SupercriticalSodiumPotassiumEutatic.getFluid(L))
            fluidOutputs(SodiumPotassiumEutatic.getFluid(L))
            EUt(650)
            duration(20.s)
        }

        // Supercritical Eutatic Lead Bismuth
        SUPERCRITICAL_FLUID_TURBINE_FUELS.addRecipe {
            fluidInputs(SupercriticalLeadBismuthEutatic.getFluid(L))
            fluidOutputs(LeadBismuthEutatic.getFluid(L))
            EUt(1000)
            duration(20.s)
        }

        // Supercritical Lithium Sodium Potassium Fluorides
        SUPERCRITICAL_FLUID_TURBINE_FUELS.addRecipe {
            fluidInputs(SupercriticalLithiumSodiumPotassiumFluorides.getFluid(L))
            fluidOutputs(LithiumSodiumPotassiumFluorides.getFluid(L))
            EUt(750)
            duration(20.s)
        }

        // Supercritical Lithium Beryllium Fluorides
        SUPERCRITICAL_FLUID_TURBINE_FUELS.addRecipe {
            fluidInputs(SupercriticalLithiumBerylliumFluorides.getFluid(L))
            fluidOutputs(LithiumBerylliumFluorides.getFluid(L))
            EUt(400)
            duration(20.s)
        }
    }

    // @formatter:on

}
