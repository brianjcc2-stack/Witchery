package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Occult Merchant NPC opening the native Merchant Trading UI with 4 specialized archetypes:
 * 0 = Nocturnal Peddler (Knockturn Alley rare biome herbs, cauldron reagents, wand cores for Witch Coins)
 * 1 = Village Apothecary & Bookkeeper (buys witch brews/herbs for Emeralds, sells bottles, candles, books, seeds)
 * 2 = Goblin Moneychanger & Koboldite Foreman (daily capped Emerald -> Witch Coin exchange + Koboldite mining/trades)
 * 3 = Shadow Smuggler (Night black-market & Imp Nether supplies)
 */
public class OccultMerchantEntity extends PathfinderMob implements Npc, Merchant {
    public static final int ROLE_NOCTURNAL_PEDDLER = 0;
    public static final int ROLE_VILLAGE_APOTHECARY = 1;
    public static final int ROLE_GOBLIN_TRADER = 2;
    public static final int ROLE_SHADOW_SMUGGLER = 3;

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(OccultMerchantEntity.class, EntityDataSerializers.INT);

    @Nullable
    private Player tradingPlayer;
    @Nullable
    private MerchantOffers offers;
    private int kobolditeWorkTimer = 0;
    private boolean fedStewContract = false;

    public OccultMerchantEntity(EntityType<? extends OccultMerchantEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ROLE, ROLE_NOCTURNAL_PEDDLER);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.65D));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    public int getMerchantRole() {
        return this.entityData.get(DATA_ROLE);
    }

    public void setMerchantRole(int role) {
        this.entityData.set(DATA_ROLE, Math.max(0, Math.min(3, role)));
        this.offers = null;
    }

    @Override
    public Component getName() {
        if (this.hasCustomName()) return super.getName();
        return switch (getMerchantRole()) {
            case ROLE_VILLAGE_APOTHECARY -> Component.translatable("entity.witchery_expansion.merchant.apothecary");
            case ROLE_GOBLIN_TRADER -> Component.translatable("entity.witchery_expansion.merchant.goblin");
            case ROLE_SHADOW_SMUGGLER -> Component.translatable("entity.witchery_expansion.merchant.smuggler");
            default -> Component.translatable("entity.witchery_expansion.merchant.peddler");
        };
    }

    @Override
    public void tick() {
        super.tick();
        // Goblin Koboldite Foreman passive mining into adjacent Apothecary Jar when fed Mushroom Stew!
        if (!level().isClientSide && getMerchantRole() == ROLE_GOBLIN_TRADER && fedStewContract) {
            kobolditeWorkTimer++;
            if (kobolditeWorkTimer >= 1200) { // Every 60s produces Koboldite Dust
                kobolditeWorkTimer = 0;
                depositKobolditeNearby();
            }
        }
    }

    private void depositKobolditeNearby() {
        BlockPos center = this.blockPosition();
        for (BlockPos bp : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 1, 3))) {
            if (level().getBlockEntity(bp) instanceof ApothecaryBlockEntity jar) {
                ItemStack dust = WitcheryCompat.createResolvedStack(1, Items.GLOWSTONE_DUST, "witchery:koboldite_dust");
                for (int slot = 0; slot < jar.getContainerSize(); slot++) {
                    ItemStack cur = jar.getItem(slot);
                    if (cur.isEmpty()) {
                        jar.setItem(slot, dust);
                        return;
                    } else if (ItemStack.isSameItemSameTags(cur, dust) && cur.getCount() < cur.getMaxStackSize()) {
                        cur.grow(1);
                        jar.setChanged();
                        return;
                    }
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        // Feeding Mushroom Stew to Goblin Trader activates passive Koboldite mining contract!
        if (getMerchantRole() == ROLE_GOBLIN_TRADER && held.is(Items.MUSHROOM_STEW)) {
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                    player.addItem(new ItemStack(Items.BOWL));
                }
                this.fedStewContract = true;
                this.playSound(SoundEvents.VILLAGER_YES, 1.0f, 1.4f);
                player.displayClientMessage(Component.literal("⛏ El Capataz Hobgoblin acepta el estofado y depositará Polvo de Koboldita en un Tarro del Boticario cercano.")
                        .withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (this.isAlive() && this.tradingPlayer == null && !player.isShiftKeyDown()) {
            if (!this.level().isClientSide && player instanceof ServerPlayer sp) {
                // Refresh Goblin Moneychanger daily cap before opening UI
                if (getMerchantRole() == ROLE_GOBLIN_TRADER) {
                    long today = level().getDayTime() / 24000L;
                    MagicDataProvider.get(sp).ifPresent(d -> {
                        if (d.getLastGoblinExchangeDay() != today) {
                            d.setLastGoblinExchangeDay(today);
                            d.setDailyGoblinExchanges(0);
                        }
                    });
                    this.offers = null; // Rebuild offers with remaining daily cap
                }
                MerchantOffers list = this.getOffersForPlayer(sp);
                if (!list.isEmpty()) {
                    this.setTradingPlayer(sp);
                    this.openTradingScreen(sp, this.getDisplayName(), 1);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private MerchantOffers getOffersForPlayer(@Nullable ServerPlayer sp) {
        if (this.offers == null) {
            this.offers = new MerchantOffers();
            populateOffers(this.offers, sp);
        }
        return this.offers;
    }

    private void populateOffers(MerchantOffers list, @Nullable ServerPlayer sp) {
        ItemStack lunar = new ItemStack(ModItems.LUNAR_OBOL.get());
        ItemStack silver = new ItemStack(ModItems.SILVER_WITCH_COIN.get());
        ItemStack crown = new ItemStack(ModItems.BLOOD_CROWN_COIN.get());

        switch (getMerchantRole()) {
            case ROLE_VILLAGE_APOTHECARY -> {
                // Earn Emeralds easily as a witch by selling herbs, crops, brews, and candles!
                list.add(new MerchantOffer(new ItemStack(ModBlocks.MOON_ROSE.get(), 2), new ItemStack(Items.EMERALD, 4), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(ModBlocks.SUN_ROSE.get(), 2), new ItemStack(Items.EMERALD, 4), 32, 2, 0.02f));
                list.add(new MerchantOffer(WitcheryCompat.createResolvedStack(6, Items.WHEAT, "witchery:belladonna_flower"), new ItemStack(Items.EMERALD, 3), 32, 2, 0.02f));
                list.add(new MerchantOffer(WitcheryCompat.createResolvedStack(6, Items.BEETROOT, "witchery:mandrake_root"), new ItemStack(Items.EMERALD, 3), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(ModItems.CUSTOM_BREW_FLASK.get(), 1), new ItemStack(Items.EMERALD, 5), 24, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(ModBlocks.RITUAL_CANDLE.get(), 3), new ItemStack(Items.EMERALD, 3), 32, 2, 0.02f));
                // Buy mundane & base Witchery starter supplies directly with Emeralds
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.GLASS_BOTTLE, 12), 48, 1, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 1), new ItemStack(Items.CLAY_BALL, 16), 48, 1, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(6, Items.BONE_MEAL, "witchery:mutandis"), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(8, Items.CHARCOAL, "witchery:wood_ash", "witchery:woodash"), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(4, Items.WHEAT_SEEDS, "witchery:seedsbelladonna"), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(4, Items.BEETROOT_SEEDS, "witchery:seedsmandrake"), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(4, Items.MELON_SEEDS, "witchery:seedsartichoke"), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.BOOK, 4), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), new ItemStack(ModItems.OWL_ORDER_SCROLL.get(), 3), 32, 3, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), WitcheryCompat.createResolvedStack(1, Items.SHEARS, "witchery:boline"), 12, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 5), new ItemStack(ModItems.ARCANE_GRIMOIRE.get(), 1), 8, 8, 0.02f));
            }
            case ROLE_GOBLIN_TRADER -> {
                // Uncapped, generous Roleplay Mineral & Currency Exchange (Emeralds <-> Diamonds, Iron, Gold, Redstone, Lapis, Witch Coins!)
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), new ItemStack(Items.DIAMOND, 1), 64, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.EMERALD, 4), 64, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.IRON_INGOT, 8), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.GOLD_INGOT, 6), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.COPPER_INGOT, 12), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.REDSTONE, 16), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.LAPIS_LAZULI, 12), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.QUARTZ, 10), 64, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), silver.copyWithCount(1), 64, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.GOLD_INGOT, 4), silver.copyWithCount(1), 64, 4, 0.02f));
                list.add(new MerchantOffer(silver.copyWithCount(1), new ItemStack(Items.EMERALD, 3), 64, 3, 0.02f));
                // Koboldite & crystals without tedious RNG!
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(3, Items.GLOWSTONE_DUST, "witchery:koboldite_dust"), 32, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 6), WitcheryCompat.createResolvedStack(1, Items.GOLD_INGOT, "witchery:koboldite_ingot"), 24, 8, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.CALCITE, 12), 32, 2, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.AMETHYST_SHARD, 8), 32, 2, 0.02f));
            }
            case ROLE_SHADOW_SMUGGLER -> {
                // Imp Nether, End & Distilled Fume supplies (accepts Emeralds OR Witch Coins!)
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.ENDER_PEARL, 4), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), new ItemStack(Items.BLAZE_ROD, 4), 32, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), new ItemStack(Items.GHAST_TEAR, 2), 32, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.NETHER_WART, 10), 32, 3, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), new ItemStack(Items.MAGMA_CREAM, 6), 32, 3, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 12), new ItemStack(Items.NETHERITE_SCRAP, 1), 16, 10, 0.02f));
                list.add(new MerchantOffer(silver.copyWithCount(1), new ItemStack(ModBlocks.SKULL_CANDLE.get(), 2), 16, 6, 0.05f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), WitcheryCompat.createResolvedStack(4, Items.GLASS_BOTTLE, "witchery:taglockkit"), 24, 6, 0.02f));
                list.add(new MerchantOffer(crown.copyWithCount(1), new ItemStack(Items.TOTEM_OF_UNDYING, 1), 4, 15, 0.05f));
            }
            default -> {
                // Nocturnal Peddler (Knockturn Alley rare biome flora, distilled Witchery fumes, cauldron parts & wand cores for Emeralds or Obols)
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(4, Items.VINE, "witchery:spanishmoss"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 2), WitcheryCompat.createResolvedStack(4, Items.VINE, "witchery:embermoss"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(3, Items.GLASS_BOTTLE, "witchery:whiff_of_magic", "witchery:whiffofmagic"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), WitcheryCompat.createResolvedStack(2, Items.GLASS_BOTTLE, "witchery:breath_of_the_goddess", "witchery:breathofthegoddess"), 32, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), WitcheryCompat.createResolvedStack(2, Items.GLASS_BOTTLE, "witchery:exhale_of_the_horned_one", "witchery:exhaleofthehornedone"), 32, 5, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 5), WitcheryCompat.createResolvedStack(2, Items.GLASS_BOTTLE, "witchery:odour_of_purity", "witchery:tear_of_the_goddess"), 24, 6, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(4, Items.RABBIT_FOOT, "witchery:toe_of_frog"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(4, Items.PHANTOM_MEMBRANE, "witchery:bat_wool"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(4, Items.BONE, "witchery:dog_tongue"), 32, 4, 0.02f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 3), WitcheryCompat.createResolvedStack(2, Items.OAK_SAPLING, "witchery:witchsapling"), 24, 4, 0.02f));
                list.add(new MerchantOffer(lunar.copyWithCount(6), new ItemStack(ModBlocks.BANSHEE_ROSE.get(), 2), 16, 6, 0.05f));
                list.add(new MerchantOffer(lunar.copyWithCount(6), new ItemStack(ModBlocks.HECATES_TEARS.get(), 2), 16, 6, 0.05f));
                list.add(new MerchantOffer(new ItemStack(Items.EMERALD, 4), new ItemStack(ModItems.TAROT_DECK.get(), 1), 8, 10, 0.05f));
            }
        }
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        this.tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        return this.tradingPlayer;
    }

    @Override
    public MerchantOffers getOffers() {
        return getOffersForPlayer(tradingPlayer instanceof ServerPlayer sp ? sp : null);
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        this.playSound(SoundEvents.VILLAGER_YES, 0.9f, getMerchantRole() == ROLE_GOBLIN_TRADER ? 1.35f : 0.85f);
        if (getMerchantRole() == ROLE_GOBLIN_TRADER && offer.getResult().is(ModItems.SILVER_WITCH_COIN.get())) {
            if (tradingPlayer instanceof ServerPlayer sp) {
                MagicDataProvider.get(sp).ifPresent(d -> d.setDailyGoblinExchanges(d.getDailyGoblinExchanges() + 1));
            }
        }
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return this.level().isClientSide;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MerchantRole", getMerchantRole());
        tag.putBoolean("FedStewContract", fedStewContract);
        if (this.offers != null) {
            tag.put("Offers", this.offers.createTag());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMerchantRole(tag.getInt("MerchantRole"));
        this.fedStewContract = tag.getBoolean("FedStewContract");
        if (tag.contains("Offers", 10)) {
            this.offers = new MerchantOffers(tag.getCompound("Offers"));
        }
    }
}
