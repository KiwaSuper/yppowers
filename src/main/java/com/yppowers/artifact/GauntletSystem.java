package com.yppowers.artifact;

import com.yppowers.YPPowersMod;
import com.yppowers.config.ArtifactConfig;
import com.yppowers.config.YPConfig;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.PowerId;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.VfxSystem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

import java.util.UUID;

/**
 * Clean Gauntlet of Darkness subsystem:
 * <ul>
 *   <li>Passive Darkness aura marks nearby monsters as Blackened, buffing them and preventing them from targeting the bearer or allies.</li>
 *   <li>Grants outgoing melee damage bonus while carried in hand.</li>
 *   <li>Power-copy ritual: right-clicking the Gauntlet while looking at another powered player reveals a poem hinting at the four
 *       ritual items needed to steal that player's power. The bearer must find all four items, then slay the target while carrying
 *       them all. Only then does the Gauntlet allow the bearer to copy the power.</li>
 * </ul>
 */
public final class GauntletSystem {
    public static final String BLACKENED_MOB_TAG = "yppowers_gauntlet_darkness_blackened";
    private static final String GAUNTLET_COPY_COOLDOWN_KEY = "gauntlet_copy_power";

    private GauntletSystem() {}

    public static boolean hasGauntlet(ServerPlayerEntity player) {
        if (player == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (ArtifactSpawnSystem.isGauntlet(stack) && ArtifactSpawnSystem.isCurrentGeneration(server, stack)) return true;
        }
        return false;
    }

