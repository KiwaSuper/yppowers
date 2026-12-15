package com.yppowers.power.timewarper;

import com.yppowers.config.PowerConfigs;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.item.ItemMarkerUtil;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Box;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Handles Time Shard drops/pickups, Golden Time Shards, and Time Clone / Elite Clone lifecycle. */
public final class TimeCloneHandler {
    private static final class TrackedShard {
        final ServerWorld world;
        int ticksRemaining;

        TrackedShard(ServerWorld world, int ticksRemaining) {
            this.world = world;
            this.ticksRemaining = ticksRemaining;
        }
    }

    public static final String CLONE_OWNER_TAG_PREFIX = "yppowers_time_clone_owner_";
    public static final String CLONE_ELITE_TAG = "yppowers_time_clone_elite";
    private static final String CAT_CLONE = "time_warper_clone";
    private static final String NBT_SHARDS = "TimeShards";
    private static final String NBT_GOLDEN_SHARDS = "GoldenTimeShards";
    private static final String NBT_STORED_CLONES = "StoredClones";

    private final Map<UUID, TrackedShard> trackedShards = new HashMap<>();
    private static final String ITEM_TIME_SHARD = "YPTimeShard";
    private static final String ITEM_GOLDEN_SHARD = "YPGoldenTimeShard";

