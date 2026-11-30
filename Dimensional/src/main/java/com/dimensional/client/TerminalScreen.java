package com.dimensional.client;

import com.dimensional.CreateDimensionPacket;
import com.dimensional.ModNetwork;
import com.dimensional.WorldType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

public class TerminalScreen extends Screen {
    private record ColorChoice(String name, int rgb) {}

    private static final ColorChoice[] COLORS = {
            new ColorChoice("Random", -1), new ColorChoice("Red", 0xFF2020), new ColorChoice("Orange", 0xFF8A00),
            new ColorChoice("Yellow", 0xFFE000), new ColorChoice("Green", 0x30E030), new ColorChoice("Cyan", 0x20E0E0),
            new ColorChoice("Blue", 0x3060FF), new ColorChoice("Purple", 0xA020F0), new ColorChoice("Pink", 0xFF60C0),
            new ColorChoice("White", 0xFFFFFF)};

    private final BlockPos terminal;
    private EditBox nameBox;
    private WorldType type = WorldType.REGULAR;
    private boolean hostile = true, passive = true, structures = true, beds = false;
    private ColorChoice color = COLORS[0];

    public TerminalScreen(BlockPos terminal) {
        super(Component.literal("The Terminal"));
        this.terminal = terminal;
    }

    @Override
    protected void init() {
        int w = 200, x = width / 2 - w / 2, y = Math.max(34, height / 2 - 100), step = 24;

        nameBox = new EditBox(font, x, y, w, 20, Component.literal("Name"));
        nameBox.setMaxLength(24);
        nameBox.setValue("My World");
        addRenderableWidget(nameBox);

        addRenderableWidget(CycleButton.builder((WorldType t) -> Component.literal(t.label))
                .withValues(WorldType.values()).withInitialValue(type)
                .create(x, y += step, w, 20, Component.literal("World Type"), (b, v) -> type = v));
        addRenderableWidget(CycleButton.onOffBuilder(hostile)
                .create(x, y += step, w, 20, Component.literal("Hostile Mobs"), (b, v) -> hostile = v));
        addRenderableWidget(CycleButton.onOffBuilder(passive)
                .create(x, y += step, w, 20, Component.literal("Passive Mobs"), (b, v) -> passive = v));
        addRenderableWidget(CycleButton.onOffBuilder(structures)
                .create(x, y += step, w, 20, Component.literal("Structures"), (b, v) -> structures = v));
        addRenderableWidget(CycleButton.onOffBuilder(beds)
                .create(x, y += step, w, 20, Component.literal("Beds Explode"), (b, v) -> beds = v));
        addRenderableWidget(CycleButton.builder((ColorChoice c) -> Component.literal(c.name()))
                .withValues(COLORS).withInitialValue(color)
                .create(x, y += step, w, 20, Component.literal("Portal Color"), (b, v) -> color = v));

        y += step;
        addRenderableWidget(Button.builder(Component.literal("Create (1 Netherite)"), b -> create())
                .bounds(x, y, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> onClose())
                .bounds(x + 102, y, 98, 20).build());
    }

    private void create() {
        ModNetwork.CHANNEL.sendToServer(new CreateDimensionPacket(terminal, nameBox.getValue(), type.ordinal(),
                hostile, passive, structures, beds, color.rgb()));
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
        ItemStack held = Minecraft.getInstance().player.getMainHandItem();
        Component mat = held.getItem() instanceof BlockItem
                ? held.getHoverName()
                : Component.literal("default (hold a block to use it as terrain)");
        g.drawCenteredString(font, Component.literal("Terrain block: ").append(mat), width / 2, 22, 0xAAAAAA);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
