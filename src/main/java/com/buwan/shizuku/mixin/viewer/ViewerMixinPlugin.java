package com.buwan.shizuku.mixin.viewer;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.ModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * REI / EMI 的 tooltip mixin 只在对应查看器安装时应用。
 *
 * <p>只用 {@link ModList#isLoaded(String)} 这种元数据查询，不加载任何 REI/EMI 类
 * （mixin prepare 阶段加载会引用 Minecraft 类型的东西容易触发提前加载）。</p>
 */
public final class ViewerMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String pkg) {}
    public String getRefMapperConfig() { return null; }

    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.contains(".Rei")) {
            return ModList.get().isLoaded("roughlyenoughitems");
        }
        if (mixinClassName.contains(".Emi")) {
            return ModList.get().isLoaded("emi");
        }
        return false;
    }

    public void acceptTargets(Set<String> ours, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
