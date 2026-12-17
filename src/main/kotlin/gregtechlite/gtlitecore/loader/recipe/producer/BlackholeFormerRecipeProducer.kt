package gregtechlite.gtlitecore.loader.recipe.producer

import gregtech.api.recipes.Recipe
import gregtech.api.recipes.RecipeMaps
import gregtech.api.recipes.category.GTRecipeCategory
import gregtech.api.recipes.ingredients.GTRecipeInput
import gregtech.api.recipes.ingredients.IntCircuitIngredient
import gregtech.api.unification.OreDictUnifier
import gregtech.api.unification.material.info.MaterialFlags.NO_SMASHING
import gregtech.api.unification.ore.OrePrefix.bolt
import gregtech.api.unification.ore.OrePrefix.foil
import gregtech.api.unification.ore.OrePrefix.frameGt
import gregtech.api.unification.ore.OrePrefix.ingot
import gregtech.api.unification.ore.OrePrefix.plateDense
import gregtech.api.unification.ore.OrePrefix.plateDouble
import gregtech.api.unification.ore.OrePrefix.screw
import gregtech.api.unification.ore.OrePrefix.spring
import gregtech.api.unification.ore.OrePrefix.springSmall
import gregtech.api.unification.ore.OrePrefix.wireFine
import gregtech.api.unification.ore.OrePrefix.wireGtDouble
import gregtech.api.unification.ore.OrePrefix.wireGtHex
import gregtech.api.unification.ore.OrePrefix.wireGtOctal
import gregtech.api.unification.ore.OrePrefix.wireGtQuadruple
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_BLOCK
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_BOLT
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_BOTTLE
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_CELL
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_FOIL
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_GEAR
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_GEAR_SMALL
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_INGOT
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PIPE_HUGE
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PIPE_LARGE
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PIPE_NORMAL
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PIPE_SMALL
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PIPE_TINY
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_PLATE
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_RING
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_ROD
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_ROD_LONG
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_ROTOR
import gregtech.common.items.MetaItems.SHAPE_EXTRUDER_WIRE
import gregtechlite.gtlitecore.api.extension.addRecipe
import gregtechlite.gtlitecore.api.extension.stack
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeCategories
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_EXTRUDER_DRILL_HEAD
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_EXTRUDER_ROUND
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_EXTRUDER_TURBINE_BLADE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_BLOCK
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_BOLT
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_BOTTLE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_CELL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_DRILL_HEAD
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_FOIL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_FRAME
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_GEAR
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_GEAR_SMALL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_INGOT
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PIPE_HUGE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PIPE_LARGE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PIPE_NORMAL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PIPE_SMALL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PIPE_TINY
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PLATE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_RING
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_ROD
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_ROD_LONG
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_ROTOR
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_ROUND
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_SCREW
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_SPRING
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_SPRING_SMALL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_TURBINE_BLADE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PLATE_DENSE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_PLATE_DOUBLE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE_DOUBLE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE_FINE
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE_HEX
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE_OCTAL
import gregtechlite.gtlitecore.common.item.GTLiteMetaItems.SHAPE_FIELD_WIRE_QUADRUPLE
import net.minecraft.item.ItemStack

internal object BlackholeFormerRecipeProducer
{
    // @formatter:off

    private val extruder2FieldStack = mapOf(
        SHAPE_EXTRUDER_PLATE.stack()         to SHAPE_FIELD_PLATE.stack(),
        SHAPE_EXTRUDER_ROD.stack()           to SHAPE_FIELD_ROD.stack(),
        SHAPE_EXTRUDER_BOLT.stack()          to SHAPE_FIELD_BOLT.stack(),
        SHAPE_EXTRUDER_RING.stack()          to SHAPE_FIELD_RING.stack(),
        SHAPE_EXTRUDER_CELL.stack()          to SHAPE_FIELD_CELL.stack(),
        SHAPE_EXTRUDER_INGOT.stack()         to SHAPE_FIELD_INGOT.stack(),
        SHAPE_EXTRUDER_WIRE.stack()          to SHAPE_FIELD_WIRE.stack(),
        SHAPE_EXTRUDER_PIPE_TINY.stack()     to SHAPE_FIELD_PIPE_TINY.stack(),
        SHAPE_EXTRUDER_PIPE_SMALL.stack()    to SHAPE_FIELD_PIPE_SMALL.stack(),
        SHAPE_EXTRUDER_PIPE_NORMAL.stack()   to SHAPE_FIELD_PIPE_NORMAL.stack(),
        SHAPE_EXTRUDER_PIPE_LARGE.stack()    to SHAPE_FIELD_PIPE_LARGE.stack(),
        SHAPE_EXTRUDER_PIPE_HUGE.stack()     to SHAPE_FIELD_PIPE_HUGE.stack(),
        SHAPE_EXTRUDER_BLOCK.stack()         to SHAPE_FIELD_BLOCK.stack(),
        SHAPE_EXTRUDER_GEAR.stack()          to SHAPE_FIELD_GEAR.stack(),
        SHAPE_EXTRUDER_BOTTLE.stack()        to SHAPE_FIELD_BOTTLE.stack(),
        SHAPE_EXTRUDER_FOIL.stack()          to SHAPE_FIELD_FOIL.stack(),
        SHAPE_EXTRUDER_GEAR_SMALL.stack()    to SHAPE_FIELD_GEAR_SMALL.stack(),
        SHAPE_EXTRUDER_ROD_LONG.stack()      to SHAPE_FIELD_ROD_LONG.stack(),
        SHAPE_EXTRUDER_ROTOR.stack()         to SHAPE_FIELD_ROTOR.stack(),
        SHAPE_EXTRUDER_ROUND.stack()         to SHAPE_FIELD_ROUND.stack(),
        SHAPE_EXTRUDER_TURBINE_BLADE.stack() to SHAPE_FIELD_TURBINE_BLADE.stack(),
        SHAPE_EXTRUDER_DRILL_HEAD.stack()    to SHAPE_FIELD_DRILL_HEAD.stack())

