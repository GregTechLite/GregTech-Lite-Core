package gregtechlite.gtlitecore.common.metatileentity.multiblock

import gregtech.api.GTValues.ZPM
import gregtech.api.capability.impl.NotifiableItemStackHandler
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.BlockWorldState
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.pattern.PatternMatchContext
import gregtech.api.pattern.TraceabilityPredicate
import gregtech.api.recipes.Recipe
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.GTLiteDataCodes
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.extension.toItem
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.motorCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.pistonCasings
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.DRILLING_RECIPES
import gregtechlite.gtlitecore.api.unification.GTLiteMaterials.HSLASteel
import gregtechlite.gtlitecore.common.block.adapter.GTMetalCasing
import gregtechlite.gtlitecore.common.block.adapter.GTMultiblockCasing
import gregtechlite.gtlitecore.common.block.adapter.GTTurbineCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import gregtechlite.gtlitecore.common.block.variant.MultiblockCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.math.BlockPos
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly
import net.minecraftforge.items.IItemHandlerModifiable

class MultiblockBedrockDrillingRig(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(DRILLING_RECIPES), ZPM, setOf(UpgradeMode.PISTON_CASING, UpgradeMode.MOTOR_CASING))
{
    // Target block at drill head block in multiblock structure bottom.
    private var targetBlock: BlockPos? = null

    init
    {
        recipeMapWorkable = BedrockDrillingRigWorkableHandler(this)
    }

    companion object
    {
        private val casingState = MetalCasing.TRINAQUADALLOY.state
        private val secondCasingState = GTMetalCasing.STEEL_SOLID.state
        private val gearboxCasingState = GTTurbineCasing.TUNGSTENSTEEL_GEARBOX.state
        private val thirdCasingState = MultiblockCasing.DRILL_HEAD.state
        private val fourthCasingState = GTMultiblockCasing.GRATE_CASING.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockBedrockDrillingRig(metaTileEntityId)

    override fun formStructure(context: PatternMatchContext)
    {
        super.formStructure(context)
        targetBlock = context.get(GTLiteDataCodes.DRILL_TARGET)
        updateDrilledBlock()
    }

    override fun updateFormedValid()
    {
        updateDrilledBlock()
        super.updateFormedValid()
    }

    private fun updateDrilledBlock()
    {
        val pos = targetBlock ?: return
        inputInventory.setStackInSlot(0, world.getBlockState(pos).toItem())
    }

    override fun invalidateStructure()
    {
        super.invalidateStructure()
        targetBlock = null
    }

    override fun initializeAbilities()
    {
        super.initializeAbilities()
        inputInventory = NotifiableItemStackHandler(this, 1, this, false)
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("       ", "XXXXXXX", "X     X", "X     X", "X     X", "X     X", "X     X", "XXXXXXX")
        .aisle("       ", "X     X", "       ", " F   F ", "       ", "       ", "       ", "X  F  X")
        .aisle("       ", "X     X", "   C   ", "  FCF  ", "   C   ", "  CVC  ", "  CVC  ", "X BBB X")
        .aisle("   R   ", "X  D  X", "  COC  ", "  CQC  ", "  CGC  ", "  VGV  ", "  VGV  ", "XFBBBFX")
        .aisle("       ", "X     X", "   C   ", "  FCF  ", "   C   ", "  CSC  ", "  CVC  ", "X BBB X")
        .aisle("       ", "X     X", "       ", " F   F ", "       ", "       ", "       ", "X  F  X")
        .aisle("       ", "XXXXXXX", "X     X", "X     X", "X     X", "X     X", "X     X", "XXXXXXX")
        .where('S', selfPredicate())
        .where('X', states(casingState))
        .where('B', states(secondCasingState)
            .setMinGlobalLimited(4)
            .or(autoAbilities(true, true, false, true, false, true, true)))
        .where('C', states(secondCasingState))
        .where('D', states(thirdCasingState))
        .where('F', frames(HSLASteel))
        .where('G', states(gearboxCasingState))
        .where('V', states(fourthCasingState))
        .where('O', pistonCasings(starterTier))
        .where('Q', motorCasings(starterTier))
        .where('R', blockPredicate())
        .where(' ', any())
        .build()

    // @formatter:on

    private fun blockPredicate() = TraceabilityPredicate { blockWorldState: BlockWorldState ->
        blockWorldState.matchContext.set(GTLiteDataCodes.DRILL_TARGET, blockWorldState.pos)
        return@TraceabilityPredicate true
    }

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = Textures.SOLID_STEEL_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.PROCESSING_ARRAY_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.bedrock_drilling_rig.tooltip.1",
                               "gtlitecore.machine.bedrock_drilling_rig.tooltip.2",
                               "gtlitecore.machine.bedrock_drilling_rig.tooltip.3")
            addOverclockInfo(OverclockMode.PERFECT)
            addParallelInfo(16, UpgradeMode.PISTON_CASING)
            addDurationInfo(250, UpgradeMode.MOTOR_CASING)
            addEnergyInfo(20)
        }
    }

    override fun canBeDistinct() = false

    override fun hasMufflerMechanics() = true

    private inner class BedrockDrillingRigWorkableHandler(mte: LargeMachineMultiblockController)
        : LargeMachineRecipeLogic(mte, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT,
            eutMultiplier = 0.8,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.PISTON_CASING),
            durationBonus = 2.5,
            durationTiers = setOf(UpgradeMode.MOTOR_CASING)))
    {

        override fun getMetaTileEntity() = super.getMetaTileEntity() as MultiblockBedrockDrillingRig

        override fun setupAndConsumeRecipeInputs(recipe: Recipe, importInventory: IItemHandlerModifiable): Recipe?
        {
            if (!recipe.inputs[0].isNonConsumable)
            {
                val mte = getMetaTileEntity()
                checkNotNull(mte)
                mte.world.destroyBlock(mte.targetBlock!!, false)
            }
            return super.setupAndConsumeRecipeInputs(recipe, importInventory)
        }
    }
}