package com.buwan.shizuku.network;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/**
 * S2C：服务端配置被改了，把新值推给客户端。
 *
 * <p>Forge 只在登录时同步 SERVER 型配置，运行时的改动不会再自动下发；
 * 所以命令 / 配置页改完之后由服务端广播这个包，客户端只更新内存里的镜像值，<b>不写文件</b>。</p>
 */
public class ConfigValuePacket {

    private final String key;
    private final String value;

    public ConfigValuePacket(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public static void encode(ConfigValuePacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.key);
        buf.writeUtf(packet.value);
    }

    public static ConfigValuePacket decode(FriendlyByteBuf buf) {
        return new ConfigValuePacket(buf.readUtf(), buf.readUtf());
    }

    public static void handle(ConfigValuePacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> applyOnClient(packet)));
        ctx.setPacketHandled(true);
    }

    private static void applyOnClient(ConfigValuePacket packet) {
        try {
            Option option = ConfigCatalog.find(packet.key);
            if (option == null) {
                return;
            }
            Object current = option.current();
            if (current instanceof Integer) {
                option.applyRemote(Integer.parseInt(packet.value));
            } else if (current instanceof Boolean) {
                option.applyRemote(Boolean.parseBoolean(packet.value));
            }
        } catch (Exception ignored) {
            // 配置还没同步下来 / 类型不匹配时直接忽略，别让一个包把玩家踢了
        }
    }
}
