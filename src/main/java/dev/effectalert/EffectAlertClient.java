package dev.effectalert;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.HashMap;
import java.util.Map;

/**
 * Client-only mod: warns you before chosen potion effects run out, and tells you when they end.
 * It only reads YOUR OWN potion effects, which the game already shows you.
 * Settings: Mod Menu -> Effect Alert -> Config, or the /effectalert command.
 */
public class EffectAlertClient implements ClientModInitializer {

    /** set by "/effectalert config"; the screen opens on the next tick (after the chat box has closed) */
    static boolean openConfigNext = false;

    private static final class State {
        boolean active = false;   // was the effect on us last tick?
        int lastSecond = -1;      // last second shown (-1 = no warning shown yet)
    }

    private final Map<String, State> states = new HashMap<>();

    @Override
    public void onInitializeClient() {
        EffectAlertConfig.load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                EffectAlertCommands.register(dispatcher));
    }

    private void tick(Minecraft mc) {
        if (openConfigNext && mc.screen == null) {
            openConfigNext = false;
            mc.setScreen(new EffectAlertScreen(null));
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || !player.isAlive()) {
            // not in a world, or dead (death wipes effects; that's not an "ended" alert)
            states.clear();
            return;
        }

        EffectAlertConfig cfg = EffectAlertConfig.get();
        for (EffectAlertConfig.Entry entry : cfg.effects) {
            if (!entry.enabled) {
                states.remove(entry.id);
                continue;
            }
            State st = states.computeIfAbsent(entry.id, k -> new State());
            String descId = entry.descriptionId();

            MobEffectInstance found = null;
            for (MobEffectInstance inst : player.getActiveEffects()) {
                if (inst.getEffect().value().getDescriptionId().equals(descId)) {
                    found = inst;
                    break;
                }
            }

            if (found != null) {
                st.active = true;
                if (found.isInfiniteDuration()) {
                    st.lastSecond = -1;
                    continue;
                }
                int ticksLeft = found.getDuration();
                if (ticksLeft <= entry.seconds * 20) {
                    int secondsLeft = (ticksLeft + 19) / 20;
                    if (secondsLeft != st.lastSecond) {
                        boolean firstWarning = (st.lastSecond == -1);
                        st.lastSecond = secondsLeft;
                        MutableComponent msg = message("\u26A0 ", entry, " ends in " + secondsLeft + "s");
                        if (cfg.actionBar) player.displayClientMessage(msg, true);
                        if (firstWarning) {
                            if (cfg.chat) player.displayClientMessage(msg, false);
                            if (cfg.sound) beep(mc, 1.6F, SoundEvents.EXPERIENCE_ORB_PICKUP);
                        }
                    }
                } else {
                    // effect was refreshed/extended, so warn again next time it gets low
                    st.lastSecond = -1;
                }
            } else if (st.active) {
                // it was there last tick and now it's gone
                st.active = false;
                st.lastSecond = -1;
                MutableComponent msg = message("\u2716 ", entry, " ended!");
                if (cfg.actionBar) player.displayClientMessage(msg, true);
                if (cfg.chat) player.displayClientMessage(msg, false);
                if (cfg.sound) beep(mc, 0.7F, SoundEvents.ANVIL_LAND);
            }
        }
    }

    private static MutableComponent message(String prefix, EffectAlertConfig.Entry entry, String suffix) {
        return Component.literal(prefix)
                .append(Component.translatable(entry.descriptionId()))
                .append(Component.literal(suffix))
                .withStyle(colorFor(entry.id), ChatFormatting.BOLD);
    }

    private static ChatFormatting colorFor(String id) {
        return switch (id) {
            case "strength" -> ChatFormatting.RED;
            case "invisibility" -> ChatFormatting.AQUA;
            case "speed" -> ChatFormatting.WHITE;
            case "fire_resistance" -> ChatFormatting.GOLD;
            case "regeneration" -> ChatFormatting.LIGHT_PURPLE;
            default -> ChatFormatting.YELLOW;
        };
    }

    private static void beep(Minecraft mc, float pitch, SoundEvent sound) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0F));
    }

    /** used by "/effectalert test" */
    static void test() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return;
        EffectAlertConfig cfg = EffectAlertConfig.get();
        MutableComponent msg = Component.literal("\u26A0 Test alert: effect ends in 10s")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD);
        if (cfg.actionBar) player.displayClientMessage(msg, true);
        if (cfg.chat) player.displayClientMessage(msg, false);
        if (cfg.sound) beep(mc, 1.6F, SoundEvents.EXPERIENCE_ORB_PICKUP);
    }
}
