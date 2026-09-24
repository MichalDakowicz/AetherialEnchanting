package aetherial.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.AeColours;
import aetherial.registry.AeBlocks;
import aetherial.structure.AltarScan;

/** In-world room diagnosis: every detected component pulses toward the altar, dimmed by actual obstruction. */
public final class StructureTethers {
    private static final int INTERVAL = 4;
    private static final int REFRESH_TICKS = 20;
    private static final int SNEAK_RANGE = 6;

    private record Tether(BlockPos component, DustParticleOptions dust) {}

    private static ClientLevel cachedLevel;
    private static BlockPos cachedAltar;
    private static long lastScan;
    private static List<Tether> tethers = List.of();

    private StructureTethers() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(StructureTethers::tick);
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        LocalPlayer player = client.player;
        if (level == null || player == null) {
            cachedLevel = null;
            cachedAltar = null;
            tethers = List.of();
            return;
        }
        if (client.isPaused() || client.gui.screen() != null
                || level.getGameTime() % INTERVAL != 0) return;

        BlockPos altar = viewedAltar(client, level, player);
        if (altar == null) return;
        if (level != cachedLevel || !altar.equals(cachedAltar)
                || level.getGameTime() - lastScan >= REFRESH_TICKS || level.getGameTime() < lastScan) {
            cachedLevel = level;
            cachedAltar = altar.immutable();
            lastScan = level.getGameTime();
            tethers = scan(level, altar);
        }

        double phase = (level.getGameTime() % 32) / 32.0;
        for (Tether tether : tethers) {
            // Particles accumulate into a line while each pulse moves from a component back to the altar.
            double x = tether.component().getX() + 0.5;
            double y = tether.component().getY() + 0.7;
            double z = tether.component().getZ() + 0.5;
            level.addParticle(tether.dust(),
                x + (altar.getX() - tether.component().getX()) * phase,
                y + (altar.getY() - tether.component().getY()) * phase,
                z + (altar.getZ() - tether.component().getZ()) * phase,
                0, 0, 0);
        }
    }

    private static List<Tether> scan(ClientLevel level, BlockPos altar) {
        List<Tether> found = new ArrayList<>();
        for (var component : AltarScan.locatedComponents(level, altar)) {
            float strength = (float) component.clearness();
            int color = AeColours.blend(0x392850, AeColours.AETHERIAL, 0.2F + 0.8F * strength);
            found.add(new Tether(component.position(), new DustParticleOptions(color, 0.25F + 0.3F * strength)));
        }
        return found;
    }

    private static BlockPos viewedAltar(Minecraft client, ClientLevel level, LocalPlayer player) {
        if (client.hitResult instanceof BlockHitResult hit
                && level.getBlockState(hit.getBlockPos()).is(AeBlocks.ALTAR.get())) {
            return hit.getBlockPos();
        }
        if (!player.isShiftKeyDown()) return null;

        BlockPos centre = player.blockPosition();
        BlockPos closest = null;
        // The search cube keeps the iteration simple, but its corners are farther than the advertised range.
        int nearest = SNEAK_RANGE * SNEAK_RANGE + 1;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-SNEAK_RANGE, -SNEAK_RANGE, -SNEAK_RANGE),
                                                   centre.offset(SNEAK_RANGE, SNEAK_RANGE, SNEAK_RANGE))) {
            int dx = pos.getX() - centre.getX();
            int dy = pos.getY() - centre.getY();
            int dz = pos.getZ() - centre.getZ();
            int distance = dx * dx + dy * dy + dz * dz;
            if (distance < nearest && level.getBlockState(pos).is(AeBlocks.ALTAR.get())) {
                closest = pos.immutable();
                nearest = distance;
            }
        }
        return closest;
    }
}
