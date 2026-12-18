package com.example.addon.modules;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Categories;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class FastAnchor extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> delay = sg.add(new IntSetting.Builder()
        .name("delay")
        .description("Ticks to wait after the anchor is placed before charging/exploding. 0 = instant.")
        .defaultValue(0).min(0).sliderMax(10)
        .build());

    private final Setting<Boolean> swing = sg.add(new BoolSetting.Builder()
        .name("swing")
        .description("Swing your hand when interacting.")
        .defaultValue(true)
        .build());

    private record Placed(BlockPos pos, int tick) {}

    private final List<Placed> placed = new ArrayList<>();
    private int tick;

    public FastAnchor() {
        super(Categories.Combat, "fast-anchor", "Instantly charges and explodes respawn anchors that you place.");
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
        if (!mc.player.getStackInHand(p.getHand()).isOf(Items.RESPAWN_ANCHOR)) return;

        BlockHitResult hit = p.getBlockHitResult();
        BlockState clicked = mc.world.getBlockState(hit.getBlockPos());
        if (clicked.isOf(Blocks.RESPAWN_ANCHOR)) return;

        BlockPos pos = clicked.isReplaceable() ? hit.getBlockPos() : hit.getBlockPos().offset(hit.getSide());
        placed.add(new Placed(pos, tick));
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        tick++;

        Iterator<Placed> it = placed.iterator();
        while (it.hasNext()) {
            Placed pl = it.next();
            int age = tick - pl.tick();

            if (age > 40) { it.remove(); continue; }
            BlockState state = mc.world.getBlockState(pl.pos());
            if (!state.isOf(Blocks.RESPAWN_ANCHOR)) continue;
            if (age < delay.get()) continue;

            BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(pl.pos()), Direction.UP, pl.pos(), false);

            if (state.get(RespawnAnchorBlock.CHARGES) == 0) {
                FindItemResult glow = InvUtils.findInHotbar(Items.GLOWSTONE);
                if (!glow.found()) {
                    error("No glowstone in hotbar.");
                    it.remove();
                    continue;
                }
                InvUtils.swap(glow.slot(), true);
                BlockUtils.interact(hit, Hand.MAIN_HAND, swing.get());
                InvUtils.swapBack();
            }

            if (mc.player.getMainHandStack().isOf(Items.GLOWSTONE)) {
                FindItemResult other = InvUtils.findInHotbar(s -> !s.isOf(Items.GLOWSTONE));
                if (other.found()) InvUtils.swap(other.slot(), true);
                BlockUtils.interact(hit, Hand.MAIN_HAND, swing.get());
                InvUtils.swapBack();
            } else {
                BlockUtils.interact(hit, Hand.MAIN_HAND, swing.get());
            }

            it.remove();
        }
    }
  }
