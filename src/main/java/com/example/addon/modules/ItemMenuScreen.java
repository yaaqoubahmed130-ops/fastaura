package com.example.addon.modules;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public class ItemMenuScreen extends WindowScreen {
    private static final int MAX_RESULTS = 40;

    private final GuiTheme th;
    private WTextBox search;
    private WTable results;

    public ItemMenuScreen(GuiTheme theme) {
        super(theme, "Item Menu");
        this.th = theme;
    }

    @Override
    public void initWidgets() {
        search = add(th.textBox("")).minWidth(300).expandX().widget();
        search.setFocused(true);
        search.action = this::refresh;

        results = add(th.table()).expandX().widget();
        refresh();
    }

    private void refresh() {
        results.clear();
        String q = search.get().trim().toLowerCase();
        int shown = 0;

        for (Item item : Registries.ITEM) {
            if (item == Items.AIR) continue;

            String name = item.getName().getString();
            String id = Registries.ITEM.getId(item).getPath();
            if (!q.isEmpty() && !name.toLowerCase().contains(q) && !id.contains(q)) continue;
            if (shown++ >= MAX_RESULTS) break;

            results.add(th.item(item.getDefaultStack()));
            results.add(th.label(name)).expandCellX();

            WButton one = results.add(th.button("x1")).widget();
            one.action = () -> give(item, 1);

            int max = item.getMaxCount();
            if (max > 1) {
                WButton full = results.add(th.button("x" + max)).widget();
                full.action = () -> give(item, max);
            }
            results.row();
        }
        invalidate();
    }

    private void give(Item item, int count) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;

        MinecraftServer server = mc.getServer();
        if (server != null) {
            ServerPlayerEntity sp = server.getPlayerManager().getPlayer(mc.player.getUuid());
            if (sp != null) {
                ItemStack stack = new ItemStack(item, count);
                server.execute(() -> sp.getInventory().insertStack(stack));
                return;
            }
        }

        mc.player.networkHandler.sendChatCommand("give @s " + Registries.ITEM.getId(item) + " " + count);
    }
        }
