package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.TooltipEventHandler;
import me.shedaniel.rei.api.client.gui.widgets.Tooltip;
import me.shedaniel.rei.api.common.entry.EntryStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * REI 的 tooltip 是自绘的（{@code ScreenOverlayImpl.renderTooltip} -> renderTooltipInner），
 * 不走原版 {@code GuiGraphics.renderTooltip}，所以 Forge 的 RenderTooltipEvent 不会触发 ——
 * 两把特殊刀的渐变/彩虹/立绘 tooltip 在 REI 里会退化成原版样子。这里在 REI 的入口拦下来，
 * 命中自定义 tooltip 的刀就交给 {@link TooltipEventHandler#tryRender} 自定义绘制。
 */
@Mixin(value = me.shedaniel.rei.impl.client.gui.ScreenOverlayImpl.class, remap = false)
public abstract class ReiTooltipMixin {
    @Inject(
            method = "renderTooltip(Lnet/minecraft/client/gui/GuiGraphics;Lme/shedaniel/rei/api/client/gui/widgets/Tooltip;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void shizuku$customTooltip(GuiGraphics graphics, Tooltip tooltip, CallbackInfo ci) {
        EntryStack<?> contextStack = tooltip.getContextStack();
        if (contextStack == null) {
            return;
        }
        if (!(contextStack.getValue() instanceof ItemStack stack) || stack.isEmpty()) {
            return;
        }
        if (TooltipEventHandler.tryRender(graphics, stack, Minecraft.getInstance().font, tooltip.getX(), tooltip.getY())) {
            ci.cancel();
        }
    }
}
