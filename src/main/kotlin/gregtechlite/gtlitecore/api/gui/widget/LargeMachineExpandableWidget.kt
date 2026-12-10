package gregtechlite.gtlitecore.api.gui.widget

import com.cleanroommc.modularui.api.GuiAxis
import com.cleanroommc.modularui.api.drawable.IKey
import com.cleanroommc.modularui.api.widget.IWidget
import com.cleanroommc.modularui.drawable.ItemDrawable
import com.cleanroommc.modularui.drawable.Rectangle
import com.cleanroommc.modularui.utils.Color
import com.cleanroommc.modularui.utils.Interpolation
import com.cleanroommc.modularui.value.sync.BooleanSyncValue
import com.cleanroommc.modularui.value.sync.IntSyncValue
import com.cleanroommc.modularui.value.sync.PanelSyncManager
import com.cleanroommc.modularui.widget.Widget
import com.cleanroommc.modularui.widgets.ButtonWidget
import com.cleanroommc.modularui.widgets.Expandable
import com.cleanroommc.modularui.widgets.SliderWidget
import com.cleanroommc.modularui.widgets.ToggleButton
import com.cleanroommc.modularui.widgets.layout.Flow
import com.cleanroommc.modularui.widgets.textfield.TextFieldWidget
import gregtech.api.mui.GTGuiTextures
import gregtech.api.util.KeyUtil
import gregtechlite.gtlitecore.api.gui.GTLiteMuiTextures
import gregtechlite.gtlitecore.api.gui.sync.SafeIntSyncValue
import gregtechlite.gtlitecore.api.metatileentity.multiblock.LargeMachineMultiblockController
import kotlin.math.max

@Suppress("UnstableApiUsage")
class LargeMachineExpandableWidget(private val controller: LargeMachineMultiblockController)
{
    fun create(syncManager: PanelSyncManager): Expandable
    {
        val maxParallelSync = SafeIntSyncValue({ controller.structuralParallelLimit }, {})
        syncManager.syncValue("MaxParallel", 0, maxParallelSync)

        val widget = Expandable().name("large_machine_config")
            .top(0)
            .leftRelOffset(1f, 6)
            .excludeAreaInRecipeViewer()
            .animationDuration(180)
            .interpolation(Interpolation.SINE_OUT)
            .collapsedView(createCollapsedView())

        widget.expandedView(createExpandedView(widget, maxParallelSync))
        return widget
    }

    private fun createCollapsedView(): IWidget = Widget().name("config_tab")
        .size(18)
        .background(GTGuiTextures.BUTTON)
        .overlay(GTGuiTextures.FILTER_SETTINGS_OVERLAY.asIcon()
                     .size(16))
        .tooltip { it.addLine(KeyUtil.lang("gtlitecore.tooltip.machine.large_machine_config")) }

    private fun createExpandedView(parentWidget: Expandable, maxParallelSync: IntSyncValue): IWidget
    {
        val subtickOCSync = BooleanSyncValue({ controller.isSubTickOverclockingEnabled },
                                             { subtickOC -> controller.isSubTickOverclockingEnabled = subtickOC })
        val parallelSync = SafeIntSyncValue({ controller.effectiveParallelLimit }, controller::setMaxParallelLimit)

        return Flow.column().name("config_contents")
            .size(140, 4 * 2 + 18 * 2 + 20 + 4 * 2)
            .padding(4)
            .childPadding(4)
            .background(GTGuiTextures.BACKGROUND)
            .child(Flow.row().name("title")
                       .widthRel(1f)
                       .height(18)
                       .child(ItemDrawable(controller.stackForm).asWidget()
                                  .size(16)
                                  .marginRight(4))
                       .child(IKey.lang("gtlitecore.tooltip.machine.large_machine_config.title").asWidget()
                                  .expanded()
                                  .heightRel(1f))
                       .child(ButtonWidget()
                                  .size(10)
                                  .marginRight(4)
                                  .overlay(GTGuiTextures.BUTTON_X)
                                  .onMousePressed {
                                      parentWidget.expanded(false)
                                      return@onMousePressed true
                                  }))
            .child(Flow.row().name("subtick_oc")
                       .widthRel(1f)
                       .height(18)
                       .child(IKey.lang("gtlitecore.tooltip.machine.large_machine_config.subtick_oc").asWidget()
                                  .expanded()
                                  .heightRel(1f))
                       .child(ToggleButton()
                                  .size(18)
                                  .disableHoverBackground()
                                  .value(subtickOCSync)
                                  .overlay(true, GTLiteMuiTextures.BUTTON_TICK_CROSS[1])
                                  .overlay(false, GTLiteMuiTextures.BUTTON_TICK_CROSS[0])
                                  .addTooltip(true, KeyUtil.lang("gtlitecore.tooltip.machine.large_machine_config.subtick_oc.enabled"))
                                  .addTooltip(false, KeyUtil.lang("gtlitecore.tooltip.machine.large_machine_config.subtick_oc.disabled"))))
            .child(Flow.row()
                       .widthRel(1f)
                       .height(20)
                       .child(SliderWidget()
                                  .width(82)
                                  .height(20)
                                  .background(Rectangle()
                                                  .color(Color.BLACK.brighter(2)).asIcon()
                                                  .height(8))
                                  .bounds(1.0, max(1, maxParallelSync.intValue).toDouble())
                                  .setAxis(GuiAxis.X)
                                  .value(parallelSync)
                                  .tooltipBuilder { tooltip ->
                                      tooltip.addLine(KeyUtil.lang("gtlitecore.tooltip.machine.large_machine_config.max_parallel"))
                                      tooltip.addLine(IKey.dynamic {
                                          "${parallelSync.intValue} / ${max(1, maxParallelSync.intValue)}"
                                      })
                                  }
                                  .tooltipAutoUpdate(true)
                                  .onUpdateListener { slider ->
                                      if (!controller.isStructureFormed)
                                          return@onUpdateListener
                                      val maxParallel = max(1, maxParallelSync.intValue).toDouble()
                                      if (slider.max != maxParallel)
                                          slider.bounds(1.0, maxParallel)
                                  })
                       .child(TextFieldWidget()
                                  .width(46)
                                  .height(20)
                                  .setTextColor(Color.WHITE.darker(1))
                                  .background(GTGuiTextures.DISPLAY)
                                  .value(parallelSync)
                                  .tooltipBuilder { tooltip ->
                                      tooltip.addLine(KeyUtil.lang("gtlitecore.tooltip.machine.large_machine_config.max_parallel"))
                                      tooltip.addLine(IKey.dynamic {
                                          "${parallelSync.intValue} / ${max(1, maxParallelSync.intValue)}"
                                      })
                                  }
                                  .tooltipAutoUpdate(true)
                                  .setValidator { rawValue ->
                                      val value = rawValue.toIntOrNull()
                                      return@setValidator value?.coerceIn(1, max(1, maxParallelSync.intValue))?.toString()
                                          ?: parallelSync.stringValue
                                  }))
    }
}