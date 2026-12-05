package gregtechlite.gtlitecore.mixins.gregtech;

import com.cleanroommc.modularui.utils.ParseResult;
import com.ezylang.evalex.data.EvaluationValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gregtech.common.mui.widget.GTTextFieldWidget;
import gregtechlite.gtlitecore.mixins.hooks.Compat;
import org.jetbrains.annotations.ApiStatus.ScheduledForRemoval;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@ScheduledForRemoval(inVersion = "Change gregtech to our forked version and update modular ui to latest version")
@Deprecated
@Compat(modId = { "gregtech", "modularui:3.1.6" })
@Mixin(value = GTTextFieldWidget.class, remap = false)
public abstract class MixinGTTextFieldWidget
{
    /**
     * Modular UI 2 3.1 replaced mxparser with evalex, so {@link ParseResult} now carries an
     * {@link EvaluationValue} instead of a plain {@code double}. GTCEu still reads the removed
     * {@code getResult()D} accessor.
     *
     * @author Magic_Sweepy
     */
    @WrapOperation(method = "parse",
                   at = @At(value = "INVOKE",
                            target = "Lcom/cleanroommc/modularui/utils/ParseResult;getResult()D"))
    private double gtlitecore$getParsedNumber(ParseResult result, Operation<Double> original)
    {
        EvaluationValue value = result.getResult();
        if (value == null || !value.isNumberValue())
        {
            return Double.NaN;
        }
        return value.getNumberValue().doubleValue();
    }

    /**
     * Modular UI 2 3.1 provides {@link ParseResult#getErrorMessage()} instead of the removed
     * {@code getError()String}, which now returns a {@code BaseException}.
     *
     * @author Magic_Sweepy
     */
    @WrapOperation(method = "parse",
                   at = @At(value = "INVOKE",
                            target = "Lcom/cleanroommc/modularui/utils/ParseResult;getError()Ljava/lang/String;"))
    private String gtlitecore$getParseError(ParseResult result, Operation<String> original)
    {
        return result.getErrorMessage();
    }
}
