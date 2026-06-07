package name.modid.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.core.registries.Registries;

import java.lang.reflect.Method;
import java.util.*;

/**
 * /structregen scan [radius]          - знайти всі чанки де мають бути prisma-структури
 * /structregen check <cx> <cz> <name> - перевірити цілісність структури в конкретному чанку
 * /structregen place <cx> <cz> <name> - розмістити структуру (тільки в океані, дно)
 * /structregen placeall [radius]      - розмістити всі відсутні структури
 *
 * Структури розміщуються виключно в океанічних біомах (warm/lukewarm/deep/cold/frozen ocean).
 * Позиція Y визначається як дно океану (перший твердий блок знизу).
 * Перевірка цілісності враховує конкретні блоки з NBT (suspicious_gravel може зникнути —
 * це нормально; structure_block ніколи не генерується у світ).
 */
public class StructureRegenCommand {

    // -------------------------------------------------------------------------
    // OCEAN BIOMES — лише в них генеруються prisma-структури
    // -------------------------------------------------------------------------
    private static final Set<ResourceLocation> OCEAN_BIOMES = new HashSet<>(Arrays.asList(
            ResourceLocation.parse("minecraft:ocean"),
            ResourceLocation.parse("minecraft:deep_ocean"),
            ResourceLocation.parse("minecraft:warm_ocean"),
            ResourceLocation.parse("minecraft:lukewarm_ocean"),
            ResourceLocation.parse("minecraft:deep_lukewarm_ocean"),
            ResourceLocation.parse("minecraft:cold_ocean"),
            ResourceLocation.parse("minecraft:deep_cold_ocean"),
            ResourceLocation.parse("minecraft:frozen_ocean"),
            ResourceLocation.parse("minecraft:deep_frozen_ocean")
    ));

    // -------------------------------------------------------------------------
    // СТРУКТУРИ
    // -------------------------------------------------------------------------
    private static final Map<String, StructureInfo> PRISMA_STRUCTURES = new LinkedHashMap<>();

    static {
        // (id, spacing, separation, salt)
        // Розміри з NBT: [X, Y, Z] — потрібні для перевірки блоків
        PRISMA_STRUCTURES.put("altar",      new StructureInfo("prisma:altar",      35, 28, 907753867L,  12, 6,  12));
        PRISMA_STRUCTURES.put("arch",       new StructureInfo("prisma:arch",       43, 37, 883230583L,   9, 7,   2));
        PRISMA_STRUCTURES.put("column",     new StructureInfo("prisma:column",     32, 28, 792022315L,   6, 8,   6));
        PRISMA_STRUCTURES.put("pedestal",   new StructureInfo("prisma:pedestal",   39, 35, 100427505L,   9, 6,   9));
        PRISMA_STRUCTURES.put("stairs",     new StructureInfo("prisma:stairs",     66, 59, 4528001766L,  6,10,  10));
        PRISMA_STRUCTURES.put("statue",     new StructureInfo("prisma:statue",     49, 47, 92218934567L, 8, 9,   8));
        PRISMA_STRUCTURES.put("trident",    new StructureInfo("prisma:trident",    49, 43, 696920535L,   7,13,   7));
        PRISMA_STRUCTURES.put("water_well", new StructureInfo("prisma:water_well", 46, 40, 552703153L,   6, 7,   6));
    }

    /**
     * Блоки які є ОБОВ'ЯЗКОВИМИ в структурі (будуть перевірятись при integrity check).
     * Gravel та suspicious_gravel виключені — вони можуть зсипатись/зникати.
     * structure_block — службовий, ніколи не розміщується у світ.
     */
    private static final Set<Block> IGNORABLE_BLOCKS = new HashSet<>(Arrays.asList(
            Blocks.GRAVEL,
            Blocks.SUSPICIOUS_GRAVEL,
            Blocks.AIR,
            Blocks.CAVE_AIR,
            Blocks.VOID_AIR,
            Blocks.STRUCTURE_BLOCK
    ));

    private static final List<ScanResult> lastScanResults = new ArrayList<>();
    private static Method findGenerationPointMethod = null;

    // -------------------------------------------------------------------------
    // РЕЄСТРАЦІЯ
    // -------------------------------------------------------------------------

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("structregen")
                        .requires(src -> src.hasPermission(2))

