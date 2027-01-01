package gregtechlite.gtlitecore.core

import gregtech.api.GTValues.MAX
import gregtech.api.GTValues.MV
import gregtech.api.GTValues.ULV
import gregtechlite.gtlitecore.api.MOD_ID
import gregtechlite.gtlitecore.api.s
import net.minecraftforge.common.config.Config
import net.minecraftforge.common.config.Config.Comment
import net.minecraftforge.common.config.Config.Name
import net.minecraftforge.common.config.Config.RangeDouble
import net.minecraftforge.common.config.Config.RangeInt
import net.minecraftforge.common.config.Config.RequiresMcRestart
import net.minecraftforge.common.config.Config.SlidingOption

@Config(modid = MOD_ID, name = "$MOD_ID/$MOD_ID")
object GTLiteConfigHolder
{
    @Comment("Config options for Client-side rendering features")
    @Name("Client Options")
    @JvmField
    val client = ClientOptions()

    @Comment("Config options for Mod Compatibility features")
    @Name("Compatibility Options")
    @RequiresMcRestart
    @JvmField
    val compat = CompatibilityOptions()

    @Comment("Config options for GregTech Lite Machines, Pipes and Cables")
    @Name("Machine Options")
    @RequiresMcRestart
    @JvmField
    val machine = MachineOptions()

    @Comment("Config options for GregTech Lite, GregTech and Vanilla Recipes")
    @Name("Recipe Options")
    @RequiresMcRestart
    @JvmField
    val recipe = RecipeOptions()

    @Comment("Config options for GregTech Lite Tools and Armors")
    @Name("Tool Options")
    @RequiresMcRestart
    @JvmField
    val tool = ToolOptions()

    @Comment("Config options for World Generation features")
    @Name("Worldgen Options")
    @RequiresMcRestart
    @JvmField
    val worldgen = WorldGenOptions()

    class ClientOptions
    {
        @Comment("Hide the painting color for Color-Based Distinct support buses or hatches.",
                 "Default: false")
        @Name("Hide Multiblock Part Body Color")
        @JvmField
        var hideMultiblockPartBodyColor: Boolean = false

        @Comment("Render the tiered component casings (Motor Casing, Pump Casing, ...) with the base texture of the",
                 "multiblock structure they belong to, instead of their own base material.",
                 "Default: true")
        @Name("Multiblock Casing Base Texture")
        @JvmField
        var useMultiblockCasingTextures: Boolean = true

        @Comment("Config options for Shaders and Post-processing Effects")
        @Name("Shader Options")
        @JvmField
        val shader = ShaderOptions()

        class ShaderOptions
        {
            @Comment("Bloom config options for the Antimatter Forge.")
            @Name("Antimatter Forge")
            @JvmField
            val antimatterForgeBloom = AntimatterForgeBloom()
        }

        class AntimatterForgeBloom
        {
            @Comment("Whether to render the Antimatter Forge core, protomatter beam and glow ring.",
                     "Disabling this removes the whole bloom effect while keeping the machine functional.",
                     "Default: true")
            @Name("Enable Antimatter Forge Effect")
            @JvmField
            var useShader: Boolean = true

            @Comment("Bloom Strength",
                     "OUTPUT = BACKGROUND + BLOOM * {strength} * (base + LT + (1 - BACKGROUND_BRIGHTNESS)*(HT-LT)))",
                     "Default: 1.5")
            @RangeDouble(min = 0.0)
            @JvmField
            var strength: Double = 1.5

            @Comment("Bloom Algorithm",
                     "0 - Simple Gaussian Blur Bloom (Fast)",
                     "1 - Unity Bloom",
                     "2 - Unreal Bloom",
                     "Default: 2")
            @RangeInt(min = 0, max = 2)
            @SlidingOption
            @JvmField
            var bloomStyle: Int = 2

            @Comment("The brightness after bloom should not exceed this value. It can be used to limit the brightness of highlights",
                     "(e.g., daytime).",
                     "This value should be greater than lowBrightnessThreshold.",
                     "Default: 1.3")
            @RangeDouble(min = 0.0)
            @JvmField
            var highBrightnessThreshold: Double = 1.3

            @Comment("The brightness after bloom should not be smaller than this value. It can be used to limit the brightness of dusky",
                     "parts (e.g., night/caves).",
                     "This value should be smaller than highBrightnessThreshold.",
                     "Default: 0.3")
            @RangeDouble(min = 0.0)
            @JvmField
            var lowBrightnessThreshold: Double = 0.3

            @Comment("The base brightness of the bloom. It is similar to strength.",
                     "This value should be smaller than highBrightnessThreshold.",
                     "Default: 0.0")
            @RangeDouble(min = 0.0)
            @JvmField
            var baseBrightness: Double = 0.0
        }

        @Comment("Lighten dark text in container GUIs and Modular UI 2 screens when the \"GTLite-Dark-UI\" resource pack",
                 "is enabled. Set to false to force disable this color correction.",
                 "Default: true")
        @Name("Text Color Fix in Dark Mode")
        @JvmField
        var enableDarkModeUITextPatch: Boolean = true
    }

    class CompatibilityOptions
    {
        @Comment("Config options regarding JustEnoughItems (JEI) mod")
        @Name("JEI Compat Options")
        @JvmField
        val jeiCompat = JEICompatOptions()

