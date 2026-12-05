package gregtechlite.gtlitecore.mixins.modularui;

import com.cleanroommc.modularui.api.widget.IWidget;
import com.cleanroommc.modularui.widgets.layout.Grid;
import gregtechlite.gtlitecore.mixins.hooks.Compat;
import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

@ScheduledForRemoval(inVersion = "Change gregtech to our forked version and update modular ui to latest version")
@Deprecated
@Compat(modId = { "modularui:3.1.6", "gregtech" })
@Mixin(value = Grid.class, remap = false)
public abstract class MixinGrid
{
    /**
     * @author Magic_Sweepy
     */
    @Inject(method = "mapToMatrix(IILjava/util/function/IntFunction;)Ljava/util/List;",
            at = @At("HEAD"),
            cancellable = true)
    private static <I extends IWidget> void gtlitecore$exactGridSize(int rowLength, int size,
                                                                     IntFunction<I> widgetCreator,
                                                                     CallbackInfoReturnable<List<List<I>>> callback)
    {
        int width = Math.max(rowLength, 1);
        List<List<I>> matrix = new ArrayList<>(size / width + 1);
        for (int i = 0; i < size; i++)
        {
            int row = i / width;
            if (row == matrix.size())
            {
                matrix.add(new ArrayList<>());
            }
            matrix.get(row).add(widgetCreator.apply(i));
        }
        callback.setReturnValue(matrix);
    }
}
