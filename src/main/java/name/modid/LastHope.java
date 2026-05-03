package name.modid;


import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import name.modid.binding.RopeBindingLogic;
import name.modid.block.*;
import name.modid.command.FoodLimitCommand;
import name.modid.command.MediaCommand;
import name.modid.command.MusicDiscCommand;
import name.modid.craft.CauldronCrafting;
import name.modid.craft.TrimRemoveCrafting;
//import name.modid.entity.SulferCubeEntity;
//import name.modid.entity.DragonflyEntity;
import name.modid.entity.passive.Butterfly;
import name.modid.poution.CustomPotions;
import name.modid.item.*;

import name.modid.snow.PlayerSnowTracker;
import name.modid.snow.SnowMeltCommand;
import name.modid.snow.SnowMeltHandler;
import name.modid.sponsor.*;
import name.modid.trade.FarmerTrades;
import name.modid.trim.TrimRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
//import name.modid.ModEntities;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;



public class LastHope implements ModInitializer {

    public static final String MOD_ID = "lasthope";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);


    public static ModConfig CONFIG;
    public static SponsorManager SPONSOR_MANAGER;

    public static EntityType<TomatoProjectile> TOMATO_PROJECTILE;
    public static EntityType<Butterfly> BUTTERFLY;
//    public static EntityType<SulferCubeEntity> SULFER_CUBE;


    public static Block TOMATO_CROP;
    public static Block RADIO_BLOCK;
    public static Block CABBAGE_CROP;

    public static Item BOXWITHRADIOITEM;

    public static Item PLANSHET;
    public static Item BUTTERFLY_SPAWN;
    public static Item ENDER_POUCH;
    public static Item COMPOSITE;
    public static Item INSPECT_STICK;
    public static Item COMPRESSED_PAPER;
    public static Item GREEN_CONCENTRATED_DYE;
    public static Item DARK_CONCENTRATED_DYE;
    public static Item BAKED_PAPER;
    public static Item LUMEN;
    public static Item MOLD;
    public static Item MOLTEN_GOLD;
    public static Item COIN;
    public static Item FRIED_SLIME;
    public static Item ROPE;
    public static Item LATEX_ROPE;
    public static Item LATEX;
    public static Item TOMATO;
    public static Item TOMATO_SEEDS;
    public static Item TOMATO_SOUP;
    public static Item CUTTER;
    public static Item HONNEY;
    public static Item RADIO_ITEM;
    public static Item WARDEN_STAFF;
    public static Item CABBAGE;
    public static Item CABBAGE_SEEDS;
    public static Item CABBAGE_LEAF;
    public static Item SHAWARMA;
    public static Item WHEAT_DOUGH;
    public static Item FIRE_PLATE_ITEM;
    public static Item COOKIE_JAR_ITEM;
    public static Item OLD_CAMERA_ITEM;
    public static Item OLD_COMPUTER_ITEM;
    public static Item PAPER_STACK_ITEM;
    public static Item BEER_CUP_ITEM;
    public static Item PRISMARINE_IGOT_ITEM;
    public static Item MOB_TRAP_ITEM;
    public static Item TRIM_MUSIC_DISK;
    public static Item CABBAGE_ROLLS;
    public static Item RICE_ITEM;
    public static Item RICE_PANICLE_ITEM;
    public static Item DUET_MUSIC_DISK;

    public static Block RICE_CROP_BLOCK;



    public static Block BEER_CUP_BLOCK;
    public static Block FIRE_PLATE_BLOCK;
    public static Block COOKIE_JAR_BLOCK;
    public static Block PAPER_STACK_BLOCK;
    public static Block OLD_COMPUTER_BLOCK;
    public static Block OLD_CAMERA_BLOCK;
    public static Block POLISHED_CALCITE_BLOCK;


    @Override
    public void onInitialize() {
        LOGGER.info("Initializing LastHope Entities...");

        CONFIG = ModConfig.load();
        SPONSOR_MANAGER = new SponsorManager();

        TOMATO_CROP = TomatoCropBlock.register();
        CABBAGE_CROP = CabbageCropBlock.register();
        RICE_CROP_BLOCK = RiceCropBlock.register();


        RICE_ITEM           = RiceItem.register();
        TOMATO_SEEDS = TomatoSeedsItem.register();
        CABBAGE_SEEDS = CabbageSeedsItem.register();
        RICE_PANICLE_ITEM   = RicePanicleItem.register();


        // Реєстрація айтемів
        RADIO_ITEM = RadioItem.register();
        TOMATO_PROJECTILE = TomatoProjectile.register();
        TOMATO = TomatoItem.register();
        TOMATO_SOUP = TomatoSoupItem.register();
        MOLD = MoldItem.register();
        MOLTEN_GOLD = MoltenGoldItem.register();
        COIN = CoinItem.register();
        FRIED_SLIME = FriedSlimeItem.register();
        HONNEY = HonneyItem.register();
        ROPE = RopeItem.register();
        LATEX_ROPE = LatexRopeItem.register();
        LATEX = LatexItem.register();
        LUMEN = LumenItem.register();
        BAKED_PAPER = BakedPaperItem.register();
        COMPRESSED_PAPER = CompressedPaperItem.register();
        COMPOSITE = CompositeItem.register();
        INSPECT_STICK = InspectStickItem.register();
        CUTTER = CutterItem.register();
        GREEN_CONCENTRATED_DYE = ConcentratedDyeItem.registerGreen();
        DARK_CONCENTRATED_DYE = ConcentratedDyeItem.registerDark();
        WARDEN_STAFF = WardenStaffItem.register();
        CABBAGE = CabbageItem.register();
        CABBAGE_LEAF = CabbageLeafItem.register();
        SHAWARMA = ShawarmaItem.register();
        WHEAT_DOUGH = WheatDoughItem.register();
        FIRE_PLATE_ITEM =  FirePlateItem.register();
        COOKIE_JAR_ITEM = CookieJarItem.register();
        OLD_CAMERA_ITEM = OldCameraItem.register();
        OLD_COMPUTER_ITEM = OldComputerItem.register();
        PAPER_STACK_ITEM = PaperStackItem.register();
        BEER_CUP_ITEM = BeerCupItem.register();
        BOXWITHRADIOITEM = BoxWithRadioItem.register();
//      PRISMARINE_IGOT_ITEM  = PrismarineIngotItem.register();
        DUET_MUSIC_DISK = DuetMusicDiscItem.register();
        CABBAGE_ROLLS       = CabbageRollsItem.register();
//      MUSIC_DISK_PRISMARINE =  PrismarineMusicDiscItem.register();
        TRIM_MUSIC_DISK = TrimMusicDiscItem.register();
        BUTTERFLY_SPAWN = ButterflySpawnItem.register();
        PLANSHET = PlanshetItem.register();


        // Реєстрація блоків
//        CALCITE_SLAB_BLOCK = CalciteSlabBlock.register();
        RADIO_BLOCK        =  RadioBlock.register();
        FIRE_PLATE_BLOCK   =  FirePlateBlock.register();
        COOKIE_JAR_BLOCK   =  CookieJarBlock.register();
        PAPER_STACK_BLOCK  =  PaperStackBlock.register();
        OLD_COMPUTER_BLOCK =  OldComputerBlock.register();
        OLD_CAMERA_BLOCK   =  OldCameraBlock.register();
        BEER_CUP_BLOCK     =  BeerCupBlock.register();

        // Моби
        BUTTERFLY = Butterfly.register();
        PolymerEntityUtils.registerType(BUTTERFLY);
        BiomeModifications.addSpawn(
                BiomeSelectors.foundInOverworld(),
                MobCategory.AMBIENT,
                BUTTERFLY,
                10, 4, 9
        );
//        SULFER_CUBE = SulferCubeEntity.register();
//          DragonflyEntity.register();

//         СПОНСОР
        SPONSOR_MANAGER = new SponsorManager();
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Перевірка закінчення спонсорки + попередження (кожні 60 сек)
            server.execute(() -> {
                new Thread(() -> {
                    while (server.isRunning()) {
                        SPONSOR_MANAGER.checkExpiredAndWarn(server);
                        try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
                    }
                }, "sponsor-check-thread").start();
            });
        });
        SponsorPatches.register();
        SponsorTrimTrail.register();
        SponsorDeathHandler.register();
        DeathAnimManager.register();
        SponsorHatHandler.register();
        SponsorCommand.register();
        GrowthCommand.register();
        TrailManager.register();
        ENDER_POUCH = EnderPouchItem.register();
        MOB_TRAP_ITEM = MobTrapItem.register();


        // Ресурси та текстури
        PolymerResourcePackUtils.addModAssets("lasthope");

        // Видання ролей
        RoleCommandHandler.register();

        // Томатова Клякса
        TomatoSplatManager.register();

        //Трейд з жителями
        FarmerTrades.register();

        // Інтерактивний крафт тіста
        CauldronCrafting.register();
        TrimRemoveCrafting.register();

        // Зміна станів стрім/запис
        MediaCommand.register();

        //Команди для приховування ніків
        ViewNickComads.register();

        // Застосування ролі при заході
        PrefixManager.registerEvents();

        // Система зв'язування
        RopeBindingLogic.init();

        // Показ ніку
        PlayerClickRegistry.register();

        // Інспект паличка
        InspectStick.register();

        // Нові поушени
        CustomPotions.register();

        // реєстрація ресурсу
        TrimRegistry.register();

        // Реєстрація ресурс паку
        registerResourcePack();

        MusicDiscCommand.register();
        FoodLimitCommand.register();
