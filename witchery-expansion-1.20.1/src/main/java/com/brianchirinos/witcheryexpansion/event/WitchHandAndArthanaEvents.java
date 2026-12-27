package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Ported 1.7.10 combat & familiar enhancements integrated natively with Witchery 1.20.1 via WitcheryCompat:
 * - WitchHandAbilities: melee scaling based on active Infusion (Overworld 3x undead, Infernal +4 vs burning,
 *   Otherwhere lifesteal/blink, Spirit bonus magic chip)
 * - Arthana Hilts: Rowan, Alder, Hawthorn, Demon Bone & Silver (Shift+Right-click on Lectern/Candle with catalyst)
 * - Familiar Passives: Owl (Night Vision + Slow Fall + Blind/Confusion hit), Witch Cat (anti-stealth reveal),
 *   Winged Monkey (auto-teleport >=16m + zero rider fall damage)
 * - Hobgoblin follower/sitting tick logic
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class WitchHandAndArthanaEvents {
    private static final String TAG_HILT = "HiltType";

    public static final int HILT_NONE = 0;
    public static final int HILT_ROWAN = 1;
    public static final int HILT_ALDER = 2;
    public static final int HILT_HAWTHORN = 3;
    public static final int HILT_DEMON = 4;
    public static final int HILT_SILVER = 5;

    private WitchHandAndArthanaEvents() {
    }

    public static int getHiltType(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains(TAG_HILT)) {
            return stack.getTag().getByte(TAG_HILT) & 7;
        }
        return HILT_NONE;
    }

    public static void setHiltType(ItemStack stack, int hilt) {
        stack.getOrCreateTag().putByte(TAG_HILT, (byte) (hilt & 7));
    }

    @SubscribeEvent
    public static void onArthanaConsecrate(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        if (!player.isShiftKeyDown()) return;

        ItemStack main = player.getMainHandItem();
        if (!WitcheryCompat.isArthana(main)) return;

        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (!state.is(ModBlocks.GRIMOIRE_LECTERN.get())
                && !state.is(ModBlocks.RITUAL_CANDLE.get())
                && !state.is(ModBlocks.SKULL_CANDLE.get())
                && !WitcheryCompat.isAltar(state)) {
            return;
        }

        ItemStack off = player.getOffhandItem();
        if (off.isEmpty()) return;

        int newHilt = resolveHiltFromCatalyst(off);
        if (newHilt == HILT_NONE) return;

        setHiltType(main, newHilt);
        if (!player.isCreative()) off.shrink(1);

        String nameKey = switch (newHilt) {
            case HILT_ROWAN -> "witchery_expansion.arthana.rowan.name";
            case HILT_ALDER -> "witchery_expansion.arthana.alder.name";
            case HILT_HAWTHORN -> "witchery_expansion.arthana.hawthorn.name";
            case HILT_DEMON -> "witchery_expansion.arthana.demon.name";
            case HILT_SILVER -> "witchery_expansion.arthana.silver.name";
            default -> "";
        };

        level.playSound(null, event.getPos(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.9f, 1.2f);
        if (level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ENCHANT, event.getPos().getX() + 0.5, event.getPos().getY() + 1.0,
                    event.getPos().getZ() + 0.5, 18, 0.35, 0.4, 0.35, 0.05);
        }
        player.sendSystemMessage(Component.literal("✦ Empuñadura del Arthana consagrada: ")
                .withStyle(ChatFormatting.LIGHT_PURPLE)
                .append(Component.translatable(nameKey).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        event.setCanceled(true);
    }

    private static int resolveHiltFromCatalyst(ItemStack off) {
        String path = WitcheryCompat.getItemPath(off);
        String woodType = WitcheryCompat.getWitchWoodType(off);
        if ("rowan".equals(woodType) || off.is(Items.OAK_SAPLING) || off.is(ModBlocks.MOON_ROSE.get().asItem())) return HILT_ROWAN;
        if ("alder".equals(woodType) || off.is(Items.BIRCH_SAPLING)) return HILT_ALDER;
        if ("hawthorn".equals(woodType) || off.is(Items.SPRUCE_SAPLING) || off.is(ModBlocks.GRAVE_ROSE.get().asItem())) return HILT_HAWTHORN;
        if (path.contains("demonheart") || path.contains("demon_heart") || off.is(Items.WITHER_SKELETON_SKULL) || off.is(Items.BLAZE_ROD)) return HILT_DEMON;
        if (path.contains("silver") || off.is(Items.IRON_INGOT) || off.is(Items.AMETHYST_SHARD)) return HILT_SILVER;
        return HILT_NONE;
    }

    @SubscribeEvent
    public static void onArthanaTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!WitcheryCompat.isArthana(stack)) return;
        int hilt = getHiltType(stack);
        if (hilt > HILT_NONE) {
            String tipKey = switch (hilt) {
                case HILT_ROWAN -> "witchery_expansion.arthana.tip.rowan";
                case HILT_ALDER -> "witchery_expansion.arthana.tip.alder";
                case HILT_HAWTHORN -> "witchery_expansion.arthana.tip.hawthorn";
                case HILT_DEMON -> "witchery_expansion.arthana.tip.demon";
                case HILT_SILVER -> "witchery_expansion.arthana.tip.silver";
                default -> "";
            };
            if (!tipKey.isEmpty()) {
                event.getToolTip().add(Component.translatable(tipKey).withStyle(ChatFormatting.GOLD));
            }
        }
        event.getToolTip().add(Component.literal("Shift + clic en Altar/Atril con catalizador para consagrar empuñadura")
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        Entity sourceEntity = event.getSource().getEntity();
        LivingEntity target = event.getEntity();

        // Owl familiar attack bonus: Blindness + Nausea
        if (sourceEntity instanceof TamableAnimal owl && owl.isTame() && WitcheryCompat.isOwlEntity(owl)) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0));
            event.setAmount(Math.max(event.getAmount(), 4.0f));
            return;
        }

        if (!(sourceEntity instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();

        // 1. WitchHandAbilities (1.7.10 Infusion melee scaling)
        if (WitcheryCompat.isWitchHand(held)) {
            float dmg = event.getAmount();
            MagicDataProvider.get(player).ifPresent(data -> {
                String inf = data.getInfusionType();
                float bonus = 0f;
                if ("overworld".equals(inf) && target.getMobType() == MobType.UNDEAD) {
                    bonus = dmg * 2.0f; // 3x total vs undead
                } else if ("infernal".equals(inf) && target.isOnFire()) {
                    bonus = 4.0f;
                } else if ("otherwhere".equals(inf)) {
                    player.heal(Math.max(0.5f, dmg * 0.25f));
                } else if ("light".equals(inf) || "spirit".equals(inf)) {
                    bonus = 2.0f;
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                }
                if (bonus > 0f) {
                    event.setAmount(dmg + bonus);
                }
            });
        }

        // 2. Arthana Hilt Combat Passives
        if (WitcheryCompat.isArthana(held)) {
            int hilt = getHiltType(held);
            switch (hilt) {
                case HILT_ROWAN -> {
                    if (target instanceof Witch || target instanceof RivalWitchEntity) {
                        event.setAmount(event.getAmount() + 2.5f);
                    }
                }
                case HILT_ALDER -> {
                    if (player.level().random.nextFloat() < 0.25f) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
                    }
                }
                case HILT_HAWTHORN -> {
                    if (target.hasEffect(MobEffects.POISON) || target.hasEffect(MobEffects.WITHER)) {
                        event.setAmount(event.getAmount() + 2.5f);
                    } else if (player.level().random.nextFloat() < 0.2f) {
                        target.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
                    }
                }
                case HILT_DEMON -> {
                    event.setAmount(event.getAmount() + 1.5f);
                    target.setSecondsOnFire(3);
                }
                case HILT_SILVER -> {
                    if (target.getMobType() == MobType.UNDEAD) {
                        event.setAmount(event.getAmount() + 4.0f);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) return;
        ItemStack held = player.getMainHandItem();
        if (!WitcheryCompat.isArthana(held)) return;

        // Rowan Arthana: killing a hostile witch cleanses one harmful effect!
        if (getHiltType(held) == HILT_ROWAN
                && (event.getEntity() instanceof Witch || event.getEntity() instanceof RivalWitchEntity)) {
            player.getActiveEffects().stream()
                    .filter(e -> e.getEffect().getCategory() == MobEffectCategory.HARMFUL)
                    .findFirst()
                    .ifPresent(e -> player.removeEffect(e.getEffect()));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();

        // Winged Monkey zero fall damage while riding
        if (sp.getVehicle() != null && WitcheryCompat.isWingedMonkeyEntity(sp.getVehicle())) {
            sp.fallDistance = 0f;
        }

        if (sp.tickCount % 20 != 0) return;

        // Familiar passives (Owl, Witch Cat, Winged Monkey) within 20m
        AABB aura = sp.getBoundingBox().inflate(20.0, 10.0, 20.0);
        for (TamableAnimal tamable : sl.getEntitiesOfClass(TamableAnimal.class, aura,
                t -> t.isTame() && sp.getUUID().equals(t.getOwnerUUID()))) {
            if (WitcheryCompat.isOwlEntity(tamable)) {
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
                if (sp.fallDistance > 2.0f) {
                    Vec3 dm = sp.getDeltaMovement();
                    sp.setDeltaMovement(dm.x, Math.max(dm.y, -0.15), dm.z);
                    sp.hurtMarked = true;
                    sp.fallDistance = 0f;
                }
            } else if (WitcheryCompat.isWitchCatEntity(tamable)) {
                // Anti-stealth: reveals invisible/sneaking threats within 16m of the cat
                AABB catAura = tamable.getBoundingBox().inflate(16.0, 6.0, 16.0);
                for (LivingEntity other : sl.getEntitiesOfClass(LivingEntity.class, catAura,
                        e -> e != tamable && e != sp)) {
                    boolean isInvis = other.isInvisible() || other.hasEffect(MobEffects.INVISIBILITY);
                    boolean isAttacker = other instanceof Mob m && m.getTarget() == sp;
                    if (isInvis || isAttacker) {
                        if (isInvis) other.removeEffect(MobEffects.INVISIBILITY);
                        other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0, true, false));
                        sl.sendParticles(ParticleTypes.WITCH, other.getX(), other.getY() + 1.0, other.getZ(),
                                4, 0.25, 0.4, 0.25, 0.02);
                    }
                }
            } else if (WitcheryCompat.isWingedMonkeyEntity(tamable) && !tamable.isOrderedToSit()) {
                double distSq = tamable.distanceToSqr(sp);
                if (distSq >= 256.0) {
                    tamable.teleportTo(sp.getX() + 1.5, sp.getY() + 1.0, sp.getZ() + 1.5);
                    sl.sendParticles(ParticleTypes.PORTAL, tamable.getX(), tamable.getY() + 0.5, tamable.getZ(),
                            10, 0.3, 0.4, 0.3, 0.05);
                }
            }
        }

        // Hobgoblin follower tick
        if (sp.tickCount % 40 == 0) {
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
            for (LegacyWorldSavedData.GoblinState gs : data.allGoblinStates()) {
                if (!gs.ownerUuid().equals(sp.getUUID()) || gs.sitting() || !gs.following()) continue;
                Entity ent = sl.getEntity(gs.entityUuid());
                if (ent instanceof Mob goblin && goblin.isAlive() && WitcheryCompat.isGoblinEntity(goblin)) {
                    double d2 = goblin.distanceToSqr(sp);
                    if (d2 > 225.0) {
                        goblin.teleportTo(sp.getX() + 1.5, sp.getY(), sp.getZ() + 1.5);
                    } else if (d2 > 9.0) {
                        goblin.getNavigation().moveTo(sp, 1.15);
                    }
                }
            }
        }
    }
}
