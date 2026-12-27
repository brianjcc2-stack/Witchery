package com.brianchirinos.witcheryexpansion.integration;

import art.arcane.witchery.infusion.InfernalInfusion;
import art.arcane.witchery.infusion.InfusionEnergy;
import art.arcane.witchery.infusion.LightInfusion;
import art.arcane.witchery.infusion.OtherwhereInfusion;
import art.arcane.witchery.infusion.OverworldInfusion;
import art.arcane.witchery.item.TaglockItem;
import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Unified integration bridge for the mandatory base mod AuramMods/Witchery ("witchery" 1.0.7, Forge 1.20.1).
 * Uses exact AuramMods/Witchery registry IDs (classic 1.7.10 naming) and calls its public runtime helpers
 * (InfusionEnergy, TaglockItem) so addon features and base Witchery operate seamlessly as one single mod.
 */
public final class WitcheryCompat {
    public static final String WITCHERY_MOD_ID = "witchery";

    private WitcheryCompat() {
    }

    public static boolean isWitcheryLoaded() {
        return ModList.get().isLoaded(WITCHERY_MOD_ID);
    }

    public static Item resolveItem(String... candidateIds) {
        for (String id : candidateIds) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return item;
                }
            }
        }
        return Items.AMETHYST_SHARD;
    }

    public static Item resolveItem(List<String> candidateIds, Item fallback) {
        for (String id : candidateIds) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return item;
                }
            }
        }
        return fallback;
    }

    public static ItemStack createResolvedStack(int count, Item fallback, String... candidateIds) {
        Item resolved = resolveItem(List.of(candidateIds), fallback);
        return new ItemStack(resolved, count);
    }

    public static boolean isWitchHand(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return WITCHERY_MOD_ID.equals(id.getNamespace())
                && (p.equals("witchhand") || p.equals("witch_hand") || p.equals("witches_hand"));
    }

    public static boolean isEnchantedBroom(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return WITCHERY_MOD_ID.equals(id.getNamespace())
                && (p.equals("enchanted_broom") || p.contains("broom_enchanted"));
    }

    public static boolean isMysticBranch(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return WITCHERY_MOD_ID.equals(id.getNamespace())
                && (p.equals("mysticbranch") || p.equals("mystic_branch"));
    }

    public static boolean isBoline(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().equals("boline");
    }

    public static boolean isTaglockKit(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("taglockkit") || id.getPath().contains("taglock"));
    }

    public static boolean isVoodooPoppet(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().contains("poppet");
    }

    public static boolean isExactVoodooPoppet(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && "voodoo_poppet".equals(id.getPath());
    }

    public static boolean isSpinningWheel(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("spinningwheel") || id.getPath().equals("spinning_wheel"));
    }

    public static boolean isWitchCauldron(BlockState state) {
        if (state.is(Blocks.WATER_CAULDRON)) return true;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("cauldron") || id.getPath().equals("kettle"));
    }

    public static boolean isWitchChalkOrCandle(BlockState state) {
        if (state.getBlock() instanceof com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock) return true;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !WITCHERY_MOD_ID.equals(id.getNamespace())) return false;
        String p = id.getPath();
        return p.startsWith("chalk") || p.startsWith("circleglyph") || p.equals("circle") || p.equals("candelabra");
    }

    public static boolean isWitchChalkItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().startsWith("chalk");
    }

    public static String getItemPath(ItemStack stack) {
        if (stack.isEmpty()) return "";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null ? id.getPath() : "";
    }

    /**
     * Reads the wood_type ("rowan", "alder", "hawthorn") from AuramMods/Witchery multi-variant
     * wood items (witchsapling, witchlog, witchwood, witchwoodslab) via BlockStateTag NBT.
     */
    public static String getWitchWoodType(ItemStack stack) {
        if (stack.isEmpty()) return "";
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !WITCHERY_MOD_ID.equals(id.getNamespace())) return "";
        String p = id.getPath();
        if (p.contains("rowan")) return "rowan";
        if (p.contains("alder")) return "alder";
        if (p.contains("hawthorn")) return "hawthorn";
        if (p.equals("witchsapling") || p.equals("witchlog") || p.equals("witchwood")
                || p.equals("witchwoodslab") || p.equals("witchleaves")) {
            if (stack.hasTag()) {
                CompoundTag tag = stack.getTag();
                if (tag.contains("BlockStateTag", Tag.TAG_COMPOUND)) {
                    String wt = tag.getCompound("BlockStateTag").getString("wood_type");
                    if (!wt.isEmpty()) return wt;
                }
            }
            return "rowan"; // Default variant in AuramMods/Witchery recipes
        }
        return "";
    }

    public static boolean isWitcheryGarment(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        if ("witchery_expansion".equals(id.getNamespace())) return true;
        if (WITCHERY_MOD_ID.equals(id.getNamespace())) {
            String p = id.getPath();
            return p.contains("witchhat") || p.contains("witchrobe") || p.contains("babashat")
                    || p.contains("necromancer") || p.contains("robe") || p.contains("hat")
                    || p.contains("slipper") || p.contains("hunter") || p.contains("vampire")
                    || p.contains("death") || p.contains("shoes") || p.contains("belt");
        }
        return false;
    }

    public static boolean isArthana(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().equals("arthana");
    }

    public static boolean isCrystalBall(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("crystalball") || id.getPath().equals("crystal_ball"));
    }

    public static boolean isAltar(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("altar") || id.getPath().equals("wolfaltar"));
    }

    public static boolean isBrazier(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().equals("brazier");
    }

    public static boolean isFetish(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (id == null || !WITCHERY_MOD_ID.equals(id.getNamespace())) return false;
        String p = id.getPath();
        return p.equals("scarecrow") || p.equals("trent") || p.equals("witchsladder") || p.contains("fetish");
    }

    public static boolean isOwlEntity(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().contains("owl");
    }

    public static boolean isWitchCatEntity(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (id == null) return false;
        String p = id.getPath();
        return WITCHERY_MOD_ID.equals(id.getNamespace()) && (p.equals("cat") || p.contains("witchcat") || p.contains("witch_cat"));
    }

    public static boolean isWingedMonkeyEntity(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("wingedmonkey") || id.getPath().contains("monkey"));
    }

    public static boolean isWitchHunterEntity(Entity entity) {
        if (entity instanceof com.brianchirinos.witcheryexpansion.entity.WhiteAurorEntity) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("witchhunter") || id.getPath().contains("hunter"));
    }

    public static boolean isGoblinEntity(Entity entity) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().contains("goblin");
    }

    public static boolean isMirrorBlock(BlockState state) {
        if (state.getBlock() instanceof com.brianchirinos.witcheryexpansion.block.MagicMirrorBlock) return true;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().contains("mirror");
    }

    public static boolean isNativeMirrorBlock(BlockState state) {
        return state.getBlock() instanceof art.arcane.witchery.block.MirrorBlock;
    }

    public static boolean isChaliceBlock(BlockState state) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace()) && id.getPath().equals("chalice");
    }

    public static boolean isDiviner(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && WITCHERY_MOD_ID.equals(id.getNamespace())
                && (id.getPath().equals("divinerwater") || id.getPath().equals("divinerlava"));
    }

    // ---- Native AuramMods/Witchery Infusion Energy Bridge ----

    public static int toNativeInfusionId(String addonType) {
        if (addonType == null) return 0;
        return switch (addonType) {
            case "light" -> LightInfusion.ID;
            case "overworld" -> OverworldInfusion.ID;
            case "otherwhere" -> OtherwhereInfusion.ID;
            case "infernal" -> InfernalInfusion.ID;
            default -> 0;
        };
    }

    public static String fromNativeInfusionId(int nativeId) {
        return switch (nativeId) {
            case LightInfusion.ID -> "light";
            case OverworldInfusion.ID -> "overworld";
            case OtherwhereInfusion.ID -> "otherwhere";
            case InfernalInfusion.ID -> "infernal";
            default -> "none";
        };
    }

    public static void grantBothInfusions(ServerPlayer player, IPlayerMagicData data, String addonType) {
        data.setInfusionType(addonType);
        data.setInfusionEnergy(data.getMaxInfusionEnergy());
        int nativeId = toNativeInfusionId(addonType);
        if (nativeId > 0) {
            InfusionEnergy.grant(player, nativeId, Math.max(200, Math.round(data.getMaxInfusionEnergy())));
        }
    }

    public static void rechargeBothInfusions(ServerPlayer player, IPlayerMagicData data) {
        data.setInfusionEnergy(data.getMaxInfusionEnergy());
        if (InfusionEnergy.type(player) > 0) {
            InfusionEnergy.recharge(player, Math.max(200, Math.round(data.getMaxInfusionEnergy())));
        }
    }

    public static boolean syncInfusionFromBaseIfNeeded(ServerPlayer player, IPlayerMagicData data) {
        int nativeId = InfusionEnergy.type(player);
        if (nativeId <= 0) return false;
        String mapped = fromNativeInfusionId(nativeId);
        if ("none".equals(mapped)) return false;
        boolean changed = false;
        if (!mapped.equals(data.getInfusionType())) {
            data.setInfusionType(mapped);
            changed = true;
        }
        CompoundTag persisted = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        int nativeCap = persisted.getInt("witcheryInfusionChargesMax");
        int nativeCharge = persisted.getInt("witcheryInfusionCharges");
        if (nativeCap > 0) {
            float targetMax = Math.max(data.getMaxInfusionEnergy(), nativeCap);
            if (Math.abs(targetMax - data.getMaxInfusionEnergy()) > 0.5f) {
                // Keep addon energy scaled cleanly to native Witchery charge when native infusion is higher
                changed = true;
            }
            float scaled = Math.min(data.getMaxInfusionEnergy(), (nativeCharge / (float) nativeCap) * data.getMaxInfusionEnergy());
            if (Math.abs(scaled - data.getInfusionEnergy()) > 3.0f) {
                data.setInfusionEnergy(scaled);
                changed = true;
            }
        }
        return changed;
    }

    public static void pushAddonEnergyToBase(ServerPlayer player, IPlayerMagicData data) {
        int nativeId = InfusionEnergy.type(player);
        if (nativeId <= 0) return;
        CompoundTag persisted = player.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        int nativeCap = persisted.getInt("witcheryInfusionChargesMax");
        if (nativeCap <= 0) return;
        int curNative = persisted.getInt("witcheryInfusionCharges");
        int desired = Math.round(Math.max(0f, Math.min(1f, data.getInfusionEnergy() / Math.max(1f, data.getMaxInfusionEnergy()))) * nativeCap);
        if (desired > curNative) {
            InfusionEnergy.recharge(player, desired - curNative);
        }
    }

    // ---- Native AuramMods/Witchery Taglock Bridge ----

    public static boolean isNativeTaglockBound(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof TaglockItem && TaglockItem.isBound(stack);
    }

    public static String readNativeTaglockName(ItemStack stack) {
        return (!stack.isEmpty() && stack.getItem() instanceof TaglockItem) ? TaglockItem.boundName(stack) : "";
    }

    @Nullable
    public static UUID readNativeTaglockUUID(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof TaglockItem)) return null;
        UUID pid = TaglockItem.boundPlayerId(stack);
        return pid != null ? pid : TaglockItem.boundCreatureId(stack);
    }

    @Nullable
    public static LivingEntity resolveNativeTaglockTarget(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof TaglockItem)) return null;
        return TaglockItem.resolveTarget(level, stack);
    }

    public static void copyNativeTaglockBinding(ItemStack source, ItemStack destination) {
        if (!source.isEmpty() && source.getItem() instanceof TaglockItem && TaglockItem.isBound(source)) {
            TaglockItem.copyBinding(source, destination);
        }
    }

    @Nullable
    public static net.minecraft.world.level.block.Block resolveBlock(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null && ForgeRegistries.BLOCKS.containsKey(rl)) {
            var b = ForgeRegistries.BLOCKS.getValue(rl);
            if (b != null && b != Blocks.AIR) {
                return b;
            }
        }
        return null;
    }

    public static boolean placeWitcheryGlyph(ServerLevel level, net.minecraft.core.BlockPos clicked,
                                             net.minecraft.core.Direction face, String glyphId) {
        var block = resolveBlock(glyphId);
        if (block == null) return false;
        BlockState clickedState = level.getBlockState(clicked);
        boolean replacesGlyph = clickedState.getBlock() instanceof art.arcane.witchery.block.RitualGlyphBlock;
        if (!replacesGlyph && face != net.minecraft.core.Direction.UP) return false;
        net.minecraft.core.BlockPos target = replacesGlyph ? clicked : clicked.above();
        BlockState prev = level.getBlockState(target);
        if (!replacesGlyph && !prev.canBeReplaced()) return false;
        if (!art.arcane.witchery.block.RitualGlyphBlock.supportsGlyph(level, target)) return false;
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(art.arcane.witchery.block.RitualGlyphBlock.PATTERN)) {
            state = state.setValue(art.arcane.witchery.block.RitualGlyphBlock.PATTERN,
                    level.random.nextInt(art.arcane.witchery.block.RitualGlyphBlock.PATTERN_COUNT));
        }
        return level.setBlockAndUpdate(target, state);
    }

    // ---- Native AuramMods/Witchery Altar & Ritual Circle Bridge ----

    public static boolean isGoldenCircleHeart(BlockState state) {
        return state.getBlock() instanceof art.arcane.witchery.block.RiteHeartBlock;
    }

    public static boolean matchesNativeRitualCircle(ServerLevel level, net.minecraft.core.BlockPos center,
                                                    art.arcane.witchery.ritual.RitualCircle circle,
                                                    String glyphBlockId) {
        var glyphBlock = resolveBlock(glyphBlockId);
        return glyphBlock != null && circle.matches(level, center, glyphBlock);
    }

    @Nullable
    public static art.arcane.witchery.block.entity.AltarBlockEntity findAltarInRange(
            ServerLevel level, net.minecraft.core.BlockPos target, int searchRadius) {
        art.arcane.witchery.block.entity.AltarBlockEntity best = null;
        float bestPower = -1.0f;
        for (net.minecraft.core.BlockPos bp : net.minecraft.core.BlockPos.betweenClosed(
                target.offset(-searchRadius, -6, -searchRadius),
                target.offset(searchRadius, 6, searchRadius))) {
            if (!(level.getBlockEntity(bp) instanceof art.arcane.witchery.block.entity.AltarBlockEntity be)) continue;
            art.arcane.witchery.block.entity.AltarBlockEntity core = be.resolveCore(level);
            if (core != null && core.isInRange(target) && core.power() > bestPower) {
                bestPower = core.power();
                best = core;
            }
        }
        return best;
    }

    /**
     * Checks and consumes power from the nearest in-range native Witchery Altar core,
     * including the passive power reserve contributed by the 12 Witchery Expansion blocks
     * (AddonAltarPowerBridge, faithful to 1.7.10 BlockAltar.java).
     */
    public static float getAvailableAltarPower(ServerLevel level, net.minecraft.core.BlockPos target) {
        art.arcane.witchery.block.entity.AltarBlockEntity core = findAltarInRange(level, target, 16);
        if (core == null) return -1.0f;
        return core.power() + AddonAltarPowerBridge.getReservePower(level, core.getBlockPos());
    }

    public static boolean consumeAltarPower(ServerLevel level, net.minecraft.core.BlockPos target, float cost) {
        if (cost <= 0.0f) return true;
        art.arcane.witchery.block.entity.AltarBlockEntity core = findAltarInRange(level, target, 16);
        return core != null && AddonAltarPowerBridge.consumeCombinedPower(level, core, cost);
    }
}
