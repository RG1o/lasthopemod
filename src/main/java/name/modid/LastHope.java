package name.modid;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
import eu.pb4.polymer.resourcepack.api.PolymerResourcePackUtils;
import name.modid.item.*;
import name.modid.binding.RopeBindingLogic;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.nio.file.Files;
import java.nio.file.Path;

public class LastHope implements ModInitializer {

    public static ModConfig CONFIG;
    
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
    public static Item TOMATO; // Додано Томат
    public static Item TOMATO_SEEDS;
    public static Item TOMATO_SOUP;
    public static Item CUTTER; // Каттер
    public static Item HONNEY; // Благородний мед
    public static Block TOMATO_CROP;
    public static EntityType<TomatoProjectile> TOMATO_PROJECTILE;


    @Override
    public void onInitialize() {


        CONFIG = ModConfig.load(); // ← СПОЧАТКУ завантажуємо конфіг

        RoleCommandHandler.register();

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> { // ← потім реєструємо
            if (entity instanceof ServerPlayer player) {
                String uuid = player.getUUID().toString();
                String role = LastHope.CONFIG.playerRoles.getOrDefault(uuid, "player");
                PrefixManager.applyRole(player, role);
            }
        });

        PolymerResourcePackUtils.addModAssets("lasthope");

        // 2. Реєстрація блоку (використовуємо ваш існуючий код)
        ResourceLocation cropLocation = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_crop");
        ResourceKey<Block> cropKey = ResourceKey.create(BuiltInRegistries.BLOCK.key(), cropLocation);

        TOMATO_CROP = Registry.register(
                BuiltInRegistries.BLOCK,
                cropKey,
                new TomatoCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS).noOcclusion().setId(cropKey))
        );

        for (int age = 0; age <= 3; age++) {
            // Створюємо опис моделі
            PolymerBlockModel tomatoModel = PolymerBlockModel.of(
                    ResourceLocation.fromNamespaceAndPath("lasthope", "block/tomato_age" + age)
            );

            // ЗАПИТУЄМО віртуальний стан у Polymer.ґ
            // Метод повертає спеціальний стан буряка, який зарезервовано ТІЛЬКИ для нашої моделі.
            BlockState clientState = PolymerBlockResourceUtils.requestBlock(BlockModelType.PLANT_BLOCK, tomatoModel);

            // Передаємо цей стан у наш блок
            ((TomatoCropBlock) TOMATO_CROP).setClientState(age, clientState);
            System.out.println("Age " + age + " -> clientState: " + clientState);

        }


        ResourceLocation projectileId = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_projectile");
        TOMATO_PROJECTILE = Registry.register(
                BuiltInRegistries.ENTITY_TYPE,
                projectileId,
                EntityType.Builder.<TomatoProjectile>of(
                                (type, level) -> new TomatoProjectile(type, level), MobCategory.MISC)
                        .sized(0.25F, 0.25F)
                        .build(ResourceKey.create(BuiltInRegistries.ENTITY_TYPE.key(), projectileId))
        );
        PolymerEntityUtils.registerType(TOMATO_PROJECTILE);


        // Усередині методу onInitialize()
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            // Перевіряємо, чи це ванільна таблиця трави
            if (source.isBuiltin() && (key.location().getPath().equals("blocks/grass") ||
                    key.location().getPath().equals("blocks/tall_grass"))) {

                LootPool.Builder poolBuilder = LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))// Кількість спроб
                        .add(LootItem.lootTableItem(TOMATO_SEEDS)) // Додаємо предмет
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.1f, 1.0f))); // Шанс/кількість

                tableBuilder.withPool(poolBuilder); // В нових версіях .withPool замість .pool
            }
        });


        // --- НАСІННЯ ТОМАТА ---
        ResourceLocation seedsId = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_seeds");
        ResourceKey<Item> seedsKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), seedsId);
        TOMATO_SEEDS = Registry.register(BuiltInRegistries.ITEM, seedsKey,
                new TomatoSeedsItem(new Item.Properties().setId(seedsKey).stacksTo(64))
        );

