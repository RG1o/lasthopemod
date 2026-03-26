package name.modid;

import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import name.modid.binding.RopeBindingLogic;
import name.modid.block.CabbageCropBlock;
import name.modid.block.RadioBlock;
import name.modid.block.TomatoCropBlock;
import name.modid.item.*;
import name.modid.sponsor.SponsorCommand;
import name.modid.sponsor.SponsorManager;
import net.fabricmc.api.ModInitializer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.nio.file.Files;
import java.nio.file.Path;

public class LastHope implements ModInitializer {

    public static ModConfig CONFIG;
    public static SponsorManager SPONSOR_MANAGER;

    public static EntityType<TomatoProjectile> TOMATO_PROJECTILE;


    public static Block TOMATO_CROP;
    public static Block RADIO_BLOCK;
    public static Block CABBAGE_CROP;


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
    public static Item MICEROPHONE;

    @Override
    public void onInitialize() {
        CONFIG = ModConfig.load();
        SPONSOR_MANAGER = new SponsorManager();

        SponsorCommand.register();
        RoleCommandHandler.register();

        // Реєстрація айтемів
        RADIO_BLOCK = RadioBlock.register();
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
        MICEROPHONE = MicrophoneItem.register();


        PolymerResourcePackUtils.addModAssets("lasthope");

        // Loot table — томат з трави
        TomatoSeedsItem.registerLoot();

        // Застосування ролі при заході
        PrefixManager.registerEvents();


        // Система зв'язування
        RopeBindingLogic.init();

        // Реєстрація ресурс паку
        registerResourcePack();

        // Показ ніку
        PlayerClickRegistry.register();

        // Інспект паличка
        InspectStick.register();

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