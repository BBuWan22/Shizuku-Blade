package com.buwan.shizuku.client.tooltip;

import com.buwan.shizuku.util.BladeStateHelper;

import com.buwan.shizuku.client.JudgmentControls;
import com.buwan.shizuku.util.tooltip.ICustomTooltip;
import com.google.common.collect.Multimap;
import java.util.ArrayList;
import java.util.List;
import mods.flammpfeil.slashblade.capability.slashblade.ISlashBladeState;
import mods.flammpfeil.slashblade.item.ItemSlashBlade;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag.Default;
import net.minecraftforge.client.event.RenderTooltipEvent.Pre;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Tooltip 事件入口：订阅 RenderTooltipEvent 的 Pre，判断悬停物品是不是本 mod 的刀，
 * 是则取消原版绘制、改调 ShizukuTooltipRenderer。
 *
 * 已知问题（Fabric 版已修，Forge 侧无需处理）：Fabric 的 JEI 最终调用的是「只有文本行」
 * 的 renderTooltip 重载，ItemStack 已丢失，只能注入 JEI 内部类才能拿到；Forge 的补丁
 * 给该重载补了 Optional<ItemStack>，所以这边直接可用。
 */
public class TooltipEventHandler {
    @SubscribeEvent
    public static void onTooltipRender(Pre event) {
        if (tryRender(event.getGraphics(), event.getItemStack(), event.getFont(), event.getX(), event.getY())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        if (isGalaxyBlade(event.getItemStack())) {
            List<Component> tooltip = event.getToolTip();
            Component hint = Component.translatable("tooltip.shizuku.galaxy_field.open").withStyle(ChatFormatting.GRAY);
            tooltip.add(Math.min(1, tooltip.size()), hint);
        }
    }

    /**
     * 给 REI / EMI 这类「自绘 tooltip」的配方查看器用：命中自定义 tooltip 的物品就沿用自己的绘制器画出来并返回 true。
     * 它们的 tooltip 不走原版 {@code GuiGraphics.renderTooltip}，所以 Forge 的 RenderTooltipEvent 不会触发。
     */
    public static boolean tryRender(GuiGraphics graphics, ItemStack stack, Font font, int x, int y) {
        if (stack == null || stack.isEmpty() || isGalaxyBlade(stack)) {
            return false;
        }
        ICustomTooltip.TooltipType tooltipType = null;
        if (stack.getItem() instanceof ICustomTooltip customTooltipItem) {
            tooltipType = customTooltipItem.getTooltipType();
        } else if (isShizukuNamedBlade(stack)) {
            tooltipType = getTooltipTypeForBlade(stack);
        }
        if (tooltipType == null) {
            return false;
        }
        List<Component> textLines = generateTooltipText(stack);
        ShizukuTooltipRenderer.renderCustomTooltip(graphics, textLines, x, y, font, tooltipType);
        return true;
    }

    static boolean isGalaxyBlade(ItemStack stack) {
        return stack.getItem() instanceof ItemSlashBlade
            && ("item.shizuku.mosmicblade".equals(BladeStateHelper.of(stack).map(ISlashBladeState::getTranslationKey).orElse(""))
                || "shizuku:mosmicblade".equals(getBladeName(stack)));
    }

    private static boolean isShizukuNamedBlade(ItemStack stack) {
        if (!stack.getItem().toString().contains("slashblade")) {
            return false;
        }
        String stateKey = BladeStateHelper.of(stack).map(ISlashBladeState::getTranslationKey).orElse("");
        if ("item.shizuku.ymblade".equals(stateKey) || "shizuku:ymblade".equals(getBladeName(stack))) {
            return true;
        }
        String displayName = stack.getHoverName().getString();
        if (displayName.contains("\u65e0\u94ed") && displayName.contains("\u6709\u540d")) {
            return true;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return false;
        }
        String nbtName = tag.getCompound("display").getString("Name");
        String bladeName = tag.getString("SB.SwordName");
        return (nbtName.contains("\u65e0\u94ed") && nbtName.contains("\u6709\u540d"))
            || (bladeName.contains("\u65e0\u94ed") && bladeName.contains("\u6709\u540d"));
    }

    static Component judgmentKeyHint() {
        return Component.translatable("tooltip.shizuku.judgment.open", JudgmentControls.OPEN.getTranslatedKeyMessage());
    }

    private static boolean isJudgmentBlade(ItemStack stack) {
        return stack.getItem() instanceof ItemSlashBlade && getTooltipTypeForBlade(stack) == ICustomTooltip.TooltipType.DEFAULT
            && isShizukuNamedBlade(stack);
    }

    private static ICustomTooltip.TooltipType getTooltipTypeForBlade(ItemStack stack) {
        String bladeName = getBladeName(stack);
        if (bladeName == null) {
            return ICustomTooltip.TooltipType.DEFAULT;
        }
        return switch (bladeName) {
            case "shizuku:tornado_blade" -> ICustomTooltip.TooltipType.TORNADO;
            case "shizuku:void_blade" -> ICustomTooltip.TooltipType.VOID;
            case "shizuku:time_blade" -> ICustomTooltip.TooltipType.TIME;
            case "shizuku:teleport_blade" -> ICustomTooltip.TooltipType.TELEPORT;
            case "shizuku:unlimited_blade" -> ICustomTooltip.TooltipType.LEGENDARY;
            case "shizuku:moonlight_blade" -> ICustomTooltip.TooltipType.MYSTIC;
            case "shizuku:ganjo_natsuki_blade" -> ICustomTooltip.TooltipType.SUMMER;
            default -> ICustomTooltip.TooltipType.DEFAULT;
        };
    }

    private static int getAttackDamage(ItemStack stack) {
        double dmg = 1.0;
        Multimap<Attribute, AttributeModifier> attrs = stack.getAttributeModifiers(EquipmentSlot.MAINHAND);

        for (AttributeModifier mod : attrs.get(Attributes.ATTACK_DAMAGE)) {
            if (mod.getOperation() == Operation.ADDITION) {
                dmg += mod.getAmount();
            }
        }

        return (int)dmg;
    }

    private static String getBladeName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return null;
        } else {
            CompoundTag shareTag = tag.getCompound("ShareTag");
            if (!shareTag.isEmpty()) {
                String translationKey = shareTag.getString("translationKey");
                if (translationKey.startsWith("item.shizuku.")) {
                    return translationKey.substring("item.".length()).replaceFirst("\\.", ":");
                }
            }

            CompoundTag forgeCaps = tag.getCompound("ForgeCaps");
            if (forgeCaps.contains("slashblade:bladestate")) {
                CompoundTag bladeState = forgeCaps.getCompound("slashblade:bladestate");
                String translationKey = bladeState.getString("translationKey");
                if (translationKey.startsWith("item.shizuku.")) {
                    return translationKey.substring("item.".length()).replaceFirst("\\.", ":");
                }
            }

            return null;
        }
    }

    private static List<Component> generateTooltipText(ItemStack stack) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(stack.getHoverName());
        List<Component> itemTooltip = new ArrayList<>();
        stack.getItem().appendHoverText(stack, null, itemTooltip, Default.NORMAL);
        tooltip.addAll(itemTooltip);
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("\u950b\u5229:\u4e0d\u53ef\u4f30\u91cf"));
        tooltip.add(Component.literal("\u529b\u91cf:\u4e0d\u53ef\u4f30\u91cf"));
        tooltip.add(Component.literal("\u53ef\u7231:\u4e0d\u53ef\u4f30\u91cf"));
        tooltip.add(Component.literal("\u9b45\u529b:\u4e0d\u53ef\u4f30\u91cf"));
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("shift + sa\u91ca\u653e\u540e\u53ef\u51fb\u6740\u602a\u7269\u5e76\u6e05\u9664\u6389\u843d\u7269"));
        if (isJudgmentBlade(stack)) {
            tooltip.add(judgmentKeyHint());
        }
        tooltip.add(Component.literal("shift + alt \u53ef\u5f00\u542f\u5750\u6807\u4f4d\u79fb"));
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("\u76f8\u89c1\u65f6\u96be\u522b\u4ea6\u96be\uff0c\u4e1c\u98ce\u65e0\u529b\u767e\u82b1\u6b8b"));
        tooltip.add(Component.literal("\u6625\u8695\u5230\u6b7b\u4e1d\u65b9\u5c3d\uff0c\u8721\u70ac\u6210\u7070\u6cea\u59cb\u5e72"));
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("  \u732b\u7fbd\u96eb \u653b\u51fb\u4f24\u5bb3"));
        tooltip.add(Component.empty());
        return tooltip;
    }
}