// --- ТОМАТНИЙ СУП ---
        ResourceLocation soupId = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_soup");
        ResourceKey<Item> soupKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), soupId);
        TOMATO_SOUP = Registry.register(BuiltInRegistries.ITEM, soupKey,
                new TomatoSoupItem(new Item.Properties().setId(soupKey).stacksTo(1)) // Супи зазвичай по 1
        );

        // 1. Формочка
        ResourceLocation moldId = ResourceLocation.fromNamespaceAndPath("lasthope", "mold");
        ResourceKey<Item> moldKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), moldId);
        MOLD = Registry.register(BuiltInRegistries.ITEM, moldKey,
                new MoldItem(new Item.Properties().setId(moldKey).stacksTo(64))
        );

        // 2. Розжарене золото
        ResourceLocation moltenId = ResourceLocation.fromNamespaceAndPath("lasthope", "molten_gold");
        ResourceKey<Item> moltenKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), moltenId);
        MOLTEN_GOLD = Registry.register(BuiltInRegistries.ITEM, moltenKey,
                new MoltenGoldItem(new Item.Properties().setId(moltenKey).stacksTo(64))
        );

        // 3. Шаг (Coin)
        ResourceLocation coinId = ResourceLocation.fromNamespaceAndPath("lasthope", "coin");
        ResourceKey<Item> coinKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), coinId);
        COIN = Registry.register(BuiltInRegistries.ITEM, coinKey,
                new CutterItem(new Item.Properties().setId(coinKey).stacksTo(64))
        );

        // FRIED_SLIME
        ResourceLocation friedSlimeId = ResourceLocation.fromNamespaceAndPath("lasthope", "fried_slime");
        ResourceKey<Item> friedSlimeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), friedSlimeId);
        FRIED_SLIME = Registry.register(BuiltInRegistries.ITEM, friedSlimeKey,
                new FriedSlimeItem(new Item.Properties().setId(friedSlimeKey).stacksTo(64))
        );

        // Honney
        ResourceLocation honneyId = ResourceLocation.fromNamespaceAndPath("lasthope", "honney");
        ResourceKey<Item> honneyKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), honneyId);
        HONNEY = Registry.register(BuiltInRegistries.ITEM, honneyKey,
                new HonneyItem(new Item.Properties().setId(honneyKey).stacksTo(1))
        );

        // ROPE
        ResourceLocation ropeId = ResourceLocation.fromNamespaceAndPath("lasthope", "rope");
        ResourceKey<Item> ropeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), ropeId);
        ROPE = Registry.register(BuiltInRegistries.ITEM, ropeKey,
                new RopeItem(new Item.Properties().setId(ropeKey).stacksTo(1).durability(5))
        );

        // LATEX_ROPE
        ResourceLocation latexRopeId = ResourceLocation.fromNamespaceAndPath("lasthope", "latex_rope");
        ResourceKey<Item> latexRopeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), latexRopeId);
        LATEX_ROPE = Registry.register(BuiltInRegistries.ITEM, latexRopeKey,
                new LatexRopeItem(new Item.Properties().setId(latexRopeKey).stacksTo(1))
        );

        // LATEX
        ResourceLocation latexId = ResourceLocation.fromNamespaceAndPath("lasthope", "latex");
        ResourceKey<Item> latexKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), latexId);
        LATEX = Registry.register(BuiltInRegistries.ITEM, latexKey,
                new LatexItem(new Item.Properties().setId(latexKey).stacksTo(64))
        );

        // --- ТОМАТ ---
        ResourceLocation tomatoId = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato");
        ResourceKey<Item> tomatoKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), tomatoId);
        TOMATO = Registry.register(BuiltInRegistries.ITEM, tomatoKey,
                new TomatoItem(new Item.Properties().setId(tomatoKey).stacksTo(64))
        );

        // Люмен
        ResourceLocation lumenId = ResourceLocation.fromNamespaceAndPath("lasthope", "lumen");
        ResourceKey<Item> lumenKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), lumenId);
        LUMEN = Registry.register(BuiltInRegistries.ITEM, lumenKey,
                new LumenItem(new Item.Properties().setId(lumenKey).stacksTo(64))
        );

        // Запечений папір
        ResourceLocation bakedKeyId = ResourceLocation.fromNamespaceAndPath("lasthope", "baked_paper");
        ResourceKey<Item> bakedKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), bakedKeyId);
        BAKED_PAPER = Registry.register(BuiltInRegistries.ITEM, bakedKey,
                new BakedPaperItem(new Item.Properties().setId(bakedKey))
        );

        // Барвники
        registerDyes();

        // Стиснений папір
        ResourceLocation paperId = ResourceLocation.fromNamespaceAndPath("lasthope", "compressed_paper");
        ResourceKey<Item> paperKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), paperId);
        COMPRESSED_PAPER = Registry.register(BuiltInRegistries.ITEM, paperKey,
                new CompressedPaperItem(new Item.Properties().setId(paperKey))
        );

        // Композит
        ResourceLocation compositeId = ResourceLocation.fromNamespaceAndPath("lasthope", "composite");
        ResourceKey<Item> compositeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), compositeId);
        COMPOSITE = Registry.register(BuiltInRegistries.ITEM, compositeKey,
                new CompositeItem(new Item.Properties().setId(compositeKey))
        );

        // 4. Реєстрація Inspect Stick
        ResourceLocation stickId = ResourceLocation.fromNamespaceAndPath("lasthope", "inspect_stick");
        ResourceKey<Item> stickKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), stickId);

        INSPECT_STICK = Registry.register(
                BuiltInRegistries.ITEM,
                stickKey,
                new InspectStickItem(new Item.Properties().setId(stickKey).stacksTo(1))
        );

        // 5. Реєстрація Cutter (ножиці для розрізування мотузки)
        ResourceLocation cutterId = ResourceLocation.fromNamespaceAndPath("lasthope", "cutter");
        ResourceKey<Item> cutterKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), cutterId);
        CUTTER = Registry.register(
                BuiltInRegistries.ITEM,
                cutterKey,
                new CutterItem(new Item.Properties().setId(cutterKey).stacksTo(1))
        );

        // Логіка палички
        InspectStick.register();

        // Ініціалізуємо систему зв'язування
        RopeBindingLogic.init();

        registerResourcePack();
        ;
        System.out.println("LastHope мод завантажено успішно!");
    }

    private void registerDyes() {
        ResourceLocation dyeId = ResourceLocation.fromNamespaceAndPath("lasthope", "green_concentrated_dye");
        ResourceKey<Item> dyeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), dyeId);
        GREEN_CONCENTRATED_DYE = Registry.register(BuiltInRegistries.ITEM, dyeKey,
                new ConcentratedDyeItem(new Item.Properties().setId(dyeKey).stacksTo(1), 8191000)
        );

        ResourceLocation darkDyeId = ResourceLocation.fromNamespaceAndPath("lasthope", "dark_concentrated_dye");
        ResourceKey<Item> darkDyeKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), darkDyeId);
        DARK_CONCENTRATED_DYE = Registry.register(BuiltInRegistries.ITEM, darkDyeKey,
                new ConcentratedDyeItem(new Item.Properties().setId(darkDyeKey).stacksTo(1), 3043876)
        );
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


                // ОСЬ ТУТ — всередині лямбди
                String[][] saplingData = {
                        {"oak_sapling",    "tomato_age0"},
                        {"birch_sapling",  "tomato_age1"},
                        {"spruce_sapling", "tomato_age2"},
                        {"jungle_sapling", "tomato_age3"}
                };

                for (String[] entry : saplingData) {
                    String json = String.format("""
                        {
                          "variants": {
                            "stage=0": { "model": "minecraft:block/%s" },
                            "stage=1": { "model": "lasthope:block/%s" }
                          }
                        }
                        """, entry[0], entry[1]);

                    builder.addData(
                            "assets/minecraft/blockstates/" + entry[0] + ".json",
                            json.getBytes()
                    );
                }

            } catch (Exception e) { e.printStackTrace(); }
        });
        PolymerResourcePackUtils.markAsRequired();
    }
}
