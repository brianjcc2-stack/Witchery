package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * A Coven Task requiring symbolic tribute items, resolving Witchery Unofficial Fork items first
 * and falling back to Witchery Expansion or thematic vanilla items when running standalone.
 */
public class CovenTask {

    public enum TaskCategory {
        HARVEST("Botánica y Destilación", ChatFormatting.GREEN, MagicBranch.HERBOLOGY),
        BREWING("Alquimia y Caldero", ChatFormatting.LIGHT_PURPLE, MagicBranch.ALCHEMY),
        HUNTING("Caza y Sombras", ChatFormatting.RED, MagicBranch.CURSES),
        RITUAL("Ritos, Fetiches y Círculos", ChatFormatting.DARK_PURPLE, MagicBranch.RITUALS),
        VILLAGE("Aldea y Sociedad Humana", ChatFormatting.GOLD, MagicBranch.SPIRIT);

        public final String displayName;
        public final ChatFormatting color;
        public final MagicBranch branch;

        TaskCategory(String displayName, ChatFormatting color, MagicBranch branch) {
            this.displayName = displayName;
            this.color = color;
            this.branch = branch;
        }
    }

    private final String id;
    private final TaskCategory category;
    private final String title;
    private final String description;
    private final List<String> candidateItemIds;
    private final int requiredAmount;
    private final int masteryReward;
    private final String blessingName;

    public CovenTask(String id, TaskCategory category, String title, String description,
                     List<String> candidateItemIds, int requiredAmount, int masteryReward, String blessingName) {
        this.id = id;
        this.category = category;
        this.title = title;
        this.description = description;
        this.candidateItemIds = candidateItemIds;
        this.requiredAmount = requiredAmount;
        this.masteryReward = masteryReward;
        this.blessingName = blessingName;
    }

    public String getId() {
        return id;
    }

    public TaskCategory getCategory() {
        return category;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getRequiredAmount() {
        return requiredAmount;
    }

    public int getMasteryReward() {
        return masteryReward;
    }

    public String getBlessingName() {
        return blessingName;
    }

    public Item resolveRequiredItem() {
        for (String rawId : candidateItemIds) {
            ResourceLocation rl = ResourceLocation.tryParse(rawId);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return item;
                }
            }
        }
        return Items.AMETHYST_SHARD;
    }

    public int countInInventory(Player player) {
        Item req = resolveRequiredItem();
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(req)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public boolean canComplete(Player player) {
        return player != null && countInInventory(player) >= requiredAmount;
    }

    public boolean completeAndReward(ServerPlayer player) {
        if (!canComplete(player)) return false;

        Item req = resolveRequiredItem();
        int remaining = requiredAmount;
        for (int i = 0; i < player.getInventory().items.size() && remaining > 0; i++) {
            ItemStack stack = player.getInventory().items.get(i);
            if (!stack.isEmpty() && stack.is(req)) {
                int take = Math.min(remaining, stack.getCount());
                stack.shrink(take);
                remaining -= take;
            }
        }

        // Coven Blessing (12 minutes = 14400 ticks)
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 14400, 0));
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 14400, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 14400, 0));

        // Coven Cache bonus loot + Witch Coins (Óbolos del Aquelarre)
        ItemStack loot = rollCovenCache(player);
        if (!player.getInventory().add(loot)) {
            player.level().addFreshEntity(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), loot));
        }
        int coinReward = Math.max(4, masteryReward / 4);
        com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper.giveObols(player, coinReward);

        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.85f, 1.1f);
        player.serverLevel().sendParticles(ParticleTypes.WITCH, player.getX(), player.getY() + 1.0, player.getZ(), 24, 0.5, 0.8, 0.5, 0.08);

        MagicDataProvider.get(player).ifPresent(data -> {
            int done = data.getCovenTasksCompleted() + 1;
            data.setCovenTasksCompleted(done);
            data.setLastCovenTaskTime(player.level().getGameTime());
            data.recordMagicActivity(player.level().getGameTime());
            data.setActiveCovenTaskId("");
            data.addXp(masteryReward * 1.2f, category.branch);

            // Every 3 tasks within the active week counts toward the Weekly Decree!
            int currentWeek = WeeklyQuestEngine.getCurrentWeekNumber();
            if (done % 3 == 0 && data.getLastWeeklyClaimedWeek() != currentWeek) {
                data.setLastWeeklyClaimedWeek(currentWeek);
                data.setWeeklyQuestsCompleted(data.getWeeklyQuestsCompleted() + 1);
                player.sendSystemMessage(Component.literal("🌙 ¡Has cumplido el Gran Decreto Semanal del Aquelarre! (+"
                        + WeeklyQuestEngine.getWeeklyDecree().masteryBonus() + " Maestría)")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            }

            player.sendSystemMessage(Component.literal("✔ [Misión del Aquelarre Completada - #" + done + "]")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            player.sendSystemMessage(Component.literal("✨ Bendición: " + blessingName + "  |  ★ +" + masteryReward + " Maestría")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));

            ModNetwork.syncToClient(player);
        });

        SupremeWitchSavedData.evaluateSupremeThrone(player.server);
        return true;
    }

    private ItemStack rollCovenCache(ServerPlayer player) {
        int roll = player.getRandom().nextInt(100);
        if (roll < 22) {
            return com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.createResolvedStack(
                    4, Items.AMETHYST_SHARD, "witchery:mutandis", "witchery:whiff_of_magic");
        }
        if (roll < 44) {
            return com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.createResolvedStack(
                    2, Items.VINE, "witchery:embermoss", "witchery:spanishmoss");
        }
        if (roll < 64) {
            return com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.createResolvedStack(
                    2, Items.GHAST_TEAR, "witchery:bat_wool", "witchery:dog_tongue");
        }
        if (roll < 82) {
            return com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.createResolvedStack(
                    1, Items.EMERALD, "witchery:attuned_stone", "witchery:gypsum");
        }
        return new ItemStack(Items.EXPERIENCE_BOTTLE, 3 + player.getRandom().nextInt(3));
    }
}
