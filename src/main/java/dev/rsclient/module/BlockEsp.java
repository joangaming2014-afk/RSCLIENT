package dev.rsclient.module;

import dev.rsclient.setting.BoolSetting;
import dev.rsclient.setting.ModeSetting;
import dev.rsclient.setting.NumSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Block ESP: finds chosen blocks (ancient debris by default) in chunks the server has sent
 * you and outlines them on screen through walls, with distance labels and optional tracers.
 *
 * It is drawn as a screen-space overlay (projected boxes), not as real 3D geometry.
 * It can only show blocks your client actually has; on servers with anti-xray, hidden
 * blocks are not sent to you, so they cannot be shown.
 */
public class BlockEsp extends Module {
    private static final class Target {
        final Block[] blocks;
        final int color;
        final BoolSetting enabled;
        Target(BoolSetting enabled, int color, Block... blocks) {
            this.enabled = enabled; this.color = color; this.blocks = blocks;
        }
        boolean matches(BlockState s) {
            Block b = s.getBlock();
            for (Block x : blocks) if (x == b) return true;
            return false;
        }
    }

    private static final class Found {
        final BlockPos pos; final int color;
        Found(BlockPos pos, int color) { this.pos = pos; this.color = color; }
    }

    public final NumSetting range = add(new NumSetting("Range (chunks)", 8, 1, 16, 1));
    public final NumSetting maxDist = add(new NumSetting("Max distance (blocks)", 128, 16, 256, 8));
    public final BoolSetting debris = add(new BoolSetting("Ancient debris", true));
    public final BoolSetting diamond = add(new BoolSetting("Diamond ore", false));
    public final BoolSetting emerald = add(new BoolSetting("Emerald ore", false));
    public final BoolSetting gold = add(new BoolSetting("Gold ore", false));
    public final BoolSetting iron = add(new BoolSetting("Iron ore", false));
    public final BoolSetting redstone = add(new BoolSetting("Redstone/lapis", false));
    public final BoolSetting coal = add(new BoolSetting("Coal ore", false));
    public final ModeSetting style = add(new ModeSetting("Style", "Filled", "Outline", "Filled"));
    public final BoolSetting distance = add(new BoolSetting("Show distance", true));
    public final BoolSetting tracers = add(new BoolSetting("Tracers", false));
    public final NumSetting alpha = add(new NumSetting("Fill opacity", 70, 20, 200, 10));

    private final Target[] targets = {
            new Target(debris, 0xFF8844, Blocks.ANCIENT_DEBRIS),
            new Target(diamond, 0x33DDFF, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE),
            new Target(emerald, 0x22DD55, Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE),
            new Target(gold, 0xFFDD33, Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE,
                    Blocks.NETHER_GOLD_ORE),
            new Target(iron, 0xDDBB99, Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE),
            new Target(redstone, 0xFF3333, Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
                    Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE),
            new Target(coal, 0x777777, Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE),
    };

    private final Map<Long, List<Found>> cache = new HashMap<>();
    private final Map<Long, Integer> scannedAt = new HashMap<>();
    private int tickCount;

    public BlockEsp() {
        super("BlockESP", "Highlights chosen ores through walls (ancient debris by default).", Category.RENDER);
    }

    @Override public void onEnable() { cache.clear(); scannedAt.clear(); }
    @Override public void onDisable() { cache.clear(); scannedAt.clear(); }

    private static long key(int cx, int cz) { return (((long) cx) << 32) ^ (cz & 0xFFFFFFFFL); }

    private boolean wanted(BlockState s) {
        for (Target t : targets) if (t.enabled.get() && t.matches(s)) return true;
        return false;
    }

    private int colorOf(BlockState s) {
        for (Target t : targets) if (t.enabled.get() && t.matches(s)) return t.color;
        return 0xFFFFFF;
    }

    @Override
    public void onTick() {
        if (mc.world == null || mc.player == null) return;
        tickCount++;

        int pcx = mc.player.getBlockX() >> 4, pcz = mc.player.getBlockZ() >> 4;
        int r = range.asInt();

        // forget chunks that left the range
        Iterator<Long> it = cache.keySet().iterator();
        while (it.hasNext()) {
            long k = it.next();
            int cx = (int) (k >> 32), cz = (int) k;
            if (Math.abs(cx - pcx) > r + 1 || Math.abs(cz - pcz) > r + 1) {
                it.remove();
                scannedAt.remove(k);
            }
        }

        // scan a few stale chunks per tick so there is no lag spike
        int budget = 3;
        for (int dx = -r; dx <= r && budget > 0; dx++) {
            for (int dz = -r; dz <= r && budget > 0; dz++) {
                int cx = pcx + dx, cz = pcz + dz;
                long k = key(cx, cz);
                Integer last = scannedAt.get(k);
                if (last != null && tickCount - last < 100) continue;
                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;
                cache.put(k, scan(chunk));
                scannedAt.put(k, tickCount);
                budget--;
            }
        }
    }