//        JukeboxSoundManager.register();

        // танення снігу
        ServerTickEvents.END_WORLD_TICK.register(new SnowMeltHandler());

        // команди
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            SnowMeltCommand.register(dispatcher);
        });

        CompassHud.register();



        // відстеження розміщення снігу гравцем
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClientSide()) return InteractionResult.PASS;

            if (player.getItemInHand(hand).is(Items.SNOW)) {
                BlockPos placed = hitResult.getBlockPos().relative(hitResult.getDirection());
                if (world.getBlockState(placed).is(Blocks.SNOW)) {
                    PlayerSnowTracker.markPlaced(placed);
                }
            }
            return InteractionResult.PASS;
        });

        // відстеження ламання снігу гравцем
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, entity) -> {
            if (state.is(Blocks.SNOW)) {
                PlayerSnowTracker.remove(pos);
            }
        });

        // Реєстрація Creative таба (видно через /polymer creative)
        LastHopeItemGroup.register();
    }

    private void registerResourcePack() {
        PolymerResourcePackUtils.RESOURCE_PACK_CREATION_EVENT.register(builder -> {
            try {
                // ✅ Читаємо з jar через getResourceAsStream — завжди працює
                try (var stream = getClass().getResourceAsStream("/assets/minecraft/atlases/armor_trims.json")) {
                    if (stream != null) {
                        builder.addData("assets/minecraft/atlases/armor_trims.json", stream.readAllBytes());
                        LOGGER.info("[LastHope] armor_trims.json додано в пак");
                    } else {
                        LOGGER.warn("[LastHope] armor_trims.json НЕ ЗНАЙДЕНО в jar");
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        PolymerResourcePackUtils.RESOURCE_PACK_AFTER_INITIAL_CREATION_EVENT.register(builder -> {
            try {
                // Перезаписуємо старі trim моделі які Polymer генерує в старому форматі
                String[] armorTypes = {"chainmail", "diamond", "golden", "iron", "leather", "netherite", "copper"};
                String[] pieces = {"boots", "chestplate", "helmet", "leggings"};
                String[] trims = {
                        "armadillo_scute", "blaze_rod", "bone", "breeze_rod", "coal",
                        "dragon_breath", "echo_shard", "end_crystal", "ender_pearl",
                        "experience_bottle", "fire_charge", "glow_ink", "glowstone",
                        "gunpowder", "heart_of_the_sea", "honeycomb", "leather",
                        "nautilus", "nether_brick", "nether_star", "netherite_scrap",
                        "phantom_membrane", "prismarine", "prismarine_crystals",
                        "purpur", "rabbit_hide", "slime", "turtle_scute"
                };

                for (String armor : armorTypes) {
                    for (String piece : pieces) {
                        if (armor.equals("copper") && !java.util.Arrays.asList(pieces).contains(piece)) continue;
                        for (String trim : trims) {
                            String path = "assets/minecraft/items/" + armor + "_" + piece + "_" + trim + "_trim.json";
                            String json = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"more_armor_trim:item/" + armor + "_" + piece + "_" + trim + "_trim\"}}";
                            builder.addData(path, json.getBytes());
                        }
                    }
                }

                // turtle_helmet окремо
                for (String trim : trims) {
                    String path = "assets/minecraft/items/turtle_helmet_" + trim + "_trim.json";
                    String json = "{\"model\":{\"type\":\"minecraft:model\",\"model\":\"more_armor_trim:item/turtle_helmet_" + trim + "_trim\"}}";
                    builder.addData(path, json.getBytes());
                }

                LOGGER.info("[LastHope] Trim моделі перезаписані");

                // lasthope assets
                var modContainer = net.fabricmc.loader.api.FabricLoader.getInstance()
                        .getModContainer(MOD_ID).orElse(null);

                if (modContainer != null) {
                    var assetsRoot = modContainer.findPath("assets/lasthope").orElse(null);
                    if (assetsRoot != null) {
                        java.nio.file.Files.walk(assetsRoot)
                                .filter(java.nio.file.Files::isRegularFile)
                                .forEach(file -> {
                                    try {
                                        String relative = "assets/lasthope/" + assetsRoot.relativize(file).toString().replace("\\", "/");
                                        builder.addData(relative, java.nio.file.Files.readAllBytes(file));
                                    } catch (Exception e) {
                                        e.printStackTrace();
                                    }
                                });
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        });

        PolymerResourcePackUtils.markAsRequired();
    }
}