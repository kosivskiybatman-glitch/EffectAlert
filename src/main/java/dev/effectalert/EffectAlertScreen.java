package dev.effectalert;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The settings screen (opened from Mod Menu or with /effectalert config). Built from vanilla widgets only. */
public class EffectAlertScreen extends Screen {

    private static final int MAX_ROWS = 5;
    private final Screen parent;
    private int page;

    public EffectAlertScreen(Screen parent) {
        super(Component.literal("Effect Alert"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        EffectAlertConfig cfg = EffectAlertConfig.get();
        int cx = this.width / 2;

        this.addRenderableWidget(new StringWidget(cx - 150, 12, 300, 12, this.title, this.font).alignCenter());

        int y = 34;
        int firstEntry = page * MAX_ROWS;
        int lastEntry = Math.min(firstEntry + MAX_ROWS, cfg.effects.size());
        for (int index = firstEntry; index < lastEntry; index++) {
            EffectAlertConfig.Entry entry = cfg.effects.get(index);
            Button toggle = Button.builder(effectLabel(entry), b -> {
                entry.enabled = !entry.enabled;
                b.setMessage(effectLabel(entry));
            }).bounds(cx - 155, y, 120, 20).build();
            this.addRenderableWidget(toggle);
            this.addRenderableWidget(new SecondsSlider(cx - 30, y, 185, 20, entry));
            y += 24;
        }
        if (cfg.effects.size() > MAX_ROWS) {
            int pageCount = (cfg.effects.size() + MAX_ROWS - 1) / MAX_ROWS;
            Button previous = Button.builder(Component.literal("Previous"), b -> {
                page--;
                this.clearWidgets();
                this.init();
            }).bounds(cx - 155, y, 90, 20).build();
            previous.active = page > 0;
            this.addRenderableWidget(previous);
            this.addRenderableWidget(new StringWidget(cx - 60, y + 4, 120, 12,
                    Component.literal("Page " + (page + 1) + " / " + pageCount), this.font).alignCenter());
            Button next = Button.builder(Component.literal("Next"), b -> {
                page++;
                this.clearWidgets();
                this.init();
            }).bounds(cx + 65, y, 90, 20).build();
            next.active = page + 1 < pageCount;
            this.addRenderableWidget(next);
            y += 28;
        }

        y += 8;
        this.addRenderableWidget(Button.builder(onOff("Sound", cfg.sound), b -> {
            cfg.sound = !cfg.sound;
            b.setMessage(onOff("Sound", cfg.sound));
        }).bounds(cx - 155, y, 100, 20).build());
        this.addRenderableWidget(Button.builder(onOff("Chat", cfg.chat), b -> {
            cfg.chat = !cfg.chat;
            b.setMessage(onOff("Chat", cfg.chat));
        }).bounds(cx - 50, y, 100, 20).build());
        this.addRenderableWidget(Button.builder(onOff("Action bar", cfg.actionBar), b -> {
            cfg.actionBar = !cfg.actionBar;
            b.setMessage(onOff("Action bar", cfg.actionBar));
        }).bounds(cx + 55, y, 100, 20).build());

        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose())
                .bounds(cx - 100, this.height - 28, 200, 20).build());
    }

    private static Component effectLabel(EffectAlertConfig.Entry entry) {
        return Component.translatable(entry.descriptionId())
                .append(Component.literal(": " + (entry.enabled ? "ON" : "OFF")));
    }

    private static Component onOff(String name, boolean value) {
        return Component.literal(name + ": " + (value ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        EffectAlertConfig.save();
        this.minecraft.setScreen(this.parent);
    }

    /** slider for "warn when X seconds are left" (1 to 120) */
    private static final class SecondsSlider extends AbstractSliderButton {
        private static final int MAX = 120;
        private final EffectAlertConfig.Entry entry;

        SecondsSlider(int x, int y, int w, int h, EffectAlertConfig.Entry entry) {
            super(x, y, w, h, Component.empty(), (Math.max(1, Math.min(MAX, entry.seconds)) - 1) / (double) (MAX - 1));
            this.entry = entry;
            this.updateMessage();
        }

        @Override
        protected void updateMessage() {
            this.setMessage(Component.literal("Warn at " + entry.seconds + "s left"));
        }

        @Override
        protected void applyValue() {
            entry.seconds = 1 + (int) Math.round(this.value * (MAX - 1));
        }
    }
}