    private List<Found> scan(WorldChunk chunk) {
        List<Found> out = new ArrayList<>();
        ChunkSection[] sections = chunk.getSectionArray();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(this::wanted)) continue;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        BlockState s = sec.getBlockState(x, y, z);
                        if (wanted(s)) {
                            out.add(new Found(new BlockPos(chunk.getPos().getStartX() + x,
                                    chunk.getBottomY() + i * 16 + y,
                                    chunk.getPos().getStartZ() + z), colorOf(s)));
                        }
                    }
        }
        return out;
    }

    // ------------------------------------------------------------------ rendering

    public void render(DrawContext ctx) {
        if (mc.player == null || mc.world == null || mc.options.hudHidden) return;

        final int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        final Vec3d eye = mc.player.getEyePos();
        final double yaw = Math.toRadians(mc.player.getYaw());
        final double pitch = Math.toRadians(mc.player.getPitch());

        // camera basis
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        double fovV = Math.toRadians(mc.options.getFov().getValue());
        double tanHalf = Math.tan(fovV / 2.0);
        double aspect = (double) w / h;
        double maxD = maxDist.get();
        boolean filled = style.get().equals("Filled");
        int fillA = alpha.asInt();
        int tracerCount = 0;

        for (List<Found> list : cache.values()) {
            for (Found f : list) {
                double cx = f.pos.getX() + 0.5, cy = f.pos.getY() + 0.5, cz = f.pos.getZ() + 0.5;
                double dist = Math.sqrt((cx - eye.x) * (cx - eye.x) + (cy - eye.y) * (cy - eye.y)
                        + (cz - eye.z) * (cz - eye.z));
                if (dist > maxD) continue;

                double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
                double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
                boolean ok = true;
                for (int c = 0; c < 8 && ok; c++) {
                    double px = f.pos.getX() + (c & 1), py = f.pos.getY() + ((c >> 1) & 1), pz = f.pos.getZ() + ((c >> 2) & 1);
                    double dx = px - eye.x, dy = py - eye.y, dz = pz - eye.z;
                    double z = dx * fx + dy * fy + dz * fz;
                    if (z < 0.05) { ok = false; break; }
                    double x = dx * rx + dy * ry + dz * rz;
                    double y = dx * ux + dy * uy + dz * uz;
                    double sx = w / 2.0 * (1 + x / (z * tanHalf * aspect));
                    double sy = h / 2.0 * (1 - y / (z * tanHalf));
                    minX = Math.min(minX, sx); maxX = Math.max(maxX, sx);
                    minY = Math.min(minY, sy); maxY = Math.max(maxY, sy);
                }
                if (!ok || maxX < 0 || minX > w || maxY < 0 || minY > h) continue;

                int x1 = (int) Math.floor(minX), y1 = (int) Math.floor(minY);
                int x2 = (int) Math.ceil(maxX), y2 = (int) Math.ceil(maxY);
                if (x2 - x1 < 3) { x1 -= 1; x2 += 1; }
                if (y2 - y1 < 3) { y1 -= 1; y2 += 1; }
                int solid = 0xFF000000 | f.color;

                if (filled) ctx.fill(x1, y1, x2, y2, (fillA << 24) | f.color);
                ctx.fill(x1, y1, x2, y1 + 1, solid);
                ctx.fill(x1, y2 - 1, x2, y2, solid);
                ctx.fill(x1, y1, x1 + 1, y2, solid);
                ctx.fill(x2 - 1, y1, x2, y2, solid);

                if (distance.get()) {
                    String t = (int) dist + "m";
                    ctx.drawTextWithShadow(mc.textRenderer, t, (x1 + x2) / 2 - mc.textRenderer.getWidth(t) / 2,
                            y1 - 10, solid);
                }

                if (tracers.get() && tracerCount++ < 40) {
                    line(ctx, w / 2, h, (x1 + x2) / 2, (y1 + y2) / 2, solid);
                }
            }
        }
    }

    private static void line(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.min(2000, Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i += 1) {
            int x = x0 + (x1 - x0) * i / steps;
            int y = y0 + (y1 - y0) * i / steps;
            ctx.fill(x, y, x + 1, y + 1, color);
        }
    }
}
