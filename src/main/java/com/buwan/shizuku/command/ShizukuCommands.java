package com.buwan.shizuku.command;

import com.buwan.shizuku.config.ConfigCatalog;
import com.buwan.shizuku.config.ConfigCatalog.BoolOption;
import com.buwan.shizuku.config.ConfigCatalog.IntOption;
import com.buwan.shizuku.config.ConfigCatalog.ListOption;
import com.buwan.shizuku.config.ConfigCatalog.Option;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

/**
 * {@code /shizuku config ...}：读写 {@link ConfigCatalog} 里的全部配置项。
 *
 * <p>存在的理由：J 键配置页里的「服务端数值」只在单人主机时显示（多人服务器上连 OP 都看不到），
 * 而 Forge 的配置文件又是启动时读一次、{@code /reload} 不会重读。所以给 OP 一条命令，
 * 让它能在服务器上直接改、并且立刻生效（{@code JudgmentConfig} 的 setter 会同时写回 toml）。</p>
 *
 * <p>用法：</p>
 * <pre>
 * /shizuku config                     列出全部项
 * /shizuku config &lt;key&gt;               看单项
 * /shizuku config &lt;key&gt; &lt;值&gt;         改 int / bool
 * /shizuku config &lt;key&gt; add|remove &lt;值&gt;  改列表
 * /shizuku config &lt;key&gt; clear          清空列表
 * </pre>
 */
public final class ShizukuCommands {

    private ShizukuCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("shizuku")
            .requires(source -> source.hasPermission(2))
            .then(Commands.literal("config")
                .executes(ShizukuCommands::listAll)
                .then(Commands.argument("key", StringArgumentType.word())
                    .suggests((ctx, builder) -> {
                        for (Option option : ConfigCatalog.all()) {
                            builder.suggest(option.name());
                        }
                        return builder.buildFuture();
                    })
                    .executes(ShizukuCommands::show)
                    .then(Commands.literal("add")
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                            .executes(ctx -> editList(ctx, true))))
                    .then(Commands.literal("remove")
                        .then(Commands.argument("value", StringArgumentType.greedyString())
                            .executes(ctx -> editList(ctx, false))))
                    .then(Commands.literal("clear")
                        .executes(ctx -> clearList(ctx)))
                    .then(Commands.argument("value", StringArgumentType.greedyString())
                        .executes(ShizukuCommands::setValue)))));
    }

    private static int listAll(CommandContext<CommandSourceStack> ctx) {
        for (Option option : ConfigCatalog.all()) {
            ctx.getSource().sendSuccess(() -> Component.literal("[" + option.side().name().toLowerCase() + "] "
                + option.name() + " = " + option.read() + "   (" + option.range() + ")"), false);
        }
        return 1;
    }

    private static int show(CommandContext<CommandSourceStack> ctx) {
        Option option = ConfigCatalog.find(StringArgumentType.getString(ctx, "key"));
        if (option == null) {
            return unknown(ctx, StringArgumentType.getString(ctx, "key"));
        }
        ctx.getSource().sendSuccess(() -> Component.literal(option.name() + " = " + option.read()
            + "   (" + option.range() + ")"), false);
        return 1;
    }

    private static int setValue(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        String raw = StringArgumentType.getString(ctx, "value").trim();
        if (option instanceof IntOption intOption) {
            int value;
            try {
                value = Integer.parseInt(raw);
            } catch (NumberFormatException e) {
                return fail(ctx, Component.translatable("command.shizuku.config.not_a_number", raw));
            }
            if (value < intOption.min() || value > intOption.max()) {
                return fail(ctx, Component.translatable("command.shizuku.config.out_of_range",
                    intOption.name(), intOption.min(), intOption.max()));
            }
            intOption.setter().accept(value);
            return ok(ctx, Component.translatable("command.shizuku.config.set", intOption.name(), value));
        }
        if (option instanceof BoolOption boolOption) {
            boolean value;
            if ("true".equalsIgnoreCase(raw)) {
                value = true;
            } else if ("false".equalsIgnoreCase(raw)) {
                value = false;
            } else {
                return fail(ctx, Component.translatable("command.shizuku.config.not_a_bool", raw));
            }
            boolOption.setter().accept(value);
            return ok(ctx, Component.translatable("command.shizuku.config.set", boolOption.name(), value));
        }
        return fail(ctx, Component.translatable("command.shizuku.config.list_only", option.name()));
    }

    private static int editList(CommandContext<CommandSourceStack> ctx, boolean add) {
        return editListInternal(ctx, add);
    }

    private static int editListInternal(CommandContext<CommandSourceStack> ctx, boolean add) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        if (!(option instanceof ListOption listOption)) {
            return fail(ctx, Component.translatable("command.shizuku.config.not_a_list", option.name()));
        }
        String raw = StringArgumentType.getString(ctx, "value").trim();
        List<String> values = new ArrayList<>(listOption.getter().get());
        if (add) {
            if (values.stream().anyMatch(raw::equalsIgnoreCase)) {
                return fail(ctx, Component.translatable("command.shizuku.config.list_duplicate", option.name(), raw));
            }
            values.add(raw);
        } else if (!values.removeIf(raw::equalsIgnoreCase)) {
            return fail(ctx, Component.translatable("command.shizuku.config.list_missing", option.name(), raw));
        }
        listOption.setter().accept(values);
        Component message = Component.translatable(add ? "command.shizuku.config.list_added"
            : "command.shizuku.config.list_removed", option.name(), raw);
        return ok(ctx, message);
    }

    private static int clearList(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "key");
        Option option = ConfigCatalog.find(name);
        if (option == null) {
            return unknown(ctx, name);
        }
        if (!(option instanceof ListOption listOption)) {
            return fail(ctx, Component.translatable("command.shizuku.config.not_a_list", option.name()));
        }
        listOption.setter().accept(List.of());
        return ok(ctx, Component.translatable("command.shizuku.config.list_cleared", option.name()));
    }

    private static int unknown(CommandContext<CommandSourceStack> ctx, String name) {
        return fail(ctx, Component.translatable("command.shizuku.config.unknown", name));
    }

    private static int ok(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendSuccess(() -> message, true);
        return 1;
    }

    private static int fail(CommandContext<CommandSourceStack> ctx, Component message) {
        ctx.getSource().sendFailure(message);
        return 0;
    }
}