        @Comment("Config options regarding Applied Energistics 2 (AE2) mod")
        @Name("AE2 Compat Options")
        @JvmField
        val ae2Compat = AE2CompatOptions()

        class JEICompatOptions
        {

            @Comment("Make the Font Renderer in all pages be scaleable, it is useful for some large digits.",
                     "Default: true")
            @JvmField
            var scaleableFontRenderer: Boolean = true
        }

        class AE2CompatOptions
        {
            @Comment("Add Circuit Assembly Line (CAL) recipes for all AE2 processors.",
                     "Default: true")
            @JvmField
            var addProcessorCALRecipes: Boolean = true
        }
    }

    class MachineOptions
    {
        @Comment("Modifiable settings for Energy Infuser, consists of:",
                 "- Maximum repaired damage,",
                 "- Consumed energy count,",
                 "- Consumed UU Matter amount.")
        @Name("Energy Infuser Options")
        @JvmField
        val energyInfuser = EnergyInfuserOptions()

        @Comment("Modifiable settings for Large Fisher, consists of:",
                 "- Maximum progress time per cycle,",
                 "- Minimum water block fill count in structure.")
        @Name("Large Fisher Options")
        @JvmField
        val largeFisher = LargeFisherOptions()

        @Comment("Modifiable settings for Nuclear Reactor, consists of:",
                 "- Meltdown behavior,",
                 "- Meltdown explosion power.")
        @Name("Nuclear Reactor Options")
        @JvmField
        val nuclearReactor = NuclearReactorOptions()

        class EnergyInfuserOptions
        {
            @Comment("Maximum repaired durability of Energy Infuser per work.",
                     "Default: 1000")
            @Name("Maximum Durability Repair Per work")
            @RangeInt(min = 1)
            @JvmField
            var maxRepairedDamagePerWorking = 1000

            @Comment("Energy consumed (GTEU) per one durability which be repaired in Energy Infuser",
                     "Default: 1000")
            @Name("Energy Consumed Per Durability")
            @RangeInt(min = 1)
            @JvmField
            var energyConsumedPerDurability = 1000

            @Comment("UU Matter consumed per one durability which be repaired in Energy Infuser",
                     "Default: 1")
            @Name("UU Matter Consumed Per Durability")
            @RangeInt(min = 1)
            @JvmField
            var uuMatterConsumedPerDurability = 1
        }

        class LargeFisherOptions
        {
            @Comment("The progress time for Large Fisher each cycle working consumed",
                     "Default: 20 (1s)")
            @Name("Progress Time Per Cycle")
            @RangeInt(min = 1)
            @JvmField
            var maxProgressTime = 1.s

            @Comment("The water fill count in Large Fisher structure for working",
                     "Default: 60")
            @Name("Minimum Water Fill Count")
            @RangeInt(min = 1, max = 98)
            @JvmField
            var waterFillCount = 60
        }

        class NuclearReactorOptions
        {
            @Comment("Behavior when the reactor core melts down:",
                     "0 - No world effect; the reactor simply stops.",
                     "1 - Replace the reactor core blocks with air.",
                     "2 - Explode at the reactor core.",
                     "Default: 1")
            @Name("Meltdown Behavior")
            @RangeInt(min = 0, max = 2)
            @SlidingOption
            @JvmField
            var meltdownBehavior = 1

            @Comment("Explosion power used when meltdown behavior is 2.",
                     "Default: 6.0")
            @Name("Meltdown Explosion Power")
            @RangeDouble(min = 1.0, max = 32.0)
            @JvmField
            var meltdownExplosionPower = 6.0
        }
    }

    class RecipeOptions {}

    class ToolOptions
    {
        @Comment("Modifiable settings of Laser Destroyer tool")
        @Name("Laser Destroyer Options")
        @JvmField
        val laserDestroyer = LaserDestroyerOptions()

        class LaserDestroyerOptions
        {
            @Comment("The default energy tier of Laser Destroyer",
                     "Default: 2 (MV)")
            @Name("Energy Tier")
            @RangeInt(min = ULV, max = MAX)
            @JvmField
            var toolTier: Int = MV

            @Comment("The default capacity of Laser Destroyer",
                     "Default: 1,024,000 EU")
            @Name("Capacity")
            @RangeDouble(min = 0.toDouble(), max = Long.MAX_VALUE.toDouble())
            @JvmField
            var capacity: Double = 1024000.0

            @Comment("The mining time required for each Laser Destroyer mining tier in order.",
                     "Default: 0t, 8t, 20t, 40t")
            @Name("Mining Speeds")
            @JvmField
            val miningTiers: IntArray = intArrayOf(0, 8, 20, 40)
        }
    }

    class WorldGenOptions
    {
        @Comment("Whether to disable all Addition Trees world generation.",
                 "Default: false")
        @Name("Mod Tree Generation")
        @JvmField
        var disableAdditionTreesGeneration: Boolean = false

        @Comment("Whether to disable all Berry Bushes world generation.",
                 "Default: false")
        @Name("Mod Berry Bush Generation")
        @JvmField
        var disableAllBerriesGeneration: Boolean = false

        @Comment("Allowed to add Additional Items as loot in various structures.",
                 "Default: true")
        @Name("Mod Loot Table Addition")
        @JvmField
        var addLoot: Boolean = true
    }
}