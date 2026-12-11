package com.buwan.shizuku.config;

import com.buwan.shizuku.sa.JudgmentConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * 命令可读写的<b>全部</b>配置项（J 键配置页只用到其中一部分）。
 *
 * <p>分成两类：</p>
 * <ul>
 *   <li>{@link Side#SERVER}：写在 {@code config/shizuku-server.toml}，联机服务器上任何 OP 都能用命令改；</li>
 *   <li>{@link Side#CLIENT}：写在 {@code config/shizuku-client.toml}，只属于玩家自己这台客户端；
 *       专用服务器上根本没有这个配置文件，所以这些项<b>只在客户端环境（含单人）注册</b>，
 *       服务端命令无法替远端玩家改它们。</li>
 * </ul>
 */
public final class ConfigCatalog {

    public enum Side { SERVER, CLIENT }

    public interface Option {
        String name();

        Side side();

        String read();

        String range();
    }

    public record IntOption(String name, Side side, int min, int max,
                            IntSupplier getter, IntConsumer setter) implements Option {
        @Override
        public String read() {
            return Integer.toString(getter.getAsInt());
        }

        @Override
        public String range() {
            return min + "~" + max;
        }
    }

    public record BoolOption(String name, Side side,
                             BooleanSupplier getter, Consumer<Boolean> setter) implements Option {
        @Override
        public String read() {
            return Boolean.toString(getter.getAsBoolean());
        }

        @Override
        public String range() {
            return "true|false";
        }
    }

    public record ListOption(String name, Side side,
                             Supplier<List<? extends String>> getter,
                             Consumer<List<String>> setter) implements Option {
        @Override
        public String read() {
            List<? extends String> values = getter.get();
            return values.isEmpty() ? "(空)" : String.join(", ", values);
        }

        @Override
        public String range() {
            return "add <值> | remove <值> | clear";
        }
    }

    private static List<Option> cached;

    private ConfigCatalog() {
    }

    public static List<Option> all() {
        if (cached == null) {
            List<Option> list = new ArrayList<>();
            // ---- 服务端（shizuku-server.toml） ----
            list.add(new IntOption("meowstone", Side.SERVER, 0, 100,
                JudgmentConfig::meowStoneDropPercent, JudgmentConfig::meowStoneDropPercent));
            list.add(new IntOption("observationTicks", Side.SERVER, 1, Integer.MAX_VALUE,
                JudgmentConfig::observationTicks, JudgmentConfig::observationTicks));
            list.add(new IntOption("phaseTicks", Side.SERVER, 0, Integer.MAX_VALUE,
                JudgmentConfig::phaseTicks, JudgmentConfig::phaseTicks));
            list.add(new IntOption("phaseRadius", Side.SERVER, 1, 320,
                JudgmentConfig::phaseRadius, JudgmentConfig::phaseRadius));
            list.add(new ListOption("bossTypes", Side.SERVER,
                JudgmentConfig::bossTypes, JudgmentConfig::bossTypes));
            list.add(new ListOption("bossNamespaces", Side.SERVER,
                JudgmentConfig::bossNamespaces, JudgmentConfig::bossNamespaces));
            list.add(new ListOption("bossNameKeywords", Side.SERVER,
                JudgmentConfig::bossNameKeywords, JudgmentConfig::bossNameKeywords));
            list.add(new ListOption("encounterUuidKeys", Side.SERVER,
                JudgmentConfig::encounterUuidKeys, JudgmentConfig::encounterUuidKeys));

            // ---- 客户端（shizuku-client.toml）：专用服务器上没有这些配置文件 ----
            if (FMLEnvironment.dist.isClient()) {
                list.add(new BoolOption("damagePlayers", Side.CLIENT,
                    () -> com.buwan.shizuku.client.JudgmentVisuals.DAMAGE_PLAYERS.get(),
                    value -> {
                        com.buwan.shizuku.client.JudgmentVisuals.DAMAGE_PLAYERS.set(value);
                        com.buwan.shizuku.client.JudgmentVisuals.DAMAGE_PLAYERS.save();
                    }));
                list.add(new BoolOption("unleashed", Side.CLIENT,
                    () -> com.buwan.shizuku.client.JudgmentVisuals.UNLEASHED.get(),
                    value -> {
                        com.buwan.shizuku.client.JudgmentVisuals.UNLEASHED.set(value);
                        com.buwan.shizuku.client.JudgmentVisuals.UNLEASHED.save();
                    }));
                list.add(new BoolOption("screenEffect", Side.CLIENT,
                    () -> com.buwan.shizuku.client.JudgmentVisuals.SCREEN_EFFECT.get(),
                    value -> {
                        com.buwan.shizuku.client.JudgmentVisuals.SCREEN_EFFECT.set(value);
                        com.buwan.shizuku.client.JudgmentVisuals.SCREEN_EFFECT.save();
                    }));
            }
            cached = List.copyOf(list);
        }
        return cached;
    }

    public static Option find(String name) {
        for (Option option : all()) {
            if (option.name().equalsIgnoreCase(name)) {
                return option;
            }
        }
        return null;
    }
}
