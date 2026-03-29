package name.modid;


import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import eu.pb4.polymer.rsm.api.RegistrySyncUtils;
import name.modid.binding.RopeBindingLogic;
import name.modid.block.*;
import name.modid.craft.CauldronCrafting;
import name.modid.item.*;
import name.modid.sponsor.SponsorCommand;
import name.modid.sponsor.SponsorManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;


public class LastHope implements ModInitializer {

    public static ModConfig CONFIG;
    public static SponsorManager SPONSOR_MANAGER;

    public static EntityType<TomatoProjectile> TOMATO_PROJECTILE;


    public static Block TOMATO_CROP;
    public static Block RADIO_BLOCK;
    public static Block CABBAGE_CROP;

    public static Item BOXWITHRADIOITEM;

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

    public static Block BEER_CUP_BLOCK;
    public static Block FIRE_PLATE_BLOCK;
    public static Block COOKIE_JAR_BLOCK;
    public static Block PAPER_STACK_BLOCK;
    public static Block OLD_COMPUTER_BLOCK;
    public static Block OLD_CAMERA_BLOCK;

    @Override
    public void onInitialize() {

        CONFIG = ModConfig.load();
        SPONSOR_MANAGER = new SponsorManager();

        SponsorCommand.register();
        RoleCommandHandler.register();
        TomatoSplatManager.register();

        // Реєстрація айтемів
        RADIO_ITEM = RadioItem.register();
        TOMATO_CROP = TomatoCropBlock.register();
        TOMATO_PROJECTILE = TomatoProjectile.register();
        TOMATO = TomatoItem.register();
        TOMATO_SEEDS = TomatoSeedsItem.register();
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
        CABBAGE_CROP = CabbageCropBlock.register();
        CABBAGE = CabbageItem.register();
        CABBAGE_SEEDS = CabbageSeedsItem.register();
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
//        PRISMARINE_IGOT_ITEM  = PrismarineIngotItem.register();

          // Реєстрація блоків
          RADIO_BLOCK        =  RadioBlock.register();
          FIRE_PLATE_BLOCK   =  FirePlateBlock.register();
          COOKIE_JAR_BLOCK   =  CookieJarBlock.register();
          PAPER_STACK_BLOCK  =  PaperStackBlock.register();
          OLD_COMPUTER_BLOCK =  OldComputerBlock.register();
          OLD_CAMERA_BLOCK   =  OldCameraBlock.register();
          BEER_CUP_BLOCK     =  BeerCupBlock.register();


        PolymerResourcePackUtils.addModAssets("lasthope");

        // Loot table — томат з трави
        TomatoSeedsItem.registerLoot();
        CabbageSeedsItem.registerLoot();

        // Застосування ролі при заході
        PrefixManager.registerEvents();

        CauldronCrafting.register();

        // Система зв'язування
        RopeBindingLogic.init();

        // Реєстрація ресурс паку
        registerResourcePack();

        // Показ ніку
        PlayerClickRegistry.register();

        // Інспект паличка
        InspectStick.register();

        //Команди для приховування ніків
        ViewNickComads.register();


        BuiltInRegistries.BLOCK.keySet().stream()
                .filter(id -> id.getNamespace().equals("lasthope"))
                .forEach(id -> RegistrySyncUtils.setServerEntry(BuiltInRegistries.BLOCK, id));

        BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> id.getNamespace().equals("lasthope"))
                .forEach(id -> RegistrySyncUtils.setServerEntry(BuiltInRegistries.ITEM, id));

        BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                .filter(id -> id.getNamespace().equals("lasthope"))
                .forEach(id -> RegistrySyncUtils.setServerEntry(BuiltInRegistries.ENTITY_TYPE, id));

    }

    private void registerResourcePack() {
        PolymerResourcePackUtils.RESOURCE_PACK_AFTER_INITIAL_CREATION_EVENT.register(builder -> {
            try {
                Path assetsPath = Path.of("../src/main/resources/assets/lasthope");
                if (Files.exists(assetsPath)) {
                    Files.walk(assetsPath).filter(Files::isRegularFile).forEach(file -> {
                        try {
                            String relative = "assets/lasthope/" + assetsPath.relativize(file).toString().replace("\\", "/");
                            builder.addData(relative, Files.readAllBytes(file));
                        } catch (Exception e) { e.printStackTrace(); }
                    });
                }
                Path fontPath = Path.of("../src/main/resources/assets/minecraft/font/default.json");
                if (Files.exists(fontPath)) {
                    builder.addData("assets/minecraft/font/default.json", Files.readAllBytes(fontPath));
                    System.out.println("[LastHope] default.json додано в пак");
                } else {
                    System.out.println("[LastHope] default.json НЕ ЗНАЙДЕНО: " + fontPath.toAbsolutePath());
                }
            } catch (Exception e) { e.printStackTrace(); }
        });
        PolymerResourcePackUtils.markAsRequired();
    }
}