package com.example.addon.modules;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ObsidianCrystal extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> placeDelay = sg.add(new IntSetting.Builder()
        .name("place-delay")
        .description("Ticks to wait after the obsidian appears before placing the crystal. 0 = instant.")
        .defaultValue(0).min(0).sliderMax(10).build());

    private final Setting<Integer> breakDelay = sg.add(new IntSetting.Builder()
        .name("break-delay")
        .description("Ticks to wait after the crystal appears before hitting it. 0 = instant.")
        .defaultValue(0).min(0).sliderMax(10).build());

    private final Setting<Double> range = sg.add(new DoubleSetting.Builder()
        .name("range")
        .description("Maximum distance to place / hit the crystal from.")
        .defaultValue(4.5).min(0).sliderMax(6).build());

    private final Setting<Boolean> swing = sg.add(new BoolSetting.Builder()
        .name("swing")
        .description("Swing your hand when placing / hitting.")
        .defaultValue(true).build());

    private static final class Job {
        final BlockPos base;
        int age;
        boolean crystalPlaced;
        int crystalAge;

        Job(BlockPos base) {
            this.base = base;
        }
    }

    private final List<Job> jobs = new ArrayList<>();

    public ObsidianCrystal() {
        super(Categories.Combat, "obsidian-crystal",
            "Places an end crystal on every obsidian block you place and breaks it instantly.");
    }

    @Override
    public void onActivate() {
        jobs.clear();
    }

    @EventHandler
    private void onSend(PacketEvent.Send event) {
        if (mc.player == null || mc.world == null) return;
        if (!(event.packet instanceof PlayerInteractBlockC2SPacket packet)) return;
        if (!mc.player.getStackInHand(packet.getHand()).isOf(Items.OBSIDIAN)) return;

        BlockHitResult hit = packet.getBlockHitResult();
        jobs.add(new Job(hit.getBlockPos().offset(hit.getSide())));
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null || mc.interactionManager == null) return;

        Iterator<Job> it = jobs.iterator();
        while (it.hasNext()) {
            Job job = it.next();
            job.age++;

            if (job.age > 40) {
                it.remove();
                continue;
            }

            if (!mc.world.getBlockState(job.base).isOf(Blocks.OBSIDIAN)) continue;

            if (!job.crystalPlaced) {
                if (job.age < placeDelay.get()) continue;
                if (!mc.world.getBlockState(job.base.up()).isAir()) {
                    it.remove();
                    continue;
                }
                if (mc.player.squaredDistanceTo(Vec3d.ofCenter(job.base)) > range.get() * range.get()) {
                    it.remove();
                    continue;
                }

                FindItemResult crystal = InvUtils.findInHotbar(Items.END_CRYSTAL);
                if (!crystal.found()) {
                    error("No end crystals in hotbar.");
                    it.remove();
                    continue;
                }

                Hand hand = crystal.getHand();
                boolean swapped = false;
                if (hand == null) {
                    swapped = InvUtils.swap(crystal.slot(), true);
                    hand = Hand.MAIN_HAND;
                }

                BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(job.base), Direction.UP, job.base, false);
                BlockUtils.interact(hit, hand, swing.get());

                if (swapped) InvUtils.swapBack();
                job.crystalPlaced = true;
                job.crystalAge = 0;
                continue;
            }

            job.crystalAge++;
            if (job.crystalAge < breakDelay.get()) continue;

            EndCrystalEntity target = null;
            for (EndCrystalEntity c : mc.world.getEntitiesByClass(EndCrystalEntity.class,
                new Box(job.base.up()), e -> e.isAlive())) {
                target = c;
                break;
            }

            if (target != null) {
                if (mc.player.distanceTo(target) <= range.get()) {
                    mc.interactionManager.attackEntity(mc.player, target);
                    if (swing.get()) mc.player.swingHand(Hand.MAIN_HAND);
                }
                it.remove();
            } else if (job.crystalAge > 10) {
                it.remove();
            }
        }
    }
}
