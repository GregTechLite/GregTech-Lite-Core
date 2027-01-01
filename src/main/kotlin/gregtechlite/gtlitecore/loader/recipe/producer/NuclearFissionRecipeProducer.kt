package gregtechlite.gtlitecore.loader.recipe.producer

import gregtech.api.GTValues.LV
import gregtech.api.GTValues.VA
import gregtech.api.recipes.RecipeMaps.THERMAL_CENTRIFUGE_RECIPES
import gregtech.api.unification.material.Material
import gregtech.api.unification.material.Materials.Actinium
import gregtech.api.unification.material.Materials.Americium
import gregtech.api.unification.material.Materials.Astatine
import gregtech.api.unification.material.Materials.Berkelium
import gregtech.api.unification.material.Materials.Caesium
import gregtech.api.unification.material.Materials.Californium
import gregtech.api.unification.material.Materials.Curium
import gregtech.api.unification.material.Materials.Einsteinium
import gregtech.api.unification.material.Materials.Fermium
import gregtech.api.unification.material.Materials.Hafnium
import gregtech.api.unification.material.Materials.Lawrencium
import gregtech.api.unification.material.Materials.Lutetium
import gregtech.api.unification.material.Materials.Mendelevium
import gregtech.api.unification.material.Materials.Naquadah
import gregtech.api.unification.material.Materials.NaquadahEnriched
import gregtech.api.unification.material.Materials.Naquadria
import gregtech.api.unification.material.Materials.Neptunium
import gregtech.api.unification.material.Materials.Nobelium
import gregtech.api.unification.material.Materials.Plutonium239
import gregtech.api.unification.material.Materials.Plutonium241
import gregtech.api.unification.material.Materials.Polonium
import gregtech.api.unification.material.Materials.Protactinium
import gregtech.api.unification.material.Materials.Radium
import gregtech.api.unification.material.Materials.Rhenium
import gregtech.api.unification.material.Materials.Scandium
import gregtech.api.unification.material.Materials.Steel
import gregtech.api.unification.material.Materials.Thorium
import gregtech.api.unification.material.Materials.Trinium
import gregtech.api.unification.material.Materials.Uranium
import gregtech.api.unification.material.Materials.Uranium235
import gregtech.api.unification.material.Materials.Uranium238
import gregtech.api.unification.ore.OrePrefix.dust
import gregtechlite.gtlitecore.api.extension.EUt
import gregtechlite.gtlitecore.api.extension.addRecipe
import gregtechlite.gtlitecore.api.extension.duration
import gregtechlite.gtlitecore.api.min
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.MOX
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.Plutonium244
import gregtechlite.gtlitecore.api.unification.ore.GTLiteOrePrefix.fuelRodDepleted
import gregtechlite.gtlitecore.api.unification.ore.GTLiteOrePrefix.fuelRodEnrichedDepleted
import gregtechlite.gtlitecore.api.unification.ore.GTLiteOrePrefix.fuelRodHighDensityDepleted

internal object NuclearFissionRecipeProducer
{

    // @formatter:off
    fun produce()
    {
        //    Th
        //   /  \
        // U238  Pa
        depletedRodRecycling(Thorium, Protactinium, Uranium238)

        //    Pa
        //   /  \
        // U235  U
        depletedRodRecycling(Protactinium, Uranium, Uranium235)

        //    U
        //   / \
        // Ac   Np
        depletedRodRecycling(Uranium, Neptunium, Actinium)

        //     Np
        //    /  \
        // Pu241 Pu239
        depletedRodRecycling(Neptunium, Plutonium239, Plutonium241)

        //   Pu239
        //   /   \
        // Pu244  Am
        depletedRodRecycling(Plutonium239, Americium, Plutonium244)

        //   Am
        //  /  \
        // Lu  Cm
        depletedRodRecycling(Americium, Curium, Lutetium)

        //   Cm
        //  /  \
        // Hf   Bk
        depletedRodRecycling(Curium, Berkelium, Hafnium)

        //   Bk
        //  /  \
        // Re   Cf
        depletedRodRecycling(Berkelium, Californium, Rhenium)

        //   Cf
        //  /  \
        // Es  Sc
        depletedRodRecycling(Californium, Einsteinium, Scandium)

        //   Es
        //  /  \
        // Po  Fm
        depletedRodRecycling(Einsteinium, Fermium, Polonium)

        //   Fm
        //  /  \
        // At  Md
        depletedRodRecycling(Fermium, Mendelevium, Astatine)

        //   Md
        //  /  \
        // Lr  No
        depletedRodRecycling(Mendelevium, Nobelium, Lawrencium)

        //    Nq
        //   /  \
        // U235 Nq+
        depletedRodRecycling(Naquadah, NaquadahEnriched, Uranium235)

        //  Nq+
        //  /  \
        // Cs  *Nq*
        depletedRodRecycling(NaquadahEnriched, Naquadria, Caesium)

        //  *Nq*
        //  /  \
        // Ke   Ra
        depletedRodRecycling(Naquadria, Trinium, Radium)

        //    MOX
        //   /   \
        // Pu239 U235
        depletedRodRecycling(MOX, Uranium235, Plutonium239)
    }

    private fun depletedRodRecycling(fissionElement: Material, nextFissionElement: Material, byproductElement: Material)
    {
        THERMAL_CENTRIFUGE_RECIPES.addRecipe {
            input(fuelRodDepleted, fissionElement)
            output(dust, Steel, 2)
            output(dust, fissionElement, 2)
            output(dust, byproductElement)
            output(dust, nextFissionElement)
            EUt(VA[LV])
            duration(1.min)
        }

        THERMAL_CENTRIFUGE_RECIPES.addRecipe {
            input(fuelRodEnrichedDepleted, fissionElement)
            output(dust, Steel, 4)
            output(dust, fissionElement, 4)
            output(dust, byproductElement, 2)
            output(dust, nextFissionElement, 2)
            EUt(VA[LV])
            duration(1.min)
        }

        THERMAL_CENTRIFUGE_RECIPES.addRecipe {
            input(fuelRodHighDensityDepleted, fissionElement)
            output(dust, Steel, 8)
            output(dust, fissionElement, 8)
            output(dust, byproductElement, 4)
            output(dust, nextFissionElement, 4)
            EUt(VA[LV])
            duration(1.min)
        }
    }

    // @formatter:on

}
