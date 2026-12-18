package com.example.addon.modules;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FastCrystal extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> delay = sg.add(new IntSetting.Builder()
        .name("break-delay")
        .description("Ticks to wait after the crystal appears before hitting it. 0 = instant.")
        .defaultValue(0).min(0).sliderMax(10)
        .build());

    private final Setting<Double> range = sg.add(new DoubleSetting.Builder()
        .name("range")
        .description("Maximum distance to hit the crystal from.")
        .defaultValue(4.5).min(1).sliderMax(6)
        .build());

    private final Setting<Boolean> swing = sg.add(new BoolSetting.Builder()
        .name("swing")
        .description("Swing your hand when hitting.")
        .defaultValue(true)
        .build());

    private record Placed(BlockPos base, int tick) {}

    private final List<Placed> placed = new ArrayList<>();
    private int tick;

    public FastCrystal() {
        super(Categories.Combat, "fast-crystal", "Instantly breaks end crystals that you place on obsidian.");
    }

    @Override
    public void onActivate() {
        placed.clear();
        tick = 0;
    }

    @EventHandler
    private void onSend(PacketEvent.Send event) {
        if (mc.player == null || mc.world == null) return;
        if (!(event.packet instanceof PlayerInteractBlockC2SPacket p)) return;
        if (!mc.player.getStackInHand(p.getHand()).isOf(Items.END_CRYSTAL)) return;

        BlockPos base = p.getBlockHitResult().getBlockPos();
        var state = mc.world.getBlockState(base);
        if (!state.isOf(Blocks.OBSIDIAN) && !state.isOf(Blocks.BEDROCK)) return;

        placed.add(new Placed(base, tick));
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
        tick++;

        Iterator<Placed> it = placed.iterator();
        while (it.hasNext()) {
            Placed pl = it.next();
            int age = tick - pl.tick();

            if (age > 40) { it.remove(); continue; }
            if (age < delay.get()) continue;

            Box box = new Box(pl.base().up());
            EndCrystalEntity crystal = null;
            for (EndCrystalEntity c : mc.world.getEntitiesByClass(EndCrystalEntity.class, box, e -> e.isAlive())) {
                crystal = c;
                break;
            }
            if (crystal == null) continue;

            if (mc.player.distanceTo(crystal) <= range.get()) {
                mc.interactionManager.attackEntity(mc.player, crystal);
                if (swing.get()) mc.player.swingHand(Hand.MAIN_HAND);
            }
            it.remove();
        }
    }
                                                 }