    public static boolean isHoldingGauntlet(ServerPlayerEntity player) {
        if (player == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        ItemStack main = player.getMainHandStack();
        ItemStack off = player.getOffHandStack();
        return (ArtifactSpawnSystem.isGauntlet(main) && ArtifactSpawnSystem.isCurrentGeneration(server, main))
                || (ArtifactSpawnSystem.isGauntlet(off) && ArtifactSpawnSystem.isCurrentGeneration(server, off));
    }

    /** True if the bearer has the gauntlet anywhere in their inventory. */
    public static boolean carriesGauntlet(ServerPlayerEntity player) {
        return hasGauntlet(player);
    }

    public static boolean isBlackened(MobEntity mob) {
        return mob != null && mob.getCommandTags().contains(BLACKENED_MOB_TAG);
    }

    public static boolean shouldMobIgnoreBearer(ServerPlayerEntity player, MobEntity mob) {
        if (player == null || mob == null || !isBlackened(mob)) return false;
        if (hasGauntlet(player)) return true;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        AllianceSystem alliances = AllianceSystem.get(server);
        for (ServerPlayerEntity bearer : server.getPlayerManager().getPlayerList()) {
            if (hasGauntlet(bearer) && alliances.isAlly(bearer, player)) return true;
        }
        return false;
    }

    public static float modifyOutgoingDamage(ServerPlayerEntity attacker, float amount) {
        if (attacker == null || !CombatUtil.isVanillaMeleeActive(attacker.getUuid())) return amount;
        if (!isHoldingGauntlet(attacker)) return amount;
        return (float) (amount * YPConfig.get().artifacts.gauntletDamageBonusMultiplier);
    }

    /**
     * Gauntlet of Darkness right-click ability: the power-copy ritual.
     * <p>
     * When looking at a powered player whose power is not yet unlocked, reveals a poem hinting at the four ritual items and
     * reports how many the bearer currently carries. When looking at a powered player whose power <em>is</i> unlocked, copies
     * it from that target.
     */
    public static ActionResult onUseGauntletCopy(ServerPlayerEntity player, Hand hand) {
        if (player == null || !player.isAlive() || player.isSpectator()) return ActionResult.PASS;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return ActionResult.PASS;
        ArtifactConfig cfg = YPConfig.get().artifacts;
        if (!cfg.gauntletCopyEnabled) return ActionResult.PASS;
        if (GraceSystem.isActive(server)) {
            player.sendMessage(Text.literal("The Gauntlet of Darkness is dormant during the grace period.")
                    .formatted(Formatting.RED), true);
            return ActionResult.FAIL;
        }

        if (!(player.getEntityWorld() instanceof ServerWorld world)) return ActionResult.PASS;

        UUID id = player.getUuid();
        GauntletCopyStore store = GauntletCopyStore.get(server);
        ServerPlayerEntity target = findLookedAtPlayer(world, player, cfg.gauntletCopyRange);

        if (target != null) {
            PowerId targetPower = PlayerDataStore.get(server).getPowerId(target.getUuid());
            if (targetPower == null) {
                player.sendMessage(Text.literal("The Gauntlet senses no power within them to steal.")
                        .formatted(Formatting.YELLOW), true);
                return ActionResult.FAIL;
            }

            GauntletCopyRecipe recipe = GauntletCopyRecipes.get(targetPower);
            if (recipe == null) {
                player.sendMessage(Text.literal("The Gauntlet knows no ritual for that power.")
                        .formatted(Formatting.YELLOW), true);
                return ActionResult.FAIL;
            }

            // Update what the bearer currently carries of this target's ritual items.
            syncFoundItems(server, player, target, recipe);

            if (store.isUnlocked(id, targetPower)) {
                // Ritual complete: steal the power.
                return performCopy(server, player, store, target, targetPower, cfg);
            }

            // Not yet earned: reveal the poem guide (gauntlet required to see it).
            showPoem(player, recipe, store.getHunt(id, target.getUuid()));
            return ActionResult.SUCCESS;
        }

        // No target in sight: if the bearer has unlocked any power, offer to copy the nearest bearer of it.
        PowerId nearest = nearestUnlockedPowerTarget(server, player, store, id, cfg.gauntletCopyRange);
        if (nearest != null) {
            ServerPlayerEntity donor = nearestPowerBearer(server, player, nearest, cfg.gauntletCopyRange);
            if (donor != null) {
                return performCopy(server, player, store, donor, nearest, cfg);
            }
        }

        player.sendMessage(Text.literal("Look at the player whose power you wish to claim. The Gauntlet will whisper its price.")
                .formatted(Formatting.DARK_PURPLE, Formatting.ITALIC), false);
        return ActionResult.FAIL;
    }

    /** Copy a power from a donor to the bearer, completing the ritual for that target. */
    private static ActionResult performCopy(
            MinecraftServer server, ServerPlayerEntity player, GauntletCopyStore store,
            ServerPlayerEntity donor, PowerId power, ArtifactConfig cfg
    ) {
        UUID id = player.getUuid();
        CooldownSystem cds = CooldownSystem.get(server);
        int remaining = cds.getRemaining(id, GAUNTLET_COPY_COOLDOWN_KEY);
        if (remaining > 0) {
            player.sendMessage(Text.literal("Gauntlet power copy recharging: " + CooldownSystem.formatSeconds(remaining))
                    .formatted(Formatting.YELLOW), true);
            return ActionResult.FAIL;
        }

        double cost = cfg.gauntletCopyEnergyCost;
        if (cost > 0.0 && !EnergySystem.get(server).trySpend(player, cost, "Gauntlet of Darkness Power Copy")) {
            return ActionResult.FAIL;
        }

        PlayerDataStore.get(server).assignPower(player, power);
        store.clearHunt(id, donor.getUuid());
        cds.set(id, GAUNTLET_COPY_COOLDOWN_KEY, cfg.gauntletCopyCooldownSeconds * 20, false);

        ServerWorld world = player.getEntityWorld();
        VfxSystem.risingHelix(world, ParticleTypes.TOTEM_OF_UNDYING, player.getEntityPos(), 1.0f, 2.0f, 20);
        world.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                SoundCategory.PLAYERS, 1.0f, 1.0f);
        player.sendMessage(Text.literal("The Gauntlet of Darkness drinks deep -- you now wield "
                + power.displayName() + ", taken from " + donor.getName().getString() + ".")
                .formatted(Formatting.DARK_PURPLE, Formatting.BOLD), false);
        return ActionResult.SUCCESS;
    }

