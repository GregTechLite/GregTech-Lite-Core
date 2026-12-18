package gregtechlite.gtlitecore.common.metatileentity.multiblock.advanced

import gregtech.api.GTValues.LV
import gregtech.api.capability.impl.EnergyContainerList
import gregtech.api.metatileentity.MetaTileEntity
import gregtech.api.metatileentity.interfaces.IGregTechTileEntity
import gregtech.api.metatileentity.multiblock.IMultiblockPart
import gregtech.api.metatileentity.multiblock.MultiblockAbility.EXPORT_FLUIDS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.IMPORT_FLUIDS
import gregtech.api.metatileentity.multiblock.MultiblockAbility.INPUT_ENERGY
import gregtech.api.metatileentity.multiblock.MultiblockAbility.INPUT_LASER
import gregtech.api.metatileentity.multiblock.MultiblockAbility.SUBSTATION_INPUT_ENERGY
import gregtech.api.pattern.BlockPattern
import gregtech.api.pattern.FactoryBlockPattern
import gregtech.api.recipes.Recipe
import gregtech.client.renderer.ICubeRenderer
import gregtech.client.renderer.texture.Textures
import gregtech.core.sound.GTSoundEvents
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineRecipeLogic
import gregtechlite.gtlitecore.api.capability.logic.LargeMachineEfficiency
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import gregtechlite.gtlitecore.api.metatileentity.multiblock.MultiblockTooltipBuilder.Companion.addTooltip
import gregtechlite.gtlitecore.api.metatileentity.multiblock.OverclockMode
import gregtechlite.gtlitecore.api.metatileentity.multiblock.UpgradeMode
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.cryostats
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.divertors
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.fusionCasings
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.fusionCoils
import gregtechlite.gtlitecore.api.pattern.TraceabilityPredicates.fusionVacuums
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeMaps.ADVANCED_FUSION_RECIPES
import gregtechlite.gtlitecore.api.recipe.GTLiteRecipeProperties
import gregtechlite.gtlitecore.client.renderer.texture.GTLiteOverlays
import kotlin.math.max
import net.minecraft.item.ItemStack
import net.minecraft.util.ResourceLocation
import net.minecraft.util.SoundEvent
import net.minecraft.world.World
import net.minecraftforge.fml.relauncher.Side
import net.minecraftforge.fml.relauncher.SideOnly

