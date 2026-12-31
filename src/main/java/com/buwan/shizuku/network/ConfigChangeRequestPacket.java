package com.buwan.shizuku.network;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * C2S：客户端配置页请求修改一个服务端配置项（联机服务器上的 OP 用）。
 *
 * <p>客户端拿到的服务端配置只是同步副本，直接 {@code set()} 不会影响服务器，
 * 所以改成发请求：由服务端校验 OP 权限后写入，并把新值广播回所有客户端，
 * 让大家页面上的数字立刻更新。</p>
 */
public class ConfigChangeRequestPacket {

    private final String key;
    private final String value;

    public ConfigChangeRequestPacket(String key, String value) {
        this.key = key;
        this.value = value;
    }

    public static void encode(ConfigChangeRequestPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.key);
        buf.writeUtf(packet.value);
    }

    public static ConfigChangeRequestPacket decode(FriendlyByteBuf buf) {
        return new ConfigChangeRequestPacket(buf.readUtf(), buf.readUtf());
    }

    public static void handle(ConfigChangeRequestPacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ServerPlayer player = ctx.getSender();
        if (player == null || !player.hasPermissions(2)) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            Option option = ConfigCatalog.find(packet.key);
            if (option == null) {
                return;
            }
            Object current = option.current();
            if (current instanceof Integer) {
                int value;
                try {
                    value = Integer.parseInt(packet.value);
                } catch (NumberFormatException e) {
                    return;
                }
                if (!option.inRange(value)) {
                    return;
                }
                option.apply(value);
            } else if (current instanceof Boolean) {
                if (!"true".equalsIgnoreCase(packet.value) && !"false".equalsIgnoreCase(packet.value)) {
                    return;
                }
                option.apply(Boolean.parseBoolean(packet.value));
            } else {
                return;
            }
            // 广播新值，让所有客户端的页面同步（服务端配置的运行时改动 Forge 不会自动再同步）
            PacketHandler.sendToAll(new ConfigValuePacket(packet.key, option.read()));
        });
        ctx.setPacketHandled(true);
    }
}
