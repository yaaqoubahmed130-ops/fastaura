package com.example.addon;

import com.example.addon.modules.FastAnchor;
import com.example.addon.modules.FastCrystal;
import com.example.addon.modules.ObsidianCrystal;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class AddonTemplate extends MeteorAddon {
    @Override
    public void onInitialize() {
        Modules.get().add(new FastCrystal());
        Modules.get().add(new FastAnchor());
        Modules.get().add(new ObsidianCrystal());
    }

    @Override
    public void onRegisterCategories() {
        // Modules go into Meteor's built-in Combat category.
    }

    @Override
    public String getPackage() {
        return "com.example.addon";
    }
}
