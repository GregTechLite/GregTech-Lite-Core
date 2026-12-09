package gregtechlite.gtlitecore.loader.recipe.machine.casing

import gregtech.api.GTValues.LV
import gregtech.api.GTValues.MAX
import gregtech.api.GTValues.VH
import gregtech.api.recipes.RecipeMaps.ASSEMBLER_RECIPES
import gregtech.api.unification.material.MarkerMaterials.Tier
import gregtech.api.unification.material.Materials.Steel
import gregtech.api.unification.ore.OrePrefix.circuit
import gregtech.api.unification.ore.OrePrefix.foil
import gregtech.api.unification.ore.OrePrefix.frameGt
import gregtech.api.unification.ore.OrePrefix.gear
import gregtech.api.unification.ore.OrePrefix.gearSmall
import gregtech.api.unification.ore.OrePrefix.plate
import gregtech.api.unification.ore.OrePrefix.plateDouble
import gregtech.api.unification.ore.OrePrefix.ring
import gregtech.api.unification.ore.OrePrefix.rotor
import gregtech.api.unification.ore.OrePrefix.round
import gregtech.api.unification.ore.OrePrefix.spring
import gregtech.api.unification.ore.OrePrefix.wireFine
import gregtech.api.unification.ore.OrePrefix.wireGtSingle
import gregtech.api.unification.stack.UnificationEntry
import gregtech.loaders.recipe.CraftingComponent
import gregtechlite.gtlitecore.api.extension.EUt
import gregtechlite.gtlitecore.api.extension.addRecipe
import gregtechlite.gtlitecore.api.s
import gregtechlite.gtlitecore.api.t
import gregtechlite.gtlitecore.loader.recipe.component.CraftingComponents
import net.minecraft.item.ItemStack

internal object ComponentCasingRecipes
{
    // @formatter:off

    fun init()
    {
        for (tier in LV..MAX)
        {
            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(ring, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.MOTOR.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.MOTOR_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(gearSmall, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.PISTON.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.PISTON_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(rotor, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.PUMP.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.PUMP_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(round, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.CONVEYOR.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.CONVEYOR_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(gear, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.ROBOT_ARM.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.ROBOT_ARM_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(foil, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.EMITTER.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.EMITTER_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(wireFine, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.SENSOR.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.SENSOR_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(plateDouble, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                inputs(CraftingComponent.FIELD_GENERATOR.getIngredient(tier) as ItemStack)
                outputs(CraftingComponents.FIELD_GENERATOR_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }

            ASSEMBLER_RECIPES.addRecipe {
                circuitMeta(9)
                input(frameGt, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material)
                input(plate, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 4)
                input(spring, ((CraftingComponent.PLATE.getIngredient(tier)) as UnificationEntry).material, 2)
                input(circuit, (CraftingComponent.CIRCUIT.getIngredient(tier) as UnificationEntry).material)
                outputs(CraftingComponents.PROCESSOR_CASING.getIngredient(tier) as ItemStack)
                EUt(VH[LV])
                duration(2.s + 10.t)
            }
        }
    }

    // @formatter:on
}