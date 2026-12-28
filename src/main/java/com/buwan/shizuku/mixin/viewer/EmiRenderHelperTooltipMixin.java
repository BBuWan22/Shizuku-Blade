package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.TooltipEventHandler;
import com.buwan.shizuku.client.tooltip.ViewerTooltipBridge;
import dev.emi.emi.EmiRenderHelper;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.runtime.EmiDrawContext;
import dev.emi.emi.screen.RecipeScreen;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EMI 的合成表页面（RecipeScreen）直接调用 {@code EmiRenderHelper.drawTooltip} 绘制槽位 tooltip，
 * 不经过 {@code EmiScreenManager.renderCurrentTooltip}（那是右侧物品栏用的）。
 * 这里再拦一层 drawTooltip：按鼠标位置取 EMI 当前悬停的物品，命中自定义 tooltip 的刀就改用
 * {@link TooltipEventHandler#tryRender} 绘制。
 */
@Mixin(value = EmiRenderHelper.class, remap = false)
public abstract class EmiRenderHelperTooltipMixin {
    @Inject(
            method = "drawTooltip(Lnet/minecraft/client/gui/screens/Screen;Ldev/emi/emi/runtime/EmiDrawContext;Ljava/util/List;II)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void shizuku$customTooltip(Screen screen, EmiDrawContext context,
                                              List<ClientTooltipComponent> tooltip, int x, int y,
                                              CallbackInfo ci) {
        // RecipeScreen.render 的顺序是：hoveredWidget=null → widget.getTooltip → drawTooltip → hoveredWidget=widget，
        // 所以 drawTooltip 时 getHoveredStack() 还是空的；改用 SlotWidgetTooltipMixin 记下的栈。
        if (screen instanceof RecipeScreen && ViewerTooltipBridge.pendingStack != null) {
            ItemStack pending = ViewerTooltipBridge.pendingStack;
            ViewerTooltipBridge.pendingStack = null;
            if (!pending.isEmpty()
                    && TooltipEventHandler.tryRender(context.raw(), pending, Minecraft.getInstance().font, x + 12, y - 12)) {
                ci.cancel();
                return;
            }
        }
        // 兜底：RecipeScreen 的 hoveredWidget / 右侧物品栏
        EmiIngredient hovered = null;
        if (screen instanceof RecipeScreen recipeScreen) {
            hovered = recipeScreen.getHoveredStack();
        }
        if (hovered == null || hovered.isEmpty()) {
            EmiStackInteraction interaction = EmiApi.getHoveredStack(x, y, true);
            if (interaction != null && !interaction.isEmpty()) {
                hovered = interaction.getStack();
            }
        }
        if (hovered == null || hovered.isEmpty()) {
            return;
        }
        GuiGraphics graphics = context.raw();
        for (EmiStack emiStack : hovered.getEmiStacks()) {
            ItemStack stack = emiStack.getItemStack();
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            if (TooltipEventHandler.tryRender(graphics, stack, Minecraft.getInstance().font, x + 12, y - 12)) {
                ci.cancel();
                return;
            }
        }
    }
}
