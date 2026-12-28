package com.buwan.shizuku.mixin.viewer;

import com.buwan.shizuku.client.tooltip.TooltipEventHandler;
import com.buwan.shizuku.client.tooltip.ViewerTooltipBridge;
import com.buwan.shizuku.client.tooltip.ViewerTooltipDebug;
import dev.emi.emi.EmiRenderHelper;
import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.stack.EmiStackInteraction;
import dev.emi.emi.runtime.EmiDrawContext;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * EMI 的 tooltip 全部是自绘的（侧边栏经 {@code EmiScreenManager.renderCurrentTooltip}、
 * 合成表页面经 {@code RecipeScreen.render}），但最终都汇聚到这里这个 7 参 {@code drawTooltip}：
 * 5 参 / 6 参 {@code drawTooltip} 和 {@code drawLeftTooltip}（侧边栏在屏幕右半边、rtl=true 时走它）
 * 内部都转调 7 参重载。
 *
 * <p>所以只拦 7 参重载一个入口即可覆盖全部路径：命中两把特殊刀时改为自己的绘制器并取消 EMI 的原绘制，
 * 这样无论 EMI 有几条路径调用它，每个 tooltip 都只会画一份（以前在 renderCurrentTooltip 也接管，
 * 结果背包页、合成表页都出现两个 tooltip 重叠；只在 5 参 drawTooltip 拦时，右侧边栏走 drawLeftTooltip
 * 绕过了我们 → 侧边栏还是原版）。</p>
 *
 * <p>悬停物品的取法：合成表页面槽位用 {@link SlotWidgetTooltipMixin} 记在
 * {@link ViewerTooltipBridge#pendingStack} 里的（RecipeScreen.render 先 hoveredWidget=null 再 drawTooltip，
 * getHoveredStack() 是空的）；右侧物品栏/其它用 {@link EmiApi#getHoveredStack}；再不行兜底看容器界面的悬停槽位。</p>
 */
@Mixin(value = EmiRenderHelper.class, remap = false)
public abstract class EmiRenderHelperTooltipMixin {

    @Inject(
            method = "drawTooltip(Lnet/minecraft/client/gui/screens/Screen;Ldev/emi/emi/runtime/EmiDrawContext;Ljava/util/List;IIILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void shizuku$customTooltip(Screen screen, EmiDrawContext context,
                                              List<ClientTooltipComponent> tooltip, int x, int y, int z,
                                              ClientTooltipPositioner positioner,
                                              CallbackInfo ci) {
        // EMI 在容器界面悬停物品时也会调用 drawTooltip（tooltip 列表为空，本来什么都不画）——
        // 空列表时若还接管，会额外画一份自定义 tooltip，和 Forge RenderTooltipEvent 的那份重叠
        if (tooltip == null || tooltip.isEmpty()) {
            return;
        }
        String source = "none";
        ItemStack stack = null;

        if (ViewerTooltipBridge.pendingStack != null) {
            stack = ViewerTooltipBridge.pendingStack;
            ViewerTooltipBridge.pendingStack = null;
            source = "pending";
        }
        if (stack == null) {
            EmiStackInteraction hovered = EmiApi.getHoveredStack(x, y, true);
            if (hovered != null && !hovered.isEmpty()) {
                for (EmiStack emiStack : hovered.getStack().getEmiStacks()) {
                    ItemStack candidate = emiStack.getItemStack();
                    if (candidate != null && !candidate.isEmpty()) {
                        stack = candidate;
                        break;
                    }
                }
                if (stack != null) {
                    source = "getHoveredStack";
                }
            }
        }
        if (stack == null && screen instanceof AbstractContainerScreen<?> containerScreen) {
            Slot slot = containerScreen.getSlotUnderMouse();
            if (slot != null && slot.hasItem()) {
                stack = slot.getItem();
                source = "slotUnderMouse";
            }
        }
        boolean rendered = false;
        if (stack != null && !stack.isEmpty()) {
            GuiGraphics graphics = context.raw();
            rendered = TooltipEventHandler.tryRender(graphics, stack, Minecraft.getInstance().font, x + 12, y - 12);
            if (rendered) {
                ci.cancel();
            }
        }
        ViewerTooltipDebug.log("drawTooltip screen=" + screen.getClass().getSimpleName() + " x=" + x + " y=" + y
                + " lines=" + tooltip.size() + " source=" + source + " item=" + (stack == null ? "-" : stack.getItem())
                + " custom=" + rendered);
    }
}