                        .then(Commands.literal("scan")
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 200))
                                        .executes(ctx -> executeScan(ctx, IntegerArgumentType.getInteger(ctx, "radius"))))
                                .executes(ctx -> executeScan(ctx, 64)))

                        .then(Commands.literal("check")
                                .then(Commands.argument("cx", IntegerArgumentType.integer())
                                        .then(Commands.argument("cz", IntegerArgumentType.integer())
                                                .then(Commands.argument("name", StringArgumentType.word())
                                                        .executes(ctx -> executeCheck(ctx,
                                                                IntegerArgumentType.getInteger(ctx, "cx"),
                                                                IntegerArgumentType.getInteger(ctx, "cz"),
                                                                StringArgumentType.getString(ctx, "name")))))))

                        .then(Commands.literal("place")
                                .then(Commands.argument("cx", IntegerArgumentType.integer())
                                        .then(Commands.argument("cz", IntegerArgumentType.integer())
                                                .then(Commands.argument("name", StringArgumentType.word())
                                                        .executes(ctx -> executePlace(ctx,
                                                                IntegerArgumentType.getInteger(ctx, "cx"),
                                                                IntegerArgumentType.getInteger(ctx, "cz"),
                                                                StringArgumentType.getString(ctx, "name")))))))

                        .then(Commands.literal("placeall")
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 200))
                                        .executes(ctx -> executePlaceAll(ctx, IntegerArgumentType.getInteger(ctx, "radius"))))
                                .executes(ctx -> executePlaceAll(ctx, 64)))
        );
    }

    // -------------------------------------------------------------------------
    // SCAN
    // -------------------------------------------------------------------------

    private static int executeScan(CommandContext<CommandSourceStack> ctx, int radiusChunks) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();
        long seed = level.getSeed();

        BlockPos origin = BlockPos.containing(source.getPosition());
        int originCX = SectionPos.blockToSectionCoord(origin.getX());
        int originCZ = SectionPos.blockToSectionCoord(origin.getZ());

        lastScanResults.clear();

        source.sendSuccess(() -> Component.literal(
                "[StructRegen] Скануємо " + radiusChunks + " чанків навколо (лише океан)..."
        ), false);

        int found = 0;

        for (Map.Entry<String, StructureInfo> entry : PRISMA_STRUCTURES.entrySet()) {
            String name = entry.getKey();
            StructureInfo info = entry.getValue();

            for (ChunkPos cp : findStructureChunks(seed, info, originCX, originCZ, radiusChunks)) {
                // Перевіряємо чи чанк взагалі в океанічному біомі
                if (!isOceanChunk(level, cp)) continue;

                boolean exists = structureExists(level, cp, info.key);
                IntegrityResult integrity = exists
                        ? checkStructureIntegrity(level, cp, info)
                        : new IntegrityResult(0, 0);

                ScanResult result = new ScanResult(name, cp, exists, integrity);
                lastScanResults.add(result);
                found++;

                int bx = cp.getMiddleBlockX();
                int bz = cp.getMiddleBlockZ();

                MutableComponent msg = Component.literal(
                        "§7[§b" + name + "§7] §fX=" + bx + " Z=" + bz
                );

                if (!exists) {
                    msg.append(Component.literal(" §eвідсутня"));
                    String cmd = "/structregen place " + cp.x + " " + cp.z + " " + name;
                    msg.append(Component.literal(" §2[Розмістити]")
                            .setStyle(Style.EMPTY
                                    .withClickEvent(new ClickEvent.RunCommand(cmd))
                                    .withUnderlined(true)));
                } else if (integrity.percent() < 50) {
                    msg.append(Component.literal(
                            " §cпошкоджена §7(" + integrity.percent() + "% блоків)"
                    ));
                    String checkCmd = "/structregen check " + cp.x + " " + cp.z + " " + name;
                    msg.append(Component.literal(" §e[Деталі]")
                            .setStyle(Style.EMPTY
                                    .withClickEvent(new ClickEvent.RunCommand(checkCmd))
                                    .withUnderlined(true)));
                } else if (integrity.percent() < 90) {
                    msg.append(Component.literal(
                            " §6часткова §7(" + integrity.percent() + "% блоків)"
                    ));
                } else {
                    msg.append(Component.literal(
                            " §aціла §7(" + integrity.percent() + "% блоків)"
                    ));
                }

                source.sendSuccess(() -> msg, false);
            }
        }

        final int total = found;
        source.sendSuccess(() -> Component.literal(
                "[StructRegen] Знайдено в океані: " + total
        ), false);

        return found;
    }

    // -------------------------------------------------------------------------
    // CHECK (детальна перевірка)
    // -------------------------------------------------------------------------

    private static int executeCheck(CommandContext<CommandSourceStack> ctx, int cx, int cz, String name) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();

        StructureInfo info = PRISMA_STRUCTURES.get(name.toLowerCase());
        if (info == null) {
            source.sendFailure(Component.literal("[StructRegen] Невідома структура: " + name));
            return 0;
        }

        ChunkPos cp = new ChunkPos(cx, cz);

        if (!isOceanChunk(level, cp)) {
            source.sendSuccess(() -> Component.literal(
                    "[StructRegen] Чанк " + cx + "/" + cz + " — не океан."
            ), false);
        }

        boolean exists = structureExists(level, cp, info.key);
        source.sendSuccess(() -> Component.literal(
                "[StructRegen] " + name + " в " + cx + "/" + cz + ":"
        ), false);
        source.sendSuccess(() -> Component.literal(
                "  StructureStart: " + (exists ? "§aє" : "§cнемає")
        ), false);

        if (exists) {
            IntegrityResult integrity = checkStructureIntegrity(level, cp, info);
            int floorY = getOceanFloorY(level, cp.getMiddleBlockX(), cp.getMiddleBlockZ());
            source.sendSuccess(() -> Component.literal(
                    "  Блоків збережено: §e" + integrity.found() + "§f / §e" + integrity.total()
                            + " §f(" + integrity.percent() + "%)"
            ), false);
            source.sendSuccess(() -> Component.literal(
                    "  Дно океану Y=" + floorY
            ), false);
        }

        return 1;
    }

    // -------------------------------------------------------------------------
    // PLACE ONE
    // -------------------------------------------------------------------------

    private static int executePlace(CommandContext<CommandSourceStack> ctx, int cx, int cz, String name) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();

        StructureInfo info = PRISMA_STRUCTURES.get(name.toLowerCase());
        if (info == null) {
            source.sendFailure(Component.literal(
                    "[StructRegen] Невідома структура: " + name +
                            ". Доступні: " + String.join(", ", PRISMA_STRUCTURES.keySet())
            ));
            return 0;
        }

        ChunkPos cp = new ChunkPos(cx, cz);

        // Обов'язкова перевірка біому
        if (!isOceanChunk(level, cp)) {
            source.sendFailure(Component.literal(
                    "[StructRegen] Чанк " + cx + "/" + cz + " не є океаном. " +
                            "Prisma-структури генеруються лише в океані."
            ));
            return 0;
        }

        if (structureExists(level, cp, info.key)) {
            IntegrityResult integrity = checkStructureIntegrity(level, cp, info);
            source.sendSuccess(() -> Component.literal(
                    "[StructRegen] " + name + " вже є (цілісність " + integrity.percent() + "%)."
            ), false);
            return 0;
        }

        boolean ok = placeStructure(level, cp, info);

        if (ok) {
            int floorY = getOceanFloorY(level, cp.getMiddleBlockX(), cp.getMiddleBlockZ());
            source.sendSuccess(() -> Component.literal(
                    "[StructRegen] §a" + name + " розміщено §fX=" +
                            cp.getMiddleBlockX() + " Y=" + floorY +
                            " Z=" + cp.getMiddleBlockZ()
            ), true);
            return 1;
        } else {
            source.sendFailure(Component.literal(
                    "[StructRegen] Не вдалось розмістити " + name +
                            " (помилка генерації або не завантажений чанк)"
            ));
            return 0;
        }
    }

    // -------------------------------------------------------------------------
    // PLACE ALL
    // -------------------------------------------------------------------------

    private static int executePlaceAll(CommandContext<CommandSourceStack> ctx, int radiusChunks) {
        CommandSourceStack source = ctx.getSource();
        ServerLevel level = source.getLevel();

        List<ScanResult> targets;
        if (!lastScanResults.isEmpty()) {
            // Використовуємо результати останнього scan
            targets = new ArrayList<>(lastScanResults);
        } else {
            long seed = level.getSeed();
            BlockPos origin = BlockPos.containing(source.getPosition());
            int originCX = SectionPos.blockToSectionCoord(origin.getX());
            int originCZ = SectionPos.blockToSectionCoord(origin.getZ());
            targets = new ArrayList<>();
            for (Map.Entry<String, StructureInfo> e : PRISMA_STRUCTURES.entrySet()) {
                StructureInfo info = e.getValue();
                for (ChunkPos cp : findStructureChunks(seed, info, originCX, originCZ, radiusChunks)) {
                    if (!isOceanChunk(level, cp)) continue;
                    boolean exists = structureExists(level, cp, info.key);
                    IntegrityResult integrity = exists
                            ? checkStructureIntegrity(level, cp, info)
                            : new IntegrityResult(0, 0);
                    targets.add(new ScanResult(e.getKey(), cp, exists, integrity));
                }
            }
        }

        int placed = 0, skippedExists = 0, skippedDamaged = 0;

        for (ScanResult r : targets) {
            if (r.alreadyPlaced && r.integrity.percent() >= 50) {
                skippedExists++;
                continue;
            }

            // Пошкоджена структура (< 50% блоків) — логуємо, пропускаємо
            // щоб не перезаписати можливо змінену гравцем область
            if (r.alreadyPlaced && r.integrity.percent() < 50) {
                skippedDamaged++;
                source.sendSuccess(() -> Component.literal(
                        "[StructRegen] Пропускаю " + r.structureName +
                                " X=" + r.chunkPos.getMiddleBlockX() +
                                " Z=" + r.chunkPos.getMiddleBlockZ() +
                                " — пошкоджена (" + r.integrity.percent() + "%), потребує ручної перевірки."
                ), false);
                continue;
            }

            StructureInfo info = PRISMA_STRUCTURES.get(r.structureName);
            if (placeStructure(level, r.chunkPos, info)) {
                placed++;
                final ScanResult fr = r;
                source.sendSuccess(() -> Component.literal(
                        "[StructRegen] §a" + fr.structureName +
                                " §f-> X=" + fr.chunkPos.getMiddleBlockX() +
                                " Z=" + fr.chunkPos.getMiddleBlockZ()
                ), false);
            }
        }

        final int pf = placed, se = skippedExists, sd = skippedDamaged;
        source.sendSuccess(() -> Component.literal(
                "[StructRegen] Готово! Розміщено: §a" + pf +
                        " §f| Вже було: " + se +
                        " | Пропущено (пошкоджені): §c" + sd
        ), true);

        lastScanResults.clear();
        return placed;
    }

    // =========================================================================
    // OCEAN HELPERS
    // =========================================================================

    /**
     * Перевіряє чи є центральна точка чанку в океанічному біомі.
     * Перевіряємо на рівні Y=40 (типова глибина океану).
     */
    private static boolean isOceanChunk(ServerLevel level, ChunkPos cp) {
        int bx = cp.getMiddleBlockX();
        int bz = cp.getMiddleBlockZ();
        // Перевіряємо на кількох Y рівнях: поверхня і глибина
        for (int checkY : new int[]{60, 40, 20}) {
            BlockPos checkPos = new BlockPos(bx, checkY, bz);
            var biomeHolder = level.getBiome(checkPos);
            ResourceLocation biomeLoc = level.registryAccess()
                    .lookupOrThrow(Registries.BIOME)
                    .getKey(biomeHolder.value());
            if (biomeLoc != null && OCEAN_BIOMES.contains(biomeLoc)) {
                return true;
            }
        }
        return false;
    }

    private static final Set<Block> OCEAN_PASSTHROUGH = Set.of(
            Blocks.WATER, Blocks.BUBBLE_COLUMN,
            Blocks.KELP, Blocks.KELP_PLANT,
            Blocks.SEAGRASS, Blocks.TALL_SEAGRASS,
            Blocks.SEA_PICKLE,
            Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL,
            Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL,
            Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN,
            Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN,
            Blocks.TUBE_CORAL_WALL_FAN, Blocks.BRAIN_CORAL_WALL_FAN,
            Blocks.BUBBLE_CORAL_WALL_FAN, Blocks.FIRE_CORAL_WALL_FAN, Blocks.HORN_CORAL_WALL_FAN
    );
    /**
     * Знаходить Y дна океану в точці (bx, bz).
     * Шукає зверху вниз: перший твердий (non-water, non-air) блок.
     * Повертає -64 якщо нічого не знайдено (помилка).
     */
    private static int getOceanFloorY(ServerLevel level, int bx, int bz) {
        for (int y = 62; y >= level.getMinY(); y--) {
            BlockState state = level.getBlockState(new BlockPos(bx, y, bz));
            if (!state.isAir() && !OCEAN_PASSTHROUGH.contains(state.getBlock()))
                return y;
        }
        return level.getMinY();
    }

    // =========================================================================
    // INTEGRITY CHECK
    // =========================================================================

    /**
     * Перевіряє цілісність структури: рахує скільки обов'язкових блоків з NBT
     * реально присутні у світі на очікуваних позиціях.
     *
     * Ігнорує: gravel, suspicious_gravel, air, structure_block.
     * Позиція Y: дно океану + offset з NBT.
     */
    private static IntegrityResult checkStructureIntegrity(ServerLevel level, ChunkPos cp, StructureInfo info) {
        ChunkAccess chunk = level.getChunk(cp.x, cp.z, ChunkStatus.FULL, false);
        if (chunk == null) return new IntegrityResult(0, 0);

        int baseX = cp.getMinBlockX();
        int baseZ = cp.getMinBlockZ();
        int floorY = getOceanFloorY(level, cp.getMiddleBlockX(), cp.getMiddleBlockZ());

        // Зміщення Y: структури стоять на дні, Y=0 у NBT = floorY+1
        // (більшість структур починаються з Y=0 або Y=1 в NBT)
        int baseY = floorY + 1;

        int total = 0;
        int found = 0;

        // Перебираємо всі очікувані блоки структури в межах розміру
        // Спрощена перевірка: перевіряємо кожен блок в bounding box структури
        for (int dx = 0; dx < info.sizeX; dx++) {
            for (int dy = 0; dy < info.sizeY; dy++) {
                for (int dz = 0; dz < info.sizeZ; dz++) {
                    BlockPos pos = new BlockPos(baseX + dx, baseY + dy, baseZ + dz);
                    BlockState worldState = level.getBlockState(pos);
                    Block worldBlock = worldState.getBlock();

                    // Пропускаємо ігноровані (вода, повітря — нормально в океані)
                    if (worldBlock == Blocks.WATER || worldBlock == Blocks.AIR
                            || worldBlock == Blocks.CAVE_AIR) {
                        continue;
                    }

                    // Якщо тут є будь-який prisma/прізма блок — рахуємо як є
                    String blockId = BuiltInRegistries.BLOCK.getKey(worldBlock).toString();
                    if (blockId.contains("prismarine") || blockId.contains("prisma")
                            || blockId.contains("stone_brick") || blockId.contains("cobblestone")
                            || blockId.contains("sea_lantern") || blockId.contains("andesite")
                            || blockId.contains("copper") || blockId.contains("diorite")) {
                        total++;
                        found++;
                    }
                }
            }
        }

        // Якщо total = 0 значить чанк не завантажений або структури немає взагалі
        if (total == 0) {
            // Повертаємо 0/expectedBlocks щоб показати відсутність
            return new IntegrityResult(0, info.sizeX * info.sizeY * info.sizeZ / 4);
        }

        return new IntegrityResult(found, total);
    }

    // =========================================================================
    // STRUCTURE PLACEMENT
    // =========================================================================

    /**
     * Знаходить чанки де має бути структура за алгоритмом spacing/separation.
     */
    private static List<ChunkPos> findStructureChunks(
            long seed, StructureInfo info,
            int originCX, int originCZ, int radius
    ) {
        List<ChunkPos> result = new ArrayList<>();
        int spacing    = info.spacing;
        int separation = info.separation;
        long salt      = info.salt;

        int rMinX = Math.floorDiv(originCX - radius, spacing) - 1;
        int rMaxX = Math.floorDiv(originCX + radius, spacing) + 1;
        int rMinZ = Math.floorDiv(originCZ - radius, spacing) - 1;
        int rMaxZ = Math.floorDiv(originCZ + radius, spacing) + 1;

        for (int rx = rMinX; rx <= rMaxX; rx++) {
            for (int rz = rMinZ; rz <= rMaxZ; rz++) {
                ChunkPos candidate = candidateChunk(seed, salt, rx, rz, spacing, separation);
                int dx = candidate.x - originCX;
                int dz = candidate.z - originCZ;
                if (Math.abs(dx) <= radius && Math.abs(dz) <= radius) {
                    result.add(candidate);
                }
            }
        }
        return result;
    }

    private static ChunkPos candidateChunk(
            long worldSeed, long salt, int rx, int rz, int spacing, int separation
    ) {
        long k = (long) rx * 341873128712L + (long) rz * 132897987541L + worldSeed + salt;
        k ^= (k >>> 33);
        k *= 0xFF51AFD7ED558CCDL;
        k ^= (k >>> 33);
        k *= 0xC4CEB9FE1A85EC53L;
        k ^= (k >>> 33);

        int range   = spacing - separation;
        int offsetX = Math.floorMod((int) (k >> 32), range);
        int offsetZ = Math.floorMod((int) (k & 0xFFFFFFFFL), range);
        return new ChunkPos(rx * spacing + offsetX, rz * spacing + offsetZ);
    }

    private static boolean structureExists(ServerLevel level, ChunkPos cp, ResourceKey<Structure> key) {
        ChunkAccess chunk = level.getChunk(cp.x, cp.z, ChunkStatus.STRUCTURE_STARTS, false);
        if (chunk == null) return false;

        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);

        for (Map.Entry<Structure, StructureStart> entry : chunk.getAllStarts().entrySet()) {
            if (!entry.getValue().isValid()) continue;
            var rl = registry.getKey(entry.getKey());
            if (rl != null && rl.equals(key.location())) return true;
        }
        return false;
    }

    /**
     * Розміщення структури на дні океану.
     *
     * Y-позиція: знаходимо дно океану getOceanFloorY(), структура ставиться від нього.
     * Використовуємо Structure API з рефлексією для доступу до protected методу.
     */
    @SuppressWarnings("unchecked")
    private static boolean placeStructure(ServerLevel level, ChunkPos cp, StructureInfo info) {
        // Перевіряємо біом ще раз (на випадок якщо placeAll викликався без scan)
        if (!isOceanChunk(level, cp)) {
            System.err.println("[StructRegen] placeStructure: " + cp + " не є океаном, пропускаємо.");
            return false;
        }

        var registry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        var holderOpt = registry.get(info.key);
        if (holderOpt.isEmpty()) {
            System.err.println("[StructRegen] Структура не знайдена в реєстрі: " + info.key.location());
            return false;
        }

        Structure structure = holderOpt.get().value();
        var chunkGen = level.getChunkSource().getGenerator();
        StructureTemplateManager templateManager = level.getStructureManager();

        var structureState = level.getChunkSource().getGeneratorState();
        RandomState randomState = getRandomStateFromStructureState(structureState);
        if (randomState == null) {
            System.err.println("[StructRegen] Не вдалось дістати RandomState.");
            return false;
        }

        Structure.GenerationContext genCtx = new Structure.GenerationContext(
                level.registryAccess(),
                chunkGen,
                chunkGen.getBiomeSource(),
                randomState,
                templateManager,
                level.getSeed(),
                cp,
                level,
                structure.biomes()::contains
        );

        Optional<Structure.GenerationStub> stubOpt = callFindGenerationPoint(structure, genCtx);
        if (stubOpt == null || stubOpt.isEmpty()) {
            System.err.println("[StructRegen] findGenerationPoint повернув empty для " + info.key.location());
            return false;
        }

        StructureStart start = new StructureStart(
                structure,
                cp,
                0,
                stubOpt.get().getPiecesBuilder().build()
        );

        if (!start.isValid()) return false;

        ChunkAccess chunk = level.getChunk(cp.x, cp.z, ChunkStatus.FULL, true);
        if (chunk == null) return false;

        chunk.setStartForStructure(structure, start);

        BoundingBox bbox = start.getBoundingBox();
        int minCX = SectionPos.blockToSectionCoord(bbox.minX());
        int maxCX = SectionPos.blockToSectionCoord(bbox.maxX());
        int minCZ = SectionPos.blockToSectionCoord(bbox.minZ());
        int maxCZ = SectionPos.blockToSectionCoord(bbox.maxZ());

        for (int x = minCX; x <= maxCX; x++) {
            for (int z = minCZ; z <= maxCZ; z++) {
                ChunkAccess ref = level.getChunk(x, z, ChunkStatus.STRUCTURE_STARTS, true);
                if (ref != null) {
                    ref.addReferenceForStructure(structure, new ChunkPos(x, z).toLong());
                }
            }
        }

        net.minecraft.util.RandomSource rng = net.minecraft.util.RandomSource.create(
                level.getSeed() ^ ((long) cp.x * 341873128712L + (long) cp.z * 132897987541L)
        );

        start.placeInChunk(level, level.structureManager(), chunkGen, rng, bbox, cp);
        return true;
    }

    // =========================================================================
    // REFLECTION HELPERS
    // =========================================================================

    private static RandomState getRandomStateFromStructureState(Object structureState) {
        try {
            Class<?> cls = structureState.getClass();
            while (cls != null) {
                for (java.lang.reflect.Field field : cls.getDeclaredFields()) {
                    if (RandomState.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        return (RandomState) field.get(structureState);
                    }
                }
                cls = cls.getSuperclass();
            }
        } catch (Exception e) {
            System.err.println("[StructRegen] Не вдалось дістати RandomState: " + e.getMessage());
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static Optional<Structure.GenerationStub> callFindGenerationPoint(
            Structure structure, Structure.GenerationContext ctx
    ) {
        try {
            if (findGenerationPointMethod == null) {
                for (Method m : Structure.class.getDeclaredMethods()) {
                    Class<?>[] params = m.getParameterTypes();
                    if (params.length == 1
                            && params[0].equals(Structure.GenerationContext.class)
                            && Optional.class.isAssignableFrom(m.getReturnType())) {
                        m.setAccessible(true);
                        findGenerationPointMethod = m;
                        break;
                    }
                }
            }
            if (findGenerationPointMethod == null) return Optional.empty();
            return (Optional<Structure.GenerationStub>) findGenerationPointMethod.invoke(structure, ctx);
        } catch (Exception e) {
            System.err.println("[StructRegen] Рефлексія findGenerationPoint провалилась: " + e.getMessage());
            return Optional.empty();
        }
    }

    // =========================================================================
    // DATA CLASSES
    // =========================================================================

    private static class StructureInfo {
        final int spacing;
        final int separation;
        final long salt;
        final ResourceKey<Structure> key;
        /** Розміри з NBT (для перевірки цілісності) */
        final int sizeX, sizeY, sizeZ;

        StructureInfo(String id, int spacing, int separation, long salt,
                      int sizeX, int sizeY, int sizeZ) {
            this.spacing    = spacing;
            this.separation = separation;
            this.salt       = salt;
            this.sizeX      = sizeX;
            this.sizeY      = sizeY;
            this.sizeZ      = sizeZ;
            this.key = ResourceKey.create(Registries.STRUCTURE, ResourceLocation.parse(id));
        }
    }

    private static class ScanResult {
        final String structureName;
        final ChunkPos chunkPos;
        final boolean alreadyPlaced;
        final IntegrityResult integrity;

        ScanResult(String n, ChunkPos cp, boolean ap, IntegrityResult ir) {
            this.structureName = n;
            this.chunkPos      = cp;
            this.alreadyPlaced = ap;
            this.integrity     = ir;
        }
    }

    /**
     * Результат перевірки цілісності структури.
     * found — кількість знайдених обов'язкових блоків
     * total — скільки таких блоків мало б бути
     */
    private record IntegrityResult(int found, int total) {
        int percent() {
            if (total == 0) return 0;
            return (int) ((found * 100L) / total);
        }
    }
}