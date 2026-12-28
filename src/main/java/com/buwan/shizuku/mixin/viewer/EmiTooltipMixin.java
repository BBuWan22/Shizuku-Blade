package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.TooltipEventHandler;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.EmiScreenBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EMI 的 tooltip 同样是自绘的（{@code EmiRenderHelper.drawTooltip}），不触发原版 tooltip 渲染。
 * 在 {@code EmiScreenManager.renderCurrentTooltip} 开头取当前悬停的 EmiStack，命中自定义 tooltip 的刀就改用
 * {@link TooltipEventHandler#tryRender} 绘制。
 */
@Mixin(value = dev.emi.emi.screen.EmiScreenManager.class, remap = false)
public abstract class EmiTooltipMixin {
    @Inject(
            method = "renderCurrentTooltip(Ldev/emi/emi/runtime/EmiDrawContext;IIFLdev/emi/emi/screen/EmiScreenBase;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void shizuku$customTooltip(EmiDrawContext context, int mouseX, int mouseY, float delta,
                                              EmiScreenBase base, CallbackInfo ci) {
        EmiStackInteraction hovered = EmiApi.getHoveredStack(mouseX, mouseY, true);
        if (hovered == null || hovered.isEmpty()) {
            return;
        }
        GuiGraphics graphics = context.raw();
        for (dev.emi.emi.api.stack.EmiStack emiStack : hovered.getStack().getEmiStacks()) {
            ItemStack stack = emiStack.getItemStack();
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (TooltipEventHandler.tryRender(graphics, stack, Minecraft.getInstance().font, mouseX + 12, mouseY - 12)) {
                ci.cancel();
                return;
            }
        }
    }
}
