package dev.effectalert;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

/** /effectalert (aliases: /effectallert, /ea) */
final class EffectAlertCommands {

    private static final SuggestionProvider<FabricClientCommandSource> EFFECTS =
            (ctx, builder) -> SharedSuggestionProvider.suggest(EffectAlertConfig.VANILLA_EFFECTS, builder);

    private EffectAlertCommands() {}

    static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommandManager.literal("effectalert")
                .executes(ctx -> status(ctx.getSource()))
                .then(ClientCommandManager.literal("list").executes(ctx -> status(ctx.getSource())))
                .then(ClientCommandManager.literal("config").executes(ctx -> {
                    EffectAlertClient.openConfigNext = true;
                    return 1;
                }))
                .then(ClientCommandManager.literal("test").executes(ctx -> {
                    EffectAlertClient.test();
                    return 1;
                }))
                .then(toggle("sound"))
                .then(toggle("chat"))
                .then(toggle("actionbar"))
                .then(ClientCommandManager.literal("time")
                        .then(ClientCommandManager.argument("effect", StringArgumentType.word()).suggests(EFFECTS)
                                .then(ClientCommandManager.argument("seconds", IntegerArgumentType.integer(1, 600))
                                        .executes(ctx -> {
                                            String id = normalize(StringArgumentType.getString(ctx, "effect"));
                                            int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
                                            EffectAlertConfig cfg = EffectAlertConfig.get();
                                            EffectAlertConfig.Entry e = cfg.find(id);
                                            if (e == null) {
                                                e = new EffectAlertConfig.Entry(id, seconds);
                                                cfg.effects.add(e);
                                            }
                                            e.seconds = seconds;
                                            e.enabled = true;
                                            EffectAlertConfig.save();
                                            say(ctx.getSource(), id + ": warning at " + seconds + "s left (on)");
                                            return 1;
                                        }))))
                .then(effectAction("enable"))
                .then(effectAction("disable"))
                .then(effectAction("remove"));

        LiteralCommandNode<FabricClientCommandSource> node = dispatcher.register(root);
        // aliases (includes the common misspelling)
        dispatcher.register(ClientCommandManager.literal("effectallert")
                .executes(ctx -> status(ctx.getSource())).redirect(node));
        dispatcher.register(ClientCommandManager.literal("ea")
                .executes(ctx -> status(ctx.getSource())).redirect(node));
    }

    /** /effectalert sound|chat|actionbar <true|false> */
    private static LiteralArgumentBuilder<FabricClientCommandSource> toggle(String name) {
        return ClientCommandManager.literal(name)
                .then(ClientCommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                    boolean on = BoolArgumentType.getBool(ctx, "on");
                    EffectAlertConfig cfg = EffectAlertConfig.get();
                    switch (name) {
                        case "sound" -> cfg.sound = on;
                        case "chat" -> cfg.chat = on;
                        default -> cfg.actionBar = on;
                    }
                    EffectAlertConfig.save();
                    say(ctx.getSource(), name + " is now " + (on ? "ON" : "OFF"));
                    return 1;
                }));
    }

    /** /effectalert enable|disable|remove <effect> */
    private static LiteralArgumentBuilder<FabricClientCommandSource> effectAction(String action) {
        return ClientCommandManager.literal(action)
                .then(ClientCommandManager.argument("effect", StringArgumentType.word()).suggests(EFFECTS)
                        .executes(ctx -> {
                            String id = normalize(StringArgumentType.getString(ctx, "effect"));
                            EffectAlertConfig cfg = EffectAlertConfig.get();
                            EffectAlertConfig.Entry e = cfg.find(id);
                            if (e == null) {
                                say(ctx.getSource(), id + " is not in your list. Add it with /effectalert time " + id + " <seconds>");
                                return 0;
                            }
                            switch (action) {
                                case "enable" -> e.enabled = true;
                                case "disable" -> e.enabled = false;
                                default -> cfg.effects.remove(e);
                            }
                            EffectAlertConfig.save();
                            say(ctx.getSource(), id + ": " + (action.equals("remove") ? "removed" : action + "d"));
                            return 1;
                        }));
    }

    private static int status(FabricClientCommandSource src) {
        EffectAlertConfig cfg = EffectAlertConfig.get();
        say(src, "Sound " + onOff(cfg.sound) + ", chat " + onOff(cfg.chat) + ", action bar " + onOff(cfg.actionBar));
        if (cfg.effects.isEmpty()) say(src, "No effects set. Add one: /effectalert time strength 10");
        for (EffectAlertConfig.Entry e : cfg.effects) {
            say(src, "- " + e.id + ": warn at " + e.seconds + "s left (" + onOff(e.enabled) + ")");
        }
        say(src, "Commands: config, list, test, time <effect> <sec>, enable/disable/remove <effect>, sound/chat/actionbar <true|false>");
        return 1;
    }

    private static String onOff(boolean b) {
        return b ? "ON" : "OFF";
    }

    private static String normalize(String s) {
        s = s.toLowerCase(java.util.Locale.ROOT);
        return s.startsWith("minecraft:") ? s.substring("minecraft:".length()) : s;
    }

    private static void say(FabricClientCommandSource src, String text) {
        src.sendFeedback(Component.literal("[Effect Alert] " + text));
    }
}
