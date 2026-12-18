package com.example.addon.modules;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;

public class ItemMenu extends Module {
    public ItemMenu() {
        super(Categories.Player, "item-menu", "Opens a searchable item list. Click an item to take it (singleplayer, or a server where you have /give permission).");
    }

    @Override
    public void onActivate() {
        mc.setScreen(new ItemMenuScreen(GuiThemes.get()));
        toggle();
    }
}