    public int getShardCount(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return 0;
        return Math.max(0, PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.TIME_WARPER).getInt(NBT_SHARDS, 0));
    }

    public void addShards(ServerPlayerEntity player, int delta) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.TIME_WARPER);
        int next = Math.max(0, nbt.getInt(NBT_SHARDS, 0) + delta);
        nbt.putInt(NBT_SHARDS, next);
        store.markDirty();
    }

    public int getGoldenShardCount(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return 0;
        return Math.max(0, PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.TIME_WARPER)
                .getInt(NBT_GOLDEN_SHARDS, 0));
    }

    public void addGoldenShards(ServerPlayerEntity player, int delta) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.TIME_WARPER);
        int next = Math.max(0, nbt.getInt(NBT_GOLDEN_SHARDS, 0) + delta);
        nbt.putInt(NBT_GOLDEN_SHARDS, next);
        store.markDirty();
    }

    void dropShardsOnMobKill(ServerWorld world, MobEntity victim) {
        if (SummonSystem.getOwnerUuid(victim) != null || world.getServer() == null) return;
        // Only drop Time Shards if at least one online player has Time Warper
        PlayerDataStore store = PlayerDataStore.get(world.getServer());
        boolean anyTimeWarperOnline = false;
        for (ServerPlayerEntity p : world.getServer().getPlayerManager().getPlayerList()) {
            if (store.hasPower(p, PowerId.TIME_WARPER)) {
                anyTimeWarperOnline = true;
                break;
            }
        }
        if (!anyTimeWarperOnline) return;
        PowerConfigs.TimeWarper cfg = YPConfig.get().powers.timeWarper;

        boolean boss = victim instanceof EnderDragonEntity || victim instanceof WitherEntity
                || victim instanceof WardenEntity || victim instanceof ElderGuardianEntity;
        if (boss && world.random.nextDouble() < cfg.goldenShardDropChance) {
            ServerPlayerEntity recipient = null;
            double bestDistSq = 64.0 * 64.0;
            for (ServerPlayerEntity p : world.getServer().getPlayerManager().getPlayerList()) {
                if (!p.isAlive() || p.isSpectator() || !store.hasPower(p, PowerId.TIME_WARPER)) continue;
                if (p.getEntityWorld() != world) continue;
                double distSq = p.squaredDistanceTo(victim);
                if (distSq <= bestDistSq) {
                    bestDistSq = distSq;
                    recipient = p;
                }
            }
            if (recipient != null) {
                addGoldenShards(recipient, 1);
                VfxSystem.playSound(world, recipient.getEntityPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundCategory.PLAYERS, 0.8f, 1.3f);
                recipient.sendMessage(Text.literal("Collected Golden Time Shard! (Total: "
                        + getGoldenShardCount(recipient) + ")").formatted(Formatting.GOLD, Formatting.BOLD), true);
            }
            return;
        }
        if (world.random.nextDouble() < cfg.timeShardDropChance) {
            ItemStack shard = new ItemStack(Items.AMETHYST_SHARD);
            shard.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Time Shard").formatted(Formatting.LIGHT_PURPLE));
            ItemMarkerUtil.setFlag(shard, ITEM_TIME_SHARD, true);
            ItemEntity drop = new ItemEntity(world, victim.getX(), victim.getY() + 0.5, victim.getZ(), shard);
            drop.setPickupDelay(Integer.MAX_VALUE);
            world.spawnEntity(drop);
            trackedShards.put(drop.getUuid(), new TrackedShard(world, cfg.timeShardLifetimeTicks));
        }
    }

    void serverTick(MinecraftServer server) {
        if (trackedShards.isEmpty()) return;
        Iterator<Map.Entry<UUID, TrackedShard>> it = trackedShards.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, TrackedShard> entry = it.next();
            TrackedShard ts = entry.getValue();
            var e = ts.world.getEntity(entry.getKey());
            if (!(e instanceof ItemEntity item) || !item.isAlive()) {
                it.remove();
                continue;
            }
            if (--ts.ticksRemaining <= 0) {
                item.discard();
                it.remove();
            }
        }
    }

    void clearTrackedShards() {
        trackedShards.clear();
    }

    void collectNearbyShards(ServerPlayerEntity player) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return;
        Box box = player.getBoundingBox().expand(1.8);
        for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class, box, Entity -> Entity.isAlive())) {
            ItemStack stack = item.getStack();
            if (ItemMarkerUtil.hasFlag(stack, ITEM_TIME_SHARD)) {
                int count = stack.getCount();
                addShards(player, count);
                item.discard();
                VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 0.7f, 1.4f);
                player.sendMessage(Text.literal("+" + count + " Time Shard (Total: " + getShardCount(player) + ")").formatted(Formatting.LIGHT_PURPLE), true);
            } else if (ItemMarkerUtil.hasFlag(stack, ITEM_GOLDEN_SHARD)) {
                int count = stack.getCount();
                addGoldenShards(player, count);
                item.discard();
                VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8f, 1.3f);
                player.sendMessage(Text.literal("Collected Golden Time Shard! (Total: " + getGoldenShardCount(player) + ")")
                        .formatted(Formatting.GOLD, Formatting.BOLD), true);
            }
        }
    }

    boolean canSummon(ServerPlayerEntity player, boolean elite) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        PowerConfigs.TimeWarper cfg = YPConfig.get().powers.timeWarper;
        if (SummonSystem.countActive(server, player.getUuid(), CAT_CLONE) >= cfg.cloneMaxActive) {
            player.sendMessage(Text.literal("Maximum active Time Clones reached (" + cfg.cloneMaxActive + ").").formatted(Formatting.YELLOW), true);
            return false;
        }
        if (elite) {
            int golden = getGoldenShardCount(player);
            if (golden < cfg.eliteCloneGoldenShardsCost) {
                player.sendMessage(Text.literal("Requires " + cfg.eliteCloneGoldenShardsCost + " Golden Time Shard(s) (you have "
                        + golden + ").").formatted(Formatting.GOLD), true);
                return false;
            }
        } else {
            if (getShardCount(player) < cfg.cloneShardsCost) {
                player.sendMessage(Text.literal("Requires " + cfg.cloneShardsCost + " Time Shards (you have " + getShardCount(player) + ").").formatted(Formatting.LIGHT_PURPLE), true);
                return false;
            }
        }
        return true;
    }

    void summonClone(ServerPlayerEntity owner, boolean elite) {
        PowerConfigs.TimeWarper cfg = YPConfig.get().powers.timeWarper;
        if (elite) {
            if (getGoldenShardCount(owner) < cfg.eliteCloneGoldenShardsCost) return;
            addGoldenShards(owner, -cfg.eliteCloneGoldenShardsCost);
        } else {
            if (getShardCount(owner) < cfg.cloneShardsCost) return;
            addShards(owner, -cfg.cloneShardsCost);
        }
        spawnCloneEntity(owner, elite, cfg.cloneLifespanTicks, -1.0f);
    }

    private void spawnCloneEntity(ServerPlayerEntity owner, boolean elite, int lifespanTicks, float initialHealth) {
        if (!(owner.getEntityWorld() instanceof ServerWorld world)) return;
        ZombieEntity clone = EntityType.ZOMBIE.create(world, SpawnReason.TRIGGERED);
        if (clone == null) return;
        clone.refreshPositionAndAngles(owner.getX() + 1.2, owner.getY(), owner.getZ() + 1.2, owner.getYaw(), 0.0f);
        clone.setBaby(false);
        clone.setPersistent();
        clone.setCustomName(Text.literal("YPCLONE|" + owner.getUuid() + "|" + (elite ? "G" : "N")));
        clone.setCustomNameVisible(false);
        clone.addCommandTag(CLONE_OWNER_TAG_PREFIX + owner.getUuid());
        if (elite) clone.addCommandTag(CLONE_ELITE_TAG);

        double hp = elite ? 60.0 : 28.0;
        double dmg = elite ? 9.0 : 5.0;
        if (clone.getAttributeInstance(EntityAttributes.MAX_HEALTH) != null) {
            clone.getAttributeInstance(EntityAttributes.MAX_HEALTH).setBaseValue(hp);
        }
        if (initialHealth > 0.0f) {
            clone.setHealth(Math.max(1.0f, Math.min((float) hp, initialHealth)));
        } else {
            clone.setHealth((float) hp);
        }
        if (clone.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE) != null) {
            clone.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE).setBaseValue(dmg);
        }
        clone.equipStack(EquipmentSlot.MAINHAND, new ItemStack(elite ? Items.GOLDEN_SWORD : Items.IRON_SWORD));
        clone.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0f);
        clone.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(
                net.minecraft.entity.effect.StatusEffects.FIRE_RESISTANCE, lifespanTicks + 40, 0, false, false));
        world.spawnEntity(clone);

        SummonSystem.register(clone, owner.getUuid(), CAT_CLONE, lifespanTicks, false);
        VfxSystem.risingHelix(world, elite ? ParticleTypes.WAX_ON : ParticleTypes.PORTAL, clone.getEntityPos(), 1.0, 2.2, 16);
        VfxSystem.playSound(world, clone.getEntityPos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.PLAYERS, 1.0f, elite ? 1.3f : 1.0f);
    }

    /** Suspend active clones into PlayerDataStore when owner logs out, pausing remaining lifespan. */
    void suspendClones(ServerPlayerEntity owner) {
        MinecraftServer server = owner.getEntityWorld().getServer();
        if (server == null) return;
        List<MobEntity> clones = SummonSystem.getOwnedMobs(server, owner.getUuid(), CAT_CLONE);
        if (clones.isEmpty()) return;

        NbtList stored = new NbtList();
        for (MobEntity mob : clones) {
            SummonSystem.TrackedSummon tracked = SummonSystem.getTracked(mob.getUuid());
            NbtCompound entry = new NbtCompound();
            entry.putBoolean("Elite", mob.getCommandTags().contains(CLONE_ELITE_TAG));
            entry.putInt("Remaining", tracked != null ? tracked.ticksRemaining : 600);
            entry.putFloat("Health", mob.getHealth());
            stored.add(entry);
            SummonSystem.untrack(mob.getUuid());
            mob.discard();
        }
        PlayerDataStore store = PlayerDataStore.get(server);
        store.getPowerNbt(owner.getUuid(), PowerId.TIME_WARPER).put(NBT_STORED_CLONES, stored);
        store.markDirty();
    }

    /** Restore suspended clones when owner rejoins. */
    void restoreClones(ServerPlayerEntity owner) {
        MinecraftServer server = owner.getEntityWorld().getServer();
        if (server == null) return;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(owner.getUuid(), PowerId.TIME_WARPER);
        NbtList stored = nbt.getListOrEmpty(NBT_STORED_CLONES);
        if (stored.isEmpty()) return;
        for (int i = 0; i < stored.size(); i++) {
            NbtCompound entry = stored.getCompoundOrEmpty(i);
            boolean elite = entry.getBoolean("Elite", false);
            int remaining = Math.max(40, entry.getInt("Remaining", 600));
            float savedHealth = entry.contains("Health") ? entry.getFloat("Health", -1.0f) : -1.0f;
            spawnCloneEntity(owner, elite, remaining, savedHealth);
        }
        nbt.remove(NBT_STORED_CLONES);
        store.markDirty();
    }

    void discardAllClones(ServerPlayerEntity owner) {
        MinecraftServer server = owner.getEntityWorld().getServer();
        if (server == null) return;
        SummonSystem.discardCategory(server, owner.getUuid(), CAT_CLONE);
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(owner.getUuid(), PowerId.TIME_WARPER);
        if (nbt.contains(NBT_STORED_CLONES)) {
            nbt.remove(NBT_STORED_CLONES);
            store.markDirty();
        }
    }

    /** Discards any remaining live clone entities (e.g. during server shutdown after suspending online owners). */
    void discardRemainingClones(MinecraftServer server) {
        if (server == null) return;
        for (ServerWorld world : server.getWorlds()) {
            for (var entity : world.iterateEntities()) {
                if (!(entity instanceof MobEntity mob)) continue;
                boolean ownedClone = SummonSystem.hasCategory(mob, CAT_CLONE);
                if (!ownedClone) {
                    for (String tag : mob.getCommandTags()) {
                        if (tag.startsWith(CLONE_OWNER_TAG_PREFIX)) {
                            ownedClone = true;
                            break;
                        }
                    }
                }
                if (ownedClone) {
                    SummonSystem.untrack(mob.getUuid());
                    if (!mob.isRemoved()) mob.discard();
                }
            }
        }
    }
}
