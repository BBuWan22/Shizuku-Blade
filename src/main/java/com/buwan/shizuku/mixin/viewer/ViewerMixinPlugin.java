package com.buwan.shizuku.mixin.viewer;

import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * REI / EMI 的 tooltip mixin 只在对应查看器安装时应用。
 *
 * <p>mixin 配置是在 {@code FMLLoader.beforeStart} 阶段读的，那时候 {@code ModList.get()} 还是 null
 * （试过，直接 NPE 导致 mixin 被拒），所以要用更早的 {@link LoadingModList}。
 * 只查元数据，不加载任何 REI/EMI 类（mixin prepare 阶段加载引用了 Minecraft 类型的类容易触发提前加载）。</p>
 */
public final class ViewerMixinPlugin implements IMixinConfigPlugin {
    public void onLoad(String pkg) {}
    public String getRefMapperConfig() { return null; }

    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String modId = null;
        if (mixinClassName.contains(".Rei")) {
            modId = "roughlyenoughitems";
        } else if (mixinClassName.contains(".Emi")) {
            modId = "emi";
        }
        if (modId == null) {
            return false;
        }
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    public void acceptTargets(Set<String> ours, Set<String> others) {}
    public List<String> getMixins() { return null; }
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