    /** Reveal the poem hint and current ritual progress to the gauntlet bearer. */
    private static void showPoem(ServerPlayerEntity player, GauntletCopyRecipe recipe, GauntletCopyStore.Hunt hunt) {
        int found = hunt == null ? 0 : hunt.foundCount();
        boolean killed = hunt != null && hunt.killed();
        StringBuilder lines = new StringBuilder();
        lines.append("The Gauntlet whispers for ").append(recipe.power().displayName()).append(":\n");
        for (String line : recipe.poem()) {
            lines.append("  ").append(line).append("\n");
        }
        lines.append("Items found: ").append(found).append("/4");
        if (killed) lines.append("  •  Target slain while carrying all four.");
        else if (found == 4) lines.append("  •  All four items in hand -- now slay them.");
        player.sendMessage(Text.literal(lines.toString())
                .formatted(Formatting.DARK_PURPLE, Formatting.ITALIC), false);
    }

    /** Scan the bearer's inventory and mark which of the target's ritual items they currently hold. */
    private static void syncFoundItems(MinecraftServer server, ServerPlayerEntity bearer,
                                       ServerPlayerEntity target, GauntletCopyRecipe recipe) {
        GauntletCopyStore store = GauntletCopyStore.get(server);
        GauntletCopyStore.Hunt hunt = store.getHunt(bearer.getUuid(), target.getUuid());
        PlayerInventory inv = bearer.getInventory();
        boolean changed = false;
        for (int i = 0; i < recipe.itemCount(); i++) {
            boolean has = false;
            for (int slot = 0; slot < inv.size(); slot++) {
                ItemStack stack = inv.getStack(slot);
                if (!stack.isEmpty() && stack.isOf(recipe.items().get(i))) {
                    has = true;
                    break;
                }
            }
            if (has && (hunt.found & (1 << i)) == 0) {
                hunt.found |= (1 << i);
                changed = true;
            }
        }
        if (changed) store.markDirty();
    }

    /** Find the nearest player the bearer is looking at within range. */
    private static ServerPlayerEntity findLookedAtPlayer(ServerWorld world, ServerPlayerEntity player, double range) {
        Vec3d start = player.getEyePos();
        Vec3d direction = player.getRotationVec(1.0f).normalize();
        Vec3d end = start.add(direction.multiply(range));
        HitResult hit = world.raycast(new RaycastContext(start, end, ShapeType.COLLIDER, FluidHandling.NONE, player));
        if (hit.getType() == HitResult.Type.ENTITY && hit instanceof EntityHitResult ehit) {
            Entity target = ehit.getEntity();
            if (target instanceof ServerPlayerEntity targetPlayer
                    && targetPlayer != player && targetPlayer.isAlive()
                    && !targetPlayer.isSpectator() && !targetPlayer.isCreative()) {
                return targetPlayer;
            }
        }
        return null;
    }

