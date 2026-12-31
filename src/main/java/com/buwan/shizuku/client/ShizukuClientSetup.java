package com.buwan.shizuku.client;

import com.buwan.shizuku.client.screen.JudgmentScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * 客户端专属初始化（服务端永远不加载这个类）。
 *
 * <p><b>为什么必须单独一个类：</b>Forge 的 dist 清理器会在类加载/校验阶段就拦住
 * {@code net.minecraft.client.*} 这类只在客户端存在的类。之前把
 * {@code ConfigScreenHandler.ConfigScreenFactory} 的注册直接写在 {@code shizuku} 主类里
 * （哪怕外面套了 {@code if (dist.isClient())}），<b>专用服务器</b>在校验主类时仍然试图解析
 * {@code ConfigScreenHandler} → {@code Screen}，于是启动直接失败：
 * {@code Attempted to load class net/minecraft/client/gui/screens/Screen for invalid dist DEDICATED_SERVER}。</p>
 *
 * <p>把这段搬进本类，再由主类通过 {@code DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)} 调用：
 * 服务端只在运行期判断 dist、根本不会碰这个类，也就不会加载任何客户端类。</p>
 */
public final class ShizukuClientSetup {

    private ShizukuClientSetup() {
    }

    /** Mods 列表里的「配置」按钮：注册 Forge 的配置界面扩展点，直接打开我们自己的配置页。 */
    public static void registerConfigScreen() {
        ModLoadingContext.get().registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory(
                (mc, parent) -> new JudgmentScreen(parent)));
    }
}
