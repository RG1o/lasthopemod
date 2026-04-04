//package name.modid.entity;
//
//import com.mojang.datafixers.DataFixUtils;
//import com.mojang.datafixers.types.Type;
//import eu.pb4.polymer.core.api.entity.PolymerEntity;
//import eu.pb4.polymer.core.api.entity.PolymerEntityUtils;
//import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityType;
//import net.minecraft.SharedConstants;
//import net.minecraft.core.Registry;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.server.level.ServerLevel;
//import net.minecraft.util.datafix.DataFixers;
//import net.minecraft.util.datafix.fixes.References;
//import net.minecraft.world.InteractionHand;
//import net.minecraft.world.InteractionResult;
//import net.minecraft.world.damagesource.DamageSource;
//import net.minecraft.world.entity.Display;
//import net.minecraft.world.entity.Entity;
//import net.minecraft.world.entity.EntitySpawnReason;
//import net.minecraft.world.entity.EntityType;
//import net.minecraft.world.entity.MobCategory;
//import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
//import net.minecraft.world.entity.ai.attributes.Attributes;
//import net.minecraft.world.entity.monster.Slime;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.item.BlockItem;
//import net.minecraft.world.item.ItemDisplayContext;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import net.minecraft.world.level.Level;
//import net.minecraft.world.level.block.Block;
//import net.minecraft.world.level.block.Blocks;
//import net.minecraft.world.level.block.state.BlockState;
//import net.minecraft.world.level.storage.ValueInput;
//import net.minecraft.world.level.storage.ValueOutput;
//import net.minecraft.world.phys.Vec3;
//import net.minecraft.tags.BlockTags;
//import xyz.nucleoid.packettweaker.PacketContext;
//import org.joml.Vector3f;
//import org.joml.Quaternionf;
//import com.mojang.math.Transformation;
//
//import java.util.Map;
//
//public class SulferCubeEntity extends Slime implements PolymerEntity {
//    public static EntityType<SulferCubeEntity> TYPE;
//
//    private String blockInside = "";
//    private Vec3 prevMovement = Vec3.ZERO;
//
//    // -------------------------
//    // Реєстрація
//    // -------------------------
//
//    public static EntityType<SulferCubeEntity> register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "sulfer_cube");
//
//        @SuppressWarnings("unchecked")
//        Map<String, Type<?>> types = (Map<String, Type<?>>) DataFixers.getDataFixer()
//                .getSchema(DataFixUtils.makeKey(SharedConstants.getCurrentVersion().dataVersion().version()))
//                .findChoiceType(References.ENTITY).types();
//        types.put(id.toString(), types.get(
//                BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.SLIME).toString()));
//
//        TYPE = Registry.register(
//                BuiltInRegistries.ENTITY_TYPE,
//                id,
//                FabricEntityType.Builder.createMob(SulferCubeEntity::new, MobCategory.MONSTER,
//                                x -> x.defaultAttributes(SulferCubeEntity::createAttributes))
//                        .sized(1.02f, 1.02f)
//                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id))
//        );
//
//        PolymerEntityUtils.registerType(TYPE);
//        return TYPE;
//    }
//
//    public static AttributeSupplier.Builder createAttributes() {
//        return Slime.createMobAttributes()
//                .add(Attributes.MAX_HEALTH, 20.0)
//                .add(Attributes.MOVEMENT_SPEED, 0.25)
//                .add(Attributes.ATTACK_DAMAGE, 0.0);
//    }
//
//    public SulferCubeEntity(EntityType<? extends Slime> type, Level level) {
//        super(type, level);
//    }
//
//    // -------------------------
//    // NBT збереження
//    // -------------------------
//
//    @Override
//    protected void addAdditionalSaveData(ValueOutput output) {
//        super.addAdditionalSaveData(output);
//        output.putString("BlockInside", blockInside);
//    }
//
//    @Override
//    protected void readAdditionalSaveData(ValueInput input) {
//        super.readAdditionalSaveData(input);
//        blockInside = input.getStringOr("BlockInside", "");
//        if (!blockInside.isEmpty()) {
//            applyBlockBehavior();
//        }
//    }
//
//    // -------------------------
//    // Геттери
//    // -------------------------
//
//    public boolean hasBlock() { return !blockInside.isEmpty(); }
//
//    // -------------------------
//    // Визначення типу блоку
//    // -------------------------
//
//    private boolean isWoodBlock(BlockState state, Block block) {
//        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS);
//    }
//
//    private boolean isIceBlock(BlockState state, Block block) {
//        return state.is(BlockTags.ICE) || block == Blocks.ICE || block == Blocks.PACKED_ICE || block == Blocks.BLUE_ICE;
//    }
//
//    private boolean isHeavyBlock(BlockState state, Block block) {
//        return state.is(BlockTags.NEEDS_DIAMOND_TOOL)
//                || block == Blocks.IRON_BLOCK
//                || block == Blocks.GOLD_BLOCK
//                || block == Blocks.NETHERITE_BLOCK
//                || block == Blocks.OBSIDIAN;
//    }
//
//    private boolean isWoolBlock(BlockState state) {
//        return state.is(BlockTags.WOOL);
//    }
//
//    // -------------------------
//    // Застосувати поведінку при вставці блоку
//    // -------------------------
//
//    private void applyBlockBehavior() {
//        // З блоком — зупиняємо власний AI, куб стає "м'ячем"
//        setNoAi(true);
//        setNoGravity(false);
//    }
//
//    private void resetBehavior() {
//        // Без блоку — відновлюємо нормальну поведінку
//        setNoAi(false);
//        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.25);
//        setNoGravity(false);
//    }
//
//    // -------------------------
//    // ItemDisplay — блок виглядає як поставлений в світі
//    // -------------------------
//
//    private void updateBlockDisplay() {
//        if (level().isClientSide() || !(level() instanceof ServerLevel serverLevel)) return;
//
//        // Видаляємо старий display
//        serverLevel.getEntities(EntityType.ITEM_DISPLAY,
//                        getBoundingBox().inflate(2.0),
//                        e -> e.getTags().contains("scube_" + getId()))
//                .forEach(Entity::discard);
//
//        if (blockInside.isEmpty()) return;
//
//        Block block = BuiltInRegistries.BLOCK.getValue(ResourceLocation.parse(blockInside));
//        if (block == Blocks.AIR) return;
//
//        Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, serverLevel);
//        display.setItemStack(new ItemStack(block));
//        // GROUND — блок виглядає як поставлений, не як предмет
//        display.setItemTransform(ItemDisplayContext.GROUND);
//        display.setTransformation(new Transformation(
//                new Vector3f(0, 0, 0),
//                new Quaternionf(),
//                new Vector3f(0.85f, 0.85f, 0.85f),
//                new Quaternionf()
//        ));
//        display.addTag("scube_" + getId());
//        display.setPos(getX(), getY() + getBbHeight() * 0.5 - 0.425, getZ());
//        serverLevel.addFreshEntity(display);
//    }
//
//    // -------------------------
//    // Взаємодія гравця
//    // -------------------------
//
//    @Override
//    public InteractionResult mobInteract(Player player, InteractionHand hand) {
//        ItemStack stack = player.getItemInHand(hand);
//
//        // Ножиці — витягти блок
//        if (stack.is(Items.SHEARS) && !blockInside.isEmpty()) {
//            if (!level().isClientSide()) {
//                Block block = BuiltInRegistries.BLOCK.getValue(ResourceLocation.parse(blockInside));
//                if (block != Blocks.AIR) {
//                    ItemStack drop = new ItemStack(block);
//                    if (!player.getInventory().add(drop)) {
//                        player.drop(drop, false);
//                    }
//                }
//                blockInside = "";
//                updateBlockDisplay();
//                resetBehavior();
//            }
//            return InteractionResult.SUCCESS;
//        }
//
//        // Блок у руці — вставити (тільки якщо порожній)
//        if (stack.getItem() instanceof BlockItem blockItem && blockInside.isEmpty()) {
//            if (!level().isClientSide()) {
//                blockInside = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()).toString();
//                updateBlockDisplay();
//                applyBlockBehavior();
//                if (!player.isCreative()) stack.shrink(1);
//            }
//            return InteractionResult.SUCCESS;
//        }
//
//        return super.mobInteract(player, hand);
//    }
//
//    // -------------------------
//    // Tick — фізика куба
//    // -------------------------
//
//    @Override
//    public void tick() {
//        prevMovement = getDeltaMovement();
//        super.tick();
//
//        if (level().isClientSide() || blockInside.isEmpty()) return;
//
//        // Рухаємо ItemDisplay разом з кубом
//        if (level() instanceof ServerLevel serverLevel) {
//            serverLevel.getEntities(EntityType.ITEM_DISPLAY,
//                            getBoundingBox().inflate(2.0),
//                            e -> e.getTags().contains("scube_" + getId()))
//                    .forEach(e -> e.setPos(getX(), getY() + getBbHeight() * 0.5 - 0.425, getZ()));
//        }
//
//        Block block = BuiltInRegistries.BLOCK.getValue(ResourceLocation.parse(blockInside));
//        BlockState state = block.defaultBlockState();
//        Vec3 motion = getDeltaMovement();
//
//        if (isIceBlock(state, block)) {
//            // Лід — ковзання, майже без тертя
//            setDeltaMovement(motion.x * 1.04, motion.y, motion.z * 1.04);
//
//        } else if (isWoodBlock(state, block)) {
//            // Дерево — відскакує від підлоги і стін
//            handleBounce();
//
//        } else if (isHeavyBlock(state, block)) {
//            // Важкий — падає швидше, гасить горизонтальний рух
//            if (motion.y < 0) setDeltaMovement(motion.x * 0.8, motion.y * 1.3, motion.z * 0.8);
//
//        } else if (isWoolBlock(state)) {
//            // Вовна — повільне падіння
//            if (motion.y < 0) setDeltaMovement(motion.x, Math.max(motion.y, -0.04), motion.z);
//
//        } else if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)) {
//            // Листя/квіти — ширяє, гасить вертикаль
//            setDeltaMovement(motion.multiply(1.0, 0.3, 1.0));
//        }
//    }
//
//    // -------------------------
//    // Відскакування від стін і підлоги (дерево)
//    // -------------------------
//
//    private void handleBounce() {
//        Vec3 current = getDeltaMovement();
//
//        boolean hitX = Math.abs(prevMovement.x) > 0.01 && Math.abs(current.x) < 0.001;
//        boolean hitZ = Math.abs(prevMovement.z) > 0.01 && Math.abs(current.z) < 0.001;
//        boolean hitFloor = prevMovement.y < -0.15 && onGround();
//
//        if (hitX || hitZ || hitFloor) {
//            double newX = hitX ? -prevMovement.x * 1.6 : current.x;
//            double newY = hitFloor ? Math.abs(prevMovement.y) * 1.4 : current.y;
//            double newZ = hitZ ? -prevMovement.z * 1.6 : current.z;
//            setDeltaMovement(newX, newY, newZ);
//        }
//    }
//
//    // -------------------------
//    // Урон та нокбек
//    // -------------------------
//
//    // Метод hurt() є final в Entity, тому ми не можемо його override.
//    // Замість цього, імунітет реалізуємо через causeFallDamage та перевірку в tick()
//
//    // Атака гравця з блоком — нокбек залежно від сили удару
//    // Викликається через окремий обробник події (FabricAPI), або можна зробити через взаємодію
//    public void applyKnockbackFromAttack(Player attacker, float attackDamage) {
//        if (!hasBlock()) return;
//
//        Block block = BuiltInRegistries.BLOCK.getValue(ResourceLocation.parse(blockInside));
//        BlockState state = block.defaultBlockState();
//
//        // Напрям від гравця до куба
//        Vec3 dir = position().subtract(attacker.position()).normalize();
//
//        // Базова сила нокбеку залежить від damage зброї
//        double power = 0.4 + attackDamage * 0.08;
//
//        double vx = dir.x * power;
//        double vz = dir.z * power;
//        double vy = 0.3 + attackDamage * 0.03;
//
//        // Модифікатори залежно від блоку
//        if (isWoodBlock(state, block)) {
//            // Дерево — дуже далеко летить
//            vx *= 2.5; vz *= 2.5; vy *= 1.8;
//
//        } else if (isIceBlock(state, block)) {
//            // Лід — летить далеко горизонтально, майже не підлітає
//            vx *= 2.0; vz *= 2.0; vy *= 0.3;
//
//        } else if (isHeavyBlock(state, block)) {
//            // Важкий — майже не рухається
//            vx *= 0.2; vz *= 0.2; vy *= 0.1;
//
//        } else if (isWoolBlock(state)) {
//            // Вовна — помірний нокбек, м'яко
//            vx *= 1.2; vz *= 1.2; vy *= 1.5;
//
//        } else if (state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS)) {
//            // Листя — летить вгору
//            vx *= 1.5; vz *= 1.5; vy *= 2.5;
//
//        } else if (state.is(BlockTags.STONE_ORE_REPLACEABLES) || block == Blocks.STONE) {
//            // Камінь — середній нокбек, швидко зупиняється
//            vx *= 1.0; vz *= 1.0; vy *= 0.8;
//        }
//
//        setDeltaMovement(vx, vy, vz);
//    }
//
//    // -------------------------
//    // Урон від падіння
//    // -------------------------
//
//    @Override
//    public boolean causeFallDamage(double fallDistance, float multiplier, DamageSource source) {
//        // З блоком — повний імунітет до падіння
//        if (hasBlock()) return false;
//        // Без блоку — звичайна логіка слайма
//        return super.causeFallDamage(fallDistance, multiplier, source);
//    }
//
//    // -------------------------
//    // Не атакує гравця
//    // -------------------------
//
//    public boolean doHurtTarget(ServerLevel level, Entity target) {
//        return false;
//    }
//    // -------------------------
//    // При смерті — спавнимо маленьких SulferCube
//    // -------------------------
//
//    protected void spawnNewSlime(int count) {
//        if (!(level() instanceof ServerLevel serverLevel)) return;
//        if (getSize() <= 1) return; // маленькі не діляться
//
//        for (int i = 0; i < count; i++) {
//            SulferCubeEntity small = TYPE.create(serverLevel, EntitySpawnReason.MOB_SUMMONED);
//            if (small == null) continue;
//            small.setSize(getSize() / 2, true);
//            small.setPos(
//                    getX() + (random.nextDouble() - 0.5) * getSize(),
//                    getY() + 0.5,
//                    getZ() + (random.nextDouble() - 0.5) * getSize()
//            );
//            small.setYRot(random.nextFloat() * 360.0f);
//            serverLevel.addFreshEntity(small);
//        }
//    }
//
//
//
//    // -------------------------
//    // Видалення — прибираємо ItemDisplay
//    // -------------------------
//
//    @Override
//    public void remove(Entity.RemovalReason reason) {
//        if (level() instanceof ServerLevel serverLevel) {
//            serverLevel.getEntities(EntityType.ITEM_DISPLAY,
//                            getBoundingBox().inflate(2.0),
//                            e -> e.getTags().contains("scube_" + getId()))
//                    .forEach(Entity::discard);
//        }
//        super.remove(reason);
//    }
//
//    // -------------------------
//    // Polymer — клієнт бачить звичайного слайма
//    // -------------------------
//
//    @Override
//    public EntityType<?> getPolymerEntityType(PacketContext context) {
//        return EntityType.SLIME;
//    }
//}