class MultiblockAdvancedFusionReactor(id: ResourceLocation) : LargeMachineMultiblockController(id,
    arrayOf(ADVANCED_FUSION_RECIPES), LV, setOf(UpgradeMode.FUSION_CASING, UpgradeMode.FUSION_COIL, UpgradeMode.FUSION_CRYOSTAT, UpgradeMode.FUSION_DIVERTOR, UpgradeMode.FUSION_VACUUM))
{
    init
    {
        recipeMapWorkable = LargeMachineRecipeLogic(this, LargeMachineEfficiency(
            overclockMode = OverclockMode.PERFECT_DOUBLE,
            eutMultiplier = 0.5,
            parallelBase  = 64,
            parallelTiers = setOf(UpgradeMode.FUSION_COIL, UpgradeMode.FUSION_DIVERTOR),
            durationBonus = 4.0,
            durationTiers = setOf(UpgradeMode.FUSION_CASING, UpgradeMode.FUSION_VACUUM, UpgradeMode.FUSION_CRYOSTAT)))
    }

    override fun createMetaTileEntity(te: IGregTechTileEntity): MetaTileEntity = MultiblockAdvancedFusionReactor(metaTileEntityId)

    override fun initializeAbilities()
    {
        super.initializeAbilities()
        val inputEnergy = ArrayList(getAbilities(INPUT_ENERGY))
        inputEnergy.addAll(getAbilities(SUBSTATION_INPUT_ENERGY))
        inputEnergy.addAll(getAbilities(INPUT_LASER))
        energyContainer = EnergyContainerList(inputEnergy)
    }

    // @formatter:off

    override fun createStructurePattern(): BlockPattern = FactoryBlockPattern.start()
        .aisle("               ", "               ", "     cECEc     ", "     cECEc     ", "               ", "               ")
        .aisle("               ", "       C       ", "   icvvvvvci   ", "   icvvvvvci   ", "       C       ", "               ")
        .aisle("       C       ", "  C  ddddd  C  ", "  Cvv#####vvC  ", "  Cvv#####vvC  ", "  C  bbbbb  C  ", "       C       ")
        .aisle("   C   C   C   ", "   ddddddddd   ", " Iv#########vI ", " Iv#########vI ", "   bbbbbbbbb   ", "   C   C   C   ")
        .aisle("    C     C    ", "   ddd#C#ddd   ", " cv###vvv###vc ", " cv###vvv###vc ", "   bbb#C#bbb   ", "    C     C    ")
        .aisle("               ", "  dddC###Cddd  ", "cv###v#C#v###vc", "cv###v#C#v###vc", "  bbbC###Cbbb  ", "               ")
        .aisle("               ", "  dd##CCC##dd  ", "Ev##v#CXC#v##vE", "Ev##v#CXC#v##vE", "  bb##CCC##bb  ", "               ")
        .aisle("  CC       CC  ", " CddC#CCC#CddC ", "Cv##vCXXXCv##vC", "Cv##vCXXXCv##vC", " CbbC#CCC#CbbC ", "  CC       CC  ")
        .aisle("               ", "  dd##CCC##dd  ", "Ev##v#CXC#v##vE", "Ev##v#CXC#v##vE", "  bb##CCC##bb  ", "               ")
        .aisle("               ", "  dddC###Cddd  ", "cv###v#C#v###vc", "cv###v#C#v###vc", "  bbbC###Cbbb  ", "               ")
        .aisle("    C     C    ", "   ddd#C#ddd   ", " cv###vvv###vc ", " cv###vvv###vc ", "   bbb#C#bbb   ", "    C     C    ")
        .aisle("   C   C   C   ", "   ddddddddd   ", " Iv#########vI ", " Iv#########vI ", "   bbbbbbbbb   ", "   C   C   C   ")
        .aisle("       C       ", "  C  ddddd  C  ", "  Cvv#####vvC  ", "  Cvv#####vvC  ", "  C  bbbbb  C  ", "       C       ")
        .aisle("               ", "       C       ", "   icvvvvvci   ", "   icvvvvvci   ", "       S       ", "               ")
        .aisle("               ", "               ", "     cECEc     ", "     cECEc     ", "               ", "               ")
        .where('S', selfPredicate())
        .where('c', fusionCasings(starterTier))
        .where('E', fusionCasings(starterTier)
            .or(abilities(INPUT_ENERGY, SUBSTATION_INPUT_ENERGY)
                    .setMaxGlobalLimited(16)
                    .setPreviewCount(16))
            .or(abilities(INPUT_LASER)
                    .setMaxGlobalLimited(1)
                    .setPreviewCount(0)))
        .where('I', fusionCasings(starterTier)
            .or(abilities(IMPORT_FLUIDS)
                    .setMinGlobalLimited(1)
                    .setPreviewCount(8)))
        .where('i', fusionCasings(starterTier)
            .or(abilities(EXPORT_FLUIDS)
                    .setMinGlobalLimited(2)
                    .setPreviewCount(8)))
        .where('b', fusionCasings(starterTier))
        .where('X', fusionCoils(starterTier))
        .where('C', cryostats(starterTier))
        .where('d', divertors(starterTier))
        .where('v', fusionVacuums(starterTier))
        .where('#', air())
        .where(' ', any())
        .build()

    // @formatter:on

    @SideOnly(Side.CLIENT)
    override fun getBaseTexture(sourcePart: IMultiblockPart?): ICubeRenderer
        = if (recipeMapWorkable.isActive) Textures.ACTIVE_FUSION_TEXTURE else Textures.FUSION_TEXTURE

    @SideOnly(Side.CLIENT)
    override fun getFrontOverlay(): ICubeRenderer = GTLiteOverlays.ADVANCED_FUSION_REACTOR_OVERLAY

    @SideOnly(Side.CLIENT)
    override fun addInformation(stack: ItemStack, world: World?, tooltip: MutableList<String>, advanced: Boolean)
    {
        super.addInformation(stack, world, tooltip, advanced)
        addTooltip(tooltip)
        {
            addMachineTypeLine()
            addDescriptionLine("gtlitecore.machine.advanced_fusion_reactor.tooltip.1",
                               "gtlitecore.machine.advanced_fusion_reactor.tooltip.2",
                               "gtlitecore.machine.advanced_fusion_reactor.tooltip.3",
                               "gtlitecore.machine.advanced_fusion_reactor.tooltip.4")
            addOverclockInfo(OverclockMode.PERFECT_DOUBLE)
            addParallelInfo(64, UpgradeMode.FUSION_COIL, UpgradeMode.FUSION_DIVERTOR)
            addDurationInfo(400, UpgradeMode.FUSION_CASING, UpgradeMode.FUSION_VACUUM, UpgradeMode.FUSION_CRYOSTAT)
            addEnergyInfo(50)
            addLaserHatchInfo()
        }
    }

    override fun canBeDistinct() = false

    override fun hasMaintenanceMechanics() = false

    override fun checkRecipe(recipe: Recipe, consumeIfSuccess: Boolean): Boolean
    {
        val recipeTier = recipe.getProperty(GTLiteRecipeProperties.ADVANCED_FUSION_TIER, 0)!!
        return super.checkRecipe(recipe, consumeIfSuccess)
                && componentTier(UpgradeMode.FUSION_CASING) >= recipeTier
                && componentTier(UpgradeMode.FUSION_COIL) >= recipeTier
                && componentTier(UpgradeMode.FUSION_CRYOSTAT) >= recipeTier
                && componentTier(UpgradeMode.FUSION_DIVERTOR) >= recipeTier
                && componentTier(UpgradeMode.FUSION_VACUUM) >= recipeTier
    }

    override fun getBreakdownSound(): SoundEvent = GTSoundEvents.BREAKDOWN_ELECTRICAL
}
