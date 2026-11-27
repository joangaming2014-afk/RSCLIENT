package dev.rsclient.module;

import dev.rsclient.setting.BoolSetting;
import dev.rsclient.setting.NumSetting;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.*;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Scans the chunks the server has sent you for signs of player activity
 * (storage, furnaces, beds, signs, "unnatural" blocks) and scores each chunk.
 * It only reads data your client already has; it does not request anything extra.
 */
public class BaseFinder extends Module {
    public static class Hit {
        public final int cx, cz;
        public int score;
        public BlockPos sample;
        Hit(int cx, int cz, int score, BlockPos sample) {
            this.cx = cx; this.cz = cz; this.score = score; this.sample = sample;
        }
    }

    private static final Set<Block> UNNATURAL = Set.of(
            Blocks.CRAFTING_TABLE, Blocks.GLASS, Blocks.GLASS_PANE, Blocks.REDSTONE_BLOCK,
            Blocks.OBSERVER, Blocks.PISTON, Blocks.STICKY_PISTON, Blocks.TNT,
            Blocks.IRON_BLOCK, Blocks.GOLD_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.EMERALD_BLOCK,
            Blocks.NETHERITE_BLOCK, Blocks.LODESTONE, Blocks.JUKEBOX, Blocks.ENCHANTING_TABLE,
            Blocks.ANVIL, Blocks.BLAST_FURNACE, Blocks.SMOKER, Blocks.LECTERN);

    public final NumSetting range = add(new NumSetting("Range (chunks)", 8, 2, 32, 1));
    public final NumSetting minScore = add(new NumSetting("Min score", 4, 1, 100, 1));
    public final NumSetting interval = add(new NumSetting("Scan interval (ticks)", 40, 5, 400, 5));
    public final NumSetting maxResults = add(new NumSetting("Max results shown", 8, 1, 20, 1));
    public final BoolSetting chests = add(new BoolSetting("Chests", true));
    public final BoolSetting barrels = add(new BoolSetting("Barrels", true));
    public final BoolSetting shulkers = add(new BoolSetting("Shulker boxes", true));
    public final BoolSetting enderChests = add(new BoolSetting("Ender chests", true));
    public final BoolSetting furnaces = add(new BoolSetting("Furnaces", true));
    public final BoolSetting hoppers = add(new BoolSetting("Hoppers/droppers", true));
    public final BoolSetting beds = add(new BoolSetting("Beds", true));
    public final BoolSetting signs = add(new BoolSetting("Signs", true));
    public final BoolSetting utility = add(new BoolSetting("Brewing/beacons", true));
    public final BoolSetting spawners = add(new BoolSetting("Spawners", false));
    public final BoolSetting blockScan = add(new BoolSetting("Scan placed blocks", false));
    public final BoolSetting chat = add(new BoolSetting("Chat alerts", true));
    public final BoolSetting clear = add(new BoolSetting("Clear results", false));

    public final Map<Long, Hit> hits = new LinkedHashMap<>();
    private final Set<Long> alerted = new HashSet<>();
    private int timer;

    public BaseFinder() {
        super("BaseFinder", "Highlights chunks showing signs of player bases.", Category.WORLD);
    }

    @Override public void onEnable() { timer = 1000; }

    @Override public void onDisable() { hits.clear(); alerted.clear(); }

    public List<Hit> sorted() {
        List<Hit> list = new ArrayList<>(hits.values());
        list.sort((a, b) -> Integer.compare(b.score, a.score));
        return list;
    }

    @Override
    public void onTick() {
        if (clear.get()) {
            hits.clear();
            alerted.clear();
            clear.set(false);
        }
        if (++timer < interval.asInt()) return;
        timer = 0;
        if (mc.world == null || mc.player == null) return;

        int pcx = mc.player.getBlockX() >> 4;
        int pcz = mc.player.getBlockZ() >> 4;
        int r = range.asInt();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = pcx + dx, cz = pcz + dz;
                long key = (((long) cx) << 32) ^ (cz & 0xFFFFFFFFL);
                WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) continue;

                BlockPos[] sample = new BlockPos[1];
                int score = scoreChunk(chunk, sample);
                if (score >= minScore.asInt()) {
                    Hit h = hits.get(key);
                    if (h == null) {
                        h = new Hit(cx, cz, score, sample[0]);
                        hits.put(key, h);
                    } else {
                        h.score = score;
                        h.sample = sample[0];
                    }
                    if (chat.get() && alerted.add(key) && sample[0] != null) {
                        mc.player.sendMessage(Text.literal("[BaseFinder] Possible base near X "
                                + sample[0].getX() + " Z " + sample[0].getZ() + " (score " + score + ")"), false);
                    }
                } else {
                    hits.remove(key);
                }
            }
        }
    }

    private int scoreChunk(WorldChunk chunk, BlockPos[] sample) {
        int score = 0;
        for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
            int w = weight(e.getValue());
            if (w > 0) {
                score += w;
                if (sample[0] == null) sample[0] = e.getKey();
            }
        }
        if (blockScan.get()) score += scanBlocks(chunk, sample);
        return score;
    }

    private int weight(BlockEntity be) {
        if (be instanceof ChestBlockEntity) return chests.get() ? 2 : 0;
        if (be instanceof BarrelBlockEntity) return barrels.get() ? 2 : 0;
        if (be instanceof ShulkerBoxBlockEntity) return shulkers.get() ? 4 : 0;
        if (be instanceof EnderChestBlockEntity) return enderChests.get() ? 2 : 0;
        if (be instanceof AbstractFurnaceBlockEntity) return furnaces.get() ? 2 : 0;
        if (be instanceof HopperBlockEntity || be instanceof DispenserBlockEntity) return hoppers.get() ? 2 : 0;
        if (be instanceof BedBlockEntity) return beds.get() ? 2 : 0;
        if (be instanceof SignBlockEntity) return signs.get() ? 1 : 0;
        if (be instanceof BrewingStandBlockEntity || be instanceof BeaconBlockEntity) return utility.get() ? 3 : 0;
        if (be instanceof MobSpawnerBlockEntity) return spawners.get() ? 3 : 0;
        return 0;
    }

    private static boolean unnatural(BlockState s) { return UNNATURAL.contains(s.getBlock()); }

    private int scanBlocks(WorldChunk chunk, BlockPos[] sample) {
        int found = 0;
        ChunkSection[] sections = chunk.getSectionArray();
        for (int i = 0; i < sections.length; i++) {
            ChunkSection sec = sections[i];
            if (sec == null || sec.isEmpty() || !sec.hasAny(BaseFinder::unnatural)) continue;
            for (int y = 0; y < 16; y++)
                for (int z = 0; z < 16; z++)
                    for (int x = 0; x < 16; x++) {
                        if (unnatural(sec.getBlockState(x, y, z))) {
                            found++;
                            if (sample[0] == null) {
                                sample[0] = new BlockPos(chunk.getPos().getStartX() + x,
                                        chunk.getBottomY() + i * 16 + y,
                                        chunk.getPos().getStartZ() + z);
                            }
                        }
                    }
            if (found >= 40) return 40;
        }
        return found;
    }
}
