package com.buwan.shizuku.client.tooltip;

import net.minecraft.world.item.ItemStack;

/**
 * EMI 合成表页面传参用：RecipeScreen.render 里先设置 hoveredWidget=null，再遍历 widget 调 getTooltip，
 * 然后立刻调 drawTooltip，最后才 hoveredWidget=widget —— 所以 drawTooltip 执行时 RecipeScreen.getHoveredStack()
 * 是空的。在 SlotWidget.getTooltip 时把栈物品记下来，drawTooltip 时取用。
 */
public final class ViewerTooltipBridge {
    public static ItemStack pendingStack;

    private ViewerTooltipBridge() {}
}
