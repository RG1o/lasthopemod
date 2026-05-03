package name.modid.trade;

import name.modid.LastHope;
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import org.jetbrains.annotations.Nullable;

public class FarmerTrades {

    public static void register() {
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.FARMER, 1, factories -> {
            factories.add(new LumenTrade(LastHope.TOMATO_SEEDS,  1, 3));
            factories.add(new LumenTrade(LastHope.CABBAGE_SEEDS, 1, 3));
            factories.add(new LumenTrade(LastHope.RICE_ITEM,     1, 3));
        });
    }

    // кастомний трейд: lumenCost люменів → resultCount результату
    private record LumenTrade(
            net.minecraft.world.level.ItemLike result,
            int resultCount,
            int lumenCost
    ) implements VillagerTrades.ItemListing {

        @Nullable
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            return new MerchantOffer(
                    new ItemCost(LastHope.LUMEN, lumenCost),   // ціна (люмени)
                    new ItemStack(result, resultCount),         // результат
                    12,                                         // maxUses
                    5,                                          // villagerXp
                    0.05f                                       // priceMultiplier
            );
        }
    }
}