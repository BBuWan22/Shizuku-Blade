package com.buwan.shizuku.util;

import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.LazyOptional;

/**
 * 只在物品真的是拔刀剑时才去查 {@code BLADESTATE} 能力。
 *
 * <p><b>为什么必须判类型：</b>Forge 的 ItemStack 能力提供者<b>不会</b>随物品被清空而失效。
 * 玩家主手里原本拿着精妙背包、随后这个栈被原地清成空气时（日志里
 * {@code 主手=diamond_backpack} → {@code 主手=air}），那个 ItemStack 上仍然挂着
 * Sophisticated Backpacks 的 capability provider；而它的 {@code getCapability} 会
 * <b>先</b> {@code initWrapper()} <b>再</b>比较你要的是哪个 capability，于是
 * 「随便查一个能力」都会走到 {@code new BackpackWrapper(stack)} →
 * {@code (BackpackItem) stack.getItem()} → {@code AirItem} 强转崩溃。</p>
 *
 * <p>我们关心的只有拔刀剑：非刀（包括背包、空气、别的模组物品）直接返回空，
 * 根本不去触碰别人的 capability provider，也就不会把别人的 bug 引到自己身上。</p>
 */
public final class BladeStateHelper {

    private BladeStateHelper() {
    }

    public static LazyOptional<ISlashBladeState> of(ItemStack stack) {
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSlashBlade) {
            return stack.getCapability(ItemSlashBlade.BLADESTATE);
        }
        return LazyOptional.empty();
    }
}