    /** Any power the bearer has unlocked, for which a donor is nearby. */
    private static PowerId nearestUnlockedPowerTarget(
            MinecraftServer server, ServerPlayerEntity player, GauntletCopyStore store, UUID bearer, double range
    ) {
        double best = range * range;
        PowerId bestPower = null;
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == player || !other.isAlive() || other.isSpectator() || other.isCreative()) continue;
            if (other.getEntityWorld() != player.getEntityWorld()) continue;
            if (player.squaredDistanceTo(other) > best) continue;
            PowerId pid = PlayerDataStore.get(server).getPowerId(other.getUuid());
            if (pid != null && store.isUnlocked(bearer, pid)) {
                best = player.squaredDistanceTo(other);
                bestPower = pid;
            }
        }
        return bestPower;
    }

    private static ServerPlayerEntity nearestPowerBearer(
            MinecraftServer server, ServerPlayerEntity player, PowerId power, double range
    ) {
        ServerPlayerEntity best = null;
        double bestDist = range * range;
        for (ServerPlayerEntity other : server.getPlayerManager().getPlayerList()) {
            if (other == player || !other.isAlive() || other.isSpectator() || other.isCreative()) continue;
            if (other.getEntityWorld() != player.getEntityWorld()) continue;
            if (PlayerDataStore.get(server).getPowerId(other.getUuid()) != power) continue;
            double d = player.squaredDistanceTo(other);
            if (d < bestDist) {
                bestDist = d;
                best = other;
            }
        }
        return best;
    }

    /**
     * Kill hook: when a gauntlet-bearer slays a player while carrying all four of that victim's ritual items,
     * the ritual is complete and the bearer earns the right to copy that power.
     */
    public static void onPlayerKilled(ServerPlayerEntity killer, ServerPlayerEntity victim) {
        if (killer == null || victim == null || killer == victim) return;
        MinecraftServer server = killer.getEntityWorld().getServer();
        if (server == null) return;
        if (!carriesGauntlet(killer)) return;
        ArtifactConfig cfg = YPConfig.get().artifacts;
        if (!cfg.gauntletCopyEnabled) return;

        PowerId victimPower = PlayerDataStore.get(server).getPowerId(victim.getUuid());
        if (victimPower == null) return;
        GauntletCopyRecipe recipe = GauntletCopyRecipes.get(victimPower);
        if (recipe == null) return;

        // Must carry all four ritual items at the moment of the kill.
        boolean allFour = true;
        for (Item item : recipe.items()) {
            if (!hasItem(killer, item)) {
                allFour = false;
                break;
            }
        }
        if (!allFour) return;

        GauntletCopyStore store = GauntletCopyStore.get(server);
        store.markKilled(killer.getUuid(), victim.getUuid());
        if (store.getHunt(killer.getUuid(), victim.getUuid()).complete()) {
            store.unlock(killer.getUuid(), victimPower);
            killer.sendMessage(Text.literal("The Gauntlet of Darkness has claimed "
                    + victimPower.displayName() + " from " + victim.getName().getString() + "."
                    + " Right-click the Gauntlet to make it yours.")
                    .formatted(Formatting.DARK_PURPLE, Formatting.BOLD), false);
        }
    }

    private static boolean hasItem(ServerPlayerEntity player, net.minecraft.item.Item item) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) return true;
        }
        return false;
    }

    public static void serverTick(MinecraftServer server) {
        if (server == null || server.getTicks() % 10 != 0) return;
        ArtifactConfig cfg = YPConfig.get().artifacts;
        boolean grace = GraceSystem.isActive(server);
        double r = cfg.gauntletInfluenceRadius;

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator() || !hasGauntlet(player)) continue;
            if (!(player.getEntityWorld() instanceof ServerWorld world)) continue;

            VfxSystem.burst(world, "soul", ParticleTypes.SMOKE, player.getEntityPos().add(0, 0.9, 0), 3, 0.4, 0.02);
            if (grace) continue;

            Box box = player.getBoundingBox().expand(r);
            int affected = 0;
            for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, box,
                    m -> m.isAlive() && m instanceof Monster && SummonSystem.getOwnerUuid(m) == null)) {
                if (affected >= cfg.gauntletMaxBlackenedMobsPerTick) break;
                if (mob.squaredDistanceTo(player) > r * r) continue;
                mob.addCommandTag(BLACKENED_MOB_TAG);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 60, 0, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 60, 0, false, false));
                if (mob.getTarget() instanceof ServerPlayerEntity target && shouldMobIgnoreBearer(target, mob)) {
                    mob.setTarget(null);
                }
                affected++;
            }
        }
    }
}
