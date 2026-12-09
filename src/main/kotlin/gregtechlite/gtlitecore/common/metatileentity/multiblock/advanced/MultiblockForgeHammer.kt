package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.LV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.RecipeMaps.COMPRESSOR_RECIPES
import gregtech.api.recipes.RecipeMaps.FORGE_HAMMER_RECIPES
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pistonCasings
import gregtechlite.gtlitecore.common.block.adapter.GTMetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockForgeHammer(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(FORGE_HAMMER_RECIPES, COMPRESSOR_RECIPES), LV, setOf(UpgradeMode.PISTON_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.8,
            parallelBase  = 4,
            parallelTiers = setOf(UpgradeMode.PISTON_CASING),
            durationBonus = 1.0,
            durationTiers = setOf(UpgradeMode.PISTON_CASING)))
    }

    companion object
    {
        private val casingState = GTMetalCasing.STEEL_SOLID.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockForgeHammer(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("SCC", "C#C", "CPC", "CCC")
        .where('S', selfPredicate())
        .where('C', states(casingState)
            .setMinGlobalLimited(2)
            .or(autoAbilities(true, true, true, true, false, false, false)))
        .where('P', pistonCasings(starterTier))
        .where('#', air())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = Textures.SOLID_STEEL_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.FORGE_HAMMER_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, player: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(4, UpgradeMode.PISTON_CASING)
            addDurationInfo(100, UpgradeMode.VOLTAGE_TIER)
            addEnergyInfo(20)
        }
    }

    override fun canBeDistinct() = true
}