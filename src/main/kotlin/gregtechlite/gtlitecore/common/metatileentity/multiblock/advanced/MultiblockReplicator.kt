package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.LuV
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.RecipeMaps.REPLICATOR_RECIPES
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.emitterCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.fieldGenCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.processorCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.sensorCasings
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import gregtechlite.gtlitecore.common.block.adapter.GTFusionCasing
import gregtechlite.gtlitecore.common.block.variant.MetalCasing
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockReplicator(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(REPLICATOR_RECIPES), LuV, setOf(UpgradeMode.FIELD_GEN_CASING, UpgradeMode.EMITTER_CASING, UpgradeMode.SENSOR_CASING, UpgradeMode.PROCESSOR_CASING))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_AFTER,
            eutMultiplier = 0.75,
            parallelBase  = 16,
            parallelTiers = setOf(UpgradeMode.FIELD_GEN_CASING, UpgradeMode.PROCESSOR_CASING),
            durationBonus = 2.0,
            durationTiers = setOf(UpgradeMode.FIELD_GEN_CASING, UpgradeMode.PROCESSOR_CASING)))
    }

    companion object
    {
        private val casingState = MetalCasing.RENE_N5.state
        private val coilState = GTFusionCasing.SUPERCONDUCTOR_COIL.state
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockReplicator(metaTileEntityId)

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("     XXEXX     ", "     XXEXX     ", "       X       ")
        .aisle("   XXXXXXXXX   ", "   XXCCCCCXX   ", "     XPXPX     ")
        .aisle("  XXXXXEXXXXX  ", "  XCCCXSXCCCX  ", "   XXF s FXX   ")
        .aisle(" XXXXX   XXXXX ", " XCCXX   XXCCX ", "  XF       FX  ")
        .aisle(" XXX       XXX ", " XCX       XCX ", "  X         X  ")
        .aisle("XXXX       XXXX", "XCCX       XCCX", " XF         FX ")
        .aisle("XXX         XXX", "XCX         XCX", " P           P ")
        .aisle("EXE         EXE", "ECE         ECE", "XXs         sXX")
        .aisle("XXX         XXX", "XCX         XCX", " P           P ")
        .aisle("XXXX       XXXX", "XCCX       XCCX", " XF         FX ")
        .aisle(" XXX       XXX ", " XCX       XCX ", "  X         X  ")
        .aisle(" XXXXX   XXXXX ", " XCCXX   XXCCX ", "  XF       FX  ")
        .aisle("  XXXXXEXXXXX  ", "  XCCCXEXCCCX  ", "   XXF s FXX   ")
        .aisle("   XXXXXXXXX   ", "   XXCCCCCXX   ", "     XPXPX     ")
        .aisle("     XXEXX     ", "     XXEXX     ", "       X       ")
        .where('S', selfPredicate())
        .where('X', states(casingState)
            .setMinGlobalLimited(30)
            .or(autoAbilities(true, true, true, true, true, true, false)))
        .where('C', states(coilState))
        .where('F', fieldGenCasings(starterTier))
        .where('P', processorCasings(starterTier))
        .where('s', sensorCasings(starterTier))
        .where('E', emitterCasings(starterTier))
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer = GTLiteOverlays.RENE_N5_CASING

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = Textures.REPLICATOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addOverclockInfo(OverclockMode.PERFECT_AFTER)
            addParallelInfo(16, UpgradeMode.EMITTER_CASING, UpgradeMode.SENSOR_CASING)
            addDurationInfo(200, UpgradeMode.FIELD_GEN_CASING, UpgradeMode.PROCESSOR_CASING)
            addEnergyInfo(25)
        }
    }

    override fun canBeDistinct() = true
}