    private val prefix2FieldStack = mapOf(
        frameGt            to SHAPE_FIELD_FRAME.stack(),
        wireGtDouble       to SHAPE_FIELD_WIRE_DOUBLE.stack(),
        wireGtQuadruple    to SHAPE_FIELD_WIRE_QUADRUPLE.stack(),
        wireGtOctal        to SHAPE_FIELD_WIRE_OCTAL.stack(),
        wireGtHex          to SHAPE_FIELD_WIRE_HEX.stack(),
        wireFine           to SHAPE_FIELD_WIRE_FINE.stack(),
        plateDouble        to SHAPE_FIELD_PLATE_DOUBLE.stack(),
        plateDense         to SHAPE_FIELD_PLATE_DENSE.stack(),
        foil               to SHAPE_FIELD_FOIL.stack(),
        spring             to SHAPE_FIELD_SPRING.stack(),
        springSmall        to SHAPE_FIELD_SPRING_SMALL.stack())

    fun produce()
    {
        RecipeMaps.EXTRUDER_RECIPES.recipeList.forEach { recipe ->
            val (shapeInput, shapeField) = recipe.inputs.firstNotNullOfOrNull{ input ->
                input.shapeFieldStack()?.let { input to it }
            } ?: return@forEach

            val inputs = recipe.inputs.filterNot { it === shapeInput }
            addRecipe(recipe, shapeField, inputs, recipe.outputs)

            val boltOutput = recipe.outputs.firstOrNull() ?: return@forEach
            if (OreDictUnifier.getPrefix(boltOutput) == bolt)
            {
                addRecipe(recipe, SHAPE_FIELD_SCREW.stack(), inputs, recipe.outputs.map { stack ->
                    OreDictUnifier.getMaterial(stack)?.material?.let { material ->
                        OreDictUnifier.get(screw, material, stack.count)
                    } ?: stack
                })
            }
        }

        listOf(RecipeMaps.WIREMILL_RECIPES, RecipeMaps.ASSEMBLER_RECIPES, RecipeMaps.BENDER_RECIPES)
            .forEach { it.recipeList.forEach(::transcribeRecipe) }

        RecipeMaps.FORMING_PRESS_RECIPES.recipeList.forEach { recipe ->
            copyRecipe(recipe, GTLiteRecipeCategories.BLACKHOLE_STAMPING)
        }
    }

    private fun transcribeRecipe(recipe: Recipe)
    {
        val output = recipe.outputs.firstOrNull() ?: return
        val outputPrefix = OreDictUnifier.getPrefix(output) ?: return
        val shapeField = prefix2FieldStack[outputPrefix] ?: return

        if (outputPrefix in setOf(spring, springSmall))
        {
            addIngotFormedRecipe(recipe, shapeField, output)
            return
        }

        if (outputPrefix == foil && !recipe.isMetalIngotFoilRecipe())
            return

        val circuit = recipe.inputs.firstOrNull { it is IntCircuitIngredient }
        addRecipe(recipe, shapeField, recipe.inputs.filterNot { it === circuit }, recipe.outputs)
    }

    private fun addIngotFormedRecipe(recipe: Recipe, shapeField: ItemStack, output: ItemStack)
    {
        val material = OreDictUnifier.getMaterial(output)?.material ?: return
        GTLiteRecipeMaps.BLACKHOLE_FORMING_RECIPES.addRecipe {
            notConsumable(shapeField)
            input(ingot, material)
            outputs(recipe.outputs)
            EUt(recipe.eUt)
            duration(recipe.duration)
            category(GTLiteRecipeCategories.BLACKHOLE_SHAPING)
        }
    }

    private fun addRecipe(recipe: Recipe,
                          shapeField: ItemStack,
                          inputs: List<GTRecipeInput>,
                          outputs: List<ItemStack>,
                          category: GTRecipeCategory = GTLiteRecipeCategories.BLACKHOLE_SHAPING)
    {
        GTLiteRecipeMaps.BLACKHOLE_FORMING_RECIPES.addRecipe {
            notConsumable(shapeField)
            inputIngredients(inputs)
            outputs(outputs)
            EUt(recipe.eUt)
            duration(recipe.duration)
            category(category)
        }
    }

    private fun copyRecipe(recipe: Recipe, category: GTRecipeCategory = GTLiteRecipeCategories.BLACKHOLE_SHAPING)
    {
        GTLiteRecipeMaps.BLACKHOLE_FORMING_RECIPES.addRecipe {
            inputIngredients(recipe.inputs)
            outputs(recipe.outputs)
            EUt(recipe.eUt)
            duration(recipe.duration)
            category(category)
        }
    }

    private fun GTRecipeInput.shapeFieldStack(): ItemStack?
        = inputStacks?.firstNotNullOfOrNull {
            extruder2FieldStack.entries.firstOrNull { (extruder, _) -> extruder.isItemEqual(it) }?.value
        }

    private fun Recipe.isMetalIngotFoilRecipe(): Boolean
    {
        val output = outputs.firstOrNull() ?: return false
        val material = OreDictUnifier.getMaterial(output)?.material ?: return false
        if (material.hasFlag(NO_SMASHING))
            return false
        return inputs.any { input -> input.inputStacks?.any { OreDictUnifier.getPrefix(it) == ingot } == true }
    }

    // @formatter: on
}