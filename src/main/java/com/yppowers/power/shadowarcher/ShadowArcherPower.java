package com.yppowers.power.shadowarcher;

import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.item.YPItems;
import com.yppowers.mixin.EntityVelocityAccessor;
import com.yppowers.network.YPNetworking;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.CombatUtil;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import com.yppowers.system.TestModeSystem;
import com.yppowers.system.VfxSystem;
import com.yppowers.system.SoulboundItemSystem;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Shadow Archer: unlockable special arrows (B), searchable mob morph menu (V),
 * mob disguise with flight/aquatic/climbing/strider traits and G/H/R morph abilities.
 */
public final class ShadowArcherPower extends Power {
    private static final String CD_MORPH = "shadow_archer_morph";
    private static final String CD_MORPH_PRIMARY = "shadow_archer_morph_g";
    private static final String CD_MORPH_SECONDARY = "shadow_archer_morph_h";
    private static final String CD_ARROW_SWAP = "shadow_archer_arrow_swap";
    private static final String NBT_KILLS = "MobKills";
    private static final String DUSKFALL_TAG = "shadow_archer_duskfall";
    public static final String DISGUISE_TAG = "yppowers_morph_disguise";

    private static final class ActiveMorph {
        final MorphRegistry.MorphProfile profile;
        final Entity disguise;
        ActiveMorph(MorphRegistry.MorphProfile profile, Entity disguise) {
            this.profile = profile;
            this.disguise = disguise;
        }
    }

    private static final int DOMINION_CAP = 16;
    private static final double DOMINION_LEASH_SQ = 48.0 * 48.0;
    private static final int RIDE_COOLDOWN_TICKS = 40;
    private static final Map<UUID, ActiveMorph> ACTIVE_MORPHS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<UUID, Set<UUID>> DOMINION_MOBS = new java.util.concurrent.ConcurrentHashMap<>();

    private final SpecialArrowHandler arrowHandler = new SpecialArrowHandler();

    public static boolean isMorphed(UUID playerId) {
        return playerId != null && ACTIVE_MORPHS.containsKey(playerId);
    }

    public ShadowArcherPower() {
        YPNetworking.setMorphRequestHandler(this::handleMorphRequest);
    }

    @Override
    public PowerId id() {
        return PowerId.SHADOW_ARCHER;
    }

    @Override
    public boolean hasActiveAwakening() {
        return true;
    }

    @Override
    public boolean hasPassiveAwakening() {
        return true;
    }

    @Override
    public boolean shouldMobIgnore(ServerPlayerEntity player, MobEntity mob) {
        if (player == null || mob == null || player.getEntityWorld().getServer() == null) return false;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (GraceSystem.isActive(server)) return false;
        UUID mobId = mob.getUuid();
        Set<UUID> own = DOMINION_MOBS.get(player.getUuid());
        if (own != null && own.contains(mobId)) return true;
        AllianceSystem alliances = AllianceSystem.get(server);
        for (Map.Entry<UUID, Set<UUID>> entry : DOMINION_MOBS.entrySet()) {
            if (entry.getValue().contains(mobId) && alliances.areAllied(entry.getKey(), player.getUuid())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBossMob(MobEntity mob) {
        return mob instanceof EnderDragonEntity
                || mob instanceof WitherEntity
                || mob instanceof WardenEntity
                || mob instanceof ElderGuardianEntity;
    }

    @Override
    public void onAwakeningTick(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        if (GraceSystem.isActive(world.getServer())) {
            releaseDominion(player);
            return;
        }
        Set<UUID> recruited = DOMINION_MOBS.computeIfAbsent(player.getUuid(), k -> new HashSet<>());
        // Maintain existing recruited mobs (prune dimension changes/dead/far mobs, prevent friendly fire, assist owner)
        LivingEntity ownerTarget = player.getAttacking() != null ? player.getAttacking() : player.getAttacker();
        var it = recruited.iterator();
        while (it.hasNext()) {
            Entity ent = world.getEntity(it.next());
            if (!(ent instanceof MobEntity mob) || !mob.isAlive() || mob.isRemoved() || mob.getEntityWorld() != world) {
                it.remove();
                continue;
            }
            double distSq = mob.squaredDistanceTo(player);
            if (distSq > DOMINION_LEASH_SQ) {
                mob.setTarget(null);
                it.remove();
                continue;
            }
            if (mob.getTarget() != null && !CombatUtil.canHarm(player, mob.getTarget())) {
                mob.setTarget(null);
            }
            if (mob.getTarget() == null && ownerTarget != null && ownerTarget.isAlive() && CombatUtil.canHarm(player, ownerTarget)) {
                mob.setTarget(ownerTarget);
            }
            if (distSq > 100.0 && mob.getTarget() == null) {
                mob.getNavigation().startMovingTo(player, 1.15);
            }
        }
        // Recruit up to 16 total nearby non-boss mobs every 20 ticks within 32 blocks
        if (world.getServer().getTicks() % 20 != 0 || recruited.size() >= DOMINION_CAP) return;
        Box area = player.getBoundingBox().expand(32.0);
        for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, area, Entity::isAlive)) {
            if (recruited.size() >= DOMINION_CAP) break;
            if (isBossMob(mob)) continue;
            if (mob instanceof TameableEntity || mob instanceof AbstractHorseEntity) continue;
            if (recruited.contains(mob.getUuid())) continue;
            if (mob.getCommandTags().contains(DISGUISE_TAG)) continue;
            if (ACTIVE_MORPHS.values().stream().anyMatch(m -> m.disguise == mob)) continue;
            if (SummonSystem.getOwnerUuid(mob) != null) continue;
            if (mob.getTarget() != null && !CombatUtil.canHarm(player, mob.getTarget())) {
                mob.setTarget(null);
            }
            recruited.add(mob.getUuid());
        }
    }

    private void releaseDominion(ServerPlayerEntity player) {
        Set<UUID> recruited = DOMINION_MOBS.remove(player.getUuid());
        if (recruited == null || !(player.getEntityWorld() instanceof ServerWorld world)) return;
        for (UUID mobId : recruited) {
            if (world.getEntity(mobId) instanceof MobEntity mob) {
                mob.setTarget(null);
            }
        }
    }

    @Override
    public void onAwakeningActivate(ServerPlayerEntity player) {
        mountLookedAtMob(player);
    }

    private void mountLookedAtMob(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        if (isMorphed(player.getUuid())) {
            player.sendMessage(Text.literal("Return to human form before riding a mob.").formatted(Formatting.YELLOW), true);
            return;
        }
        double range = 16.0;
        Vec3d start = player.getEyePos();
        Vec3d look = player.getRotationVector();
        Vec3d end = start.add(look.x * range, look.y * range, look.z * range);
        HitResult hit = player.raycast(range, 0.0f, false);
        double maxDist = hit.getType() == HitResult.Type.MISS
                ? range * range
                : start.squaredDistanceTo(hit.getPos());
        Box search = player.getBoundingBox().stretch(look.x * range, look.y * range, look.z * range).expand(2.0);
        MobEntity best = null;
        double bestDistance = maxDist;
        MinecraftServer server = world.getServer();
        AllianceSystem alliances = AllianceSystem.get(server);
        for (MobEntity mob : world.getEntitiesByClass(MobEntity.class, search,
                e -> e.isAlive() && !e.isRemoved())) {
            if (isBossMob(mob) || mob.getCommandTags().contains(DISGUISE_TAG) || mob.hasPassengers()) continue;
            if (ACTIVE_MORPHS.values().stream().anyMatch(m -> m.disguise == mob)) continue;
            UUID ownerId = SummonSystem.getOwnerUuid(mob);
            if (ownerId != null && !SummonSystem.isRogue(mob) && !alliances.areAllied(ownerId, player.getUuid())) {
                continue;
            }
            Box mobBox = mob.getBoundingBox().expand(0.5);
            if (mobBox.getAverageSideLength() <= 0.0) continue;
            var boxHit = mobBox.raycast(start, end);
            if (boxHit.isEmpty()) continue;
            double distance = start.squaredDistanceTo(boxHit.get());
            if (distance > maxDist) continue;
            if (distance < bestDistance) { bestDistance = distance; best = mob; }
        }
        if (best == null) {
            player.sendMessage(Text.literal("Look directly at a valid non-boss mob to ride it.").formatted(Formatting.RED), true);
            return;
        }
        if (player.isSneaking()) player.setSneaking(false);
        if (!player.startRiding(best)) {
            player.sendMessage(Text.literal("That mob cannot carry a rider.").formatted(Formatting.RED), true);
            return;
        }
        if (!TestModeSystem.isEnabled(player.getUuid())) {
            CooldownSystem.get(server).set(player.getUuid(), awakeningCooldownKey(), RIDE_COOLDOWN_TICKS);
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENTITY_HORSE_SADDLE, SoundCategory.PLAYERS, 0.9f, 1.0f);
        player.sendMessage(Text.literal("Riding " + best.getName().getString() + ". Press sneak to dismount.")
                .formatted(Formatting.AQUA, Formatting.BOLD), true);
    }

    @Override
    public List<AbilitySpec> hudAbilities(ServerPlayerEntity player) {
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph != null) {
            return List.of(
                    AbilitySpec.active(AbilitySlot.PRIMARY, morph.profile.primaryDesc(), CD_MORPH_PRIMARY),
                    AbilitySpec.utility(AbilitySlot.PRIMARY_ALT, "Unmorph"),
                    AbilitySpec.active(AbilitySlot.SECONDARY, morph.profile.secondaryDesc(), CD_MORPH_SECONDARY),
                    AbilitySpec.active(AbilitySlot.SECONDARY_ALT, "Arrow Swap", CD_ARROW_SWAP),
                    AbilitySpec.active(AbilitySlot.ULTIMATE, "Morph Menu", CD_MORPH)
            );
        }
        return List.of(
                AbilitySpec.utility(AbilitySlot.PRIMARY, "Cycle Arrow"),
                AbilitySpec.toggle(AbilitySlot.PRIMARY_ALT, "Spec. Arrows"),
                AbilitySpec.active(AbilitySlot.SECONDARY, "Arrow Swap", CD_ARROW_SWAP),
                AbilitySpec.utility(AbilitySlot.SECONDARY_ALT, "Bow Mode"),
                AbilitySpec.active(AbilitySlot.ULTIMATE, "Morph Menu", CD_MORPH)
        );
    }

    @Override
    public boolean isToggleActive(ServerPlayerEntity player, AbilitySlot slot) {
        return !ACTIVE_MORPHS.containsKey(player.getUuid())
                && slot == AbilitySlot.PRIMARY_ALT
                && arrowHandler.isSpecialArrowsEnabled(player.getUuid());
    }

    @Override
    public String hudStatusChip(ServerPlayerEntity player) {
        String arrow = (arrowHandler.isSpecialArrowsEnabled(player.getUuid()) ? "" : "[OFF] ")
                + arrowHandler.getSelected(player).displayName();
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        return morph != null ? morph.profile.displayName() + " • " + arrow : arrow;
    }

    @Override
    public boolean supportsSlot(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT
                || slot == AbilitySlot.SECONDARY || slot == AbilitySlot.SECONDARY_ALT
                || slot == AbilitySlot.ULTIMATE;
    }

    @Override
    public double energyCost(ServerPlayerEntity player, AbilitySlot slot) {
        boolean morphed = ACTIVE_MORPHS.containsKey(player.getUuid());
        if (slot == AbilitySlot.PRIMARY_ALT || slot == AbilitySlot.ULTIMATE) return 0.0;
        if (!morphed && (slot == AbilitySlot.PRIMARY || slot == AbilitySlot.SECONDARY_ALT)) return 0.0;
        return super.energyCost(player, slot);
    }

    @Override
    public boolean isCancelOrDeactivateAction(ServerPlayerEntity player, AbilitySlot slot) {
        return slot == AbilitySlot.PRIMARY_ALT && ACTIVE_MORPHS.containsKey(player.getUuid());
    }

    @Override
    public boolean canActivate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        CooldownSystem cds = CooldownSystem.get(server);
        boolean morphed = ACTIVE_MORPHS.containsKey(player.getUuid());
        return switch (slot) {
            case PRIMARY -> {
                if (!morphed) yield true;
                if (!cds.checkReady(player, CD_MORPH_PRIMARY, "Morph Ability")) yield false;
                ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
                if (morph != null && "minecraft:enderman".equals(morph.profile.entityId())
                        && findEndermanTeleportDest(player) == null) {
                    player.sendMessage(Text.literal("Enderman teleport destination is obstructed!").formatted(Formatting.RED), true);
                    yield false;
                }
                yield true;
            }
            case PRIMARY_ALT -> true;
            case SECONDARY -> morphed
                    ? cds.checkReady(player, CD_MORPH_SECONDARY, "Morph Secondary")
                    : (cds.checkReady(player, CD_ARROW_SWAP, "Arrow Swap") && arrowHandler.canSwapWithLatestArrow(player));
            case SECONDARY_ALT -> !morphed
                    || (cds.checkReady(player, CD_ARROW_SWAP, "Arrow Swap") && arrowHandler.canSwapWithLatestArrow(player));
            case ULTIMATE -> true;
            default -> false;
        };
    }

    @Override
    public void activate(ServerPlayerEntity player, AbilitySlot slot) {
        MinecraftServer server = player.getEntityWorld().getServer();
        boolean morphed = ACTIVE_MORPHS.containsKey(player.getUuid());
        switch (slot) {
            case PRIMARY -> {
                if (morphed) useMorphAbility(player, true);
                else arrowHandler.cycleArrow(player);
            }
            case PRIMARY_ALT -> {
                if (morphed) clearMorph(player, true);
                else arrowHandler.toggleSpecialArrows(player);
            }
            case SECONDARY -> {
                if (morphed) {
                    useMorphAbility(player, false);
                } else if (arrowHandler.swapWithLatestArrow(player) && server != null) {
                    CooldownSystem.get(server).set(player.getUuid(), CD_ARROW_SWAP, 120);
                }
            }
            case SECONDARY_ALT -> {
                if (morphed) {
                    if (arrowHandler.swapWithLatestArrow(player) && server != null) {
                        CooldownSystem.get(server).set(player.getUuid(), CD_ARROW_SWAP, 120);
                    }
                } else {
                    cycleBowMode(player);
                }
            }
            default -> {}
        }
    }

    private void cycleBowMode(ServerPlayerEntity player) {
        String label = arrowHandler.cycleBowMode(player);
        player.sendMessage(Text.literal("Shadow Bow Mode: " + label + " (applied to fired arrows)")
                .formatted(Formatting.LIGHT_PURPLE), true);
    }

    private void handleMorphRequest(ServerPlayerEntity player, String requestedMobId) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null || !PlayerDataStore.get(server).hasPower(player, PowerId.SHADOW_ARCHER)) return;
        if (requestedMobId == null || requestedMobId.isBlank() || "human".equalsIgnoreCase(requestedMobId)) {
            clearMorph(player, true);
            return;
        }
        Set<String> kills = getKilledMobs(player);
        if (!kills.contains(requestedMobId)) {
            player.sendMessage(Text.literal("Kill a " + requestedMobId + " first to unlock this morph!").formatted(Formatting.RED), true);
            return;
        }
        CooldownSystem cds = CooldownSystem.get(server);
        if (!TestModeSystem.isEnabled(player.getUuid()) && !cds.checkReady(player, CD_MORPH, "Morph")) return;

        MorphRegistry.MorphProfile profile = MorphRegistry.get(requestedMobId);
        if (profile == null) return;
        boolean testMode = TestModeSystem.isEnabled(player.getUuid());
        if (applyMorph(player, profile) && !testMode) {
            cds.set(player.getUuid(), CD_MORPH, YPConfig.get().powers.shadowArcher.morphCooldownTicks);
        }
    }

    private boolean applyMorph(ServerPlayerEntity player, MorphRegistry.MorphProfile profile) {
        player.stopRiding();
        clearMorph(player, false);
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return false;
        Identifier id = Identifier.tryParse(profile.entityId());
        if (id == null || !Registries.ENTITY_TYPE.containsId(id)) return false;
        // EnderDragonEntity ignores setAiDisabled(true) and destroys world blocks; use safe Phantom disguise proxy
        EntityType<?> type = "minecraft:ender_dragon".equals(profile.entityId())
                ? EntityType.PHANTOM : Registries.ENTITY_TYPE.get(id);
        Entity disguise = type.create(world, SpawnReason.TRIGGERED);
        if (disguise == null) return false;

        disguise.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
        disguise.setInvulnerable(true);
        disguise.setSilent(true);
        disguise.setNoGravity(true);
        disguise.addCommandTag(DISGUISE_TAG);
        if (disguise instanceof MobEntity mob) mob.setAiDisabled(true);
        world.spawnEntity(disguise);

        ACTIVE_MORPHS.put(player.getUuid(), new ActiveMorph(profile, disguise));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));

        if (profile.canFly()) {
            FlightSystem.grant(player, FlightSystem.Source.SHADOW_ARCHER_MORPH);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().setFlySpeed(profile.flightSpeed());
                player.sendAbilitiesUpdate();
            }
        }

        YPNetworking.sendMorphView(player, true, disguise.getId(), profile.eyeHeight(), profile.entityHeight(), profile.entityId());
        VfxSystem.burst(world, ParticleTypes.PORTAL, player.getEntityPos().add(0, 1.0, 0), 26, 0.6, 0.12);
        VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, SoundCategory.PLAYERS, 1.0f, 1.2f);
        player.sendMessage(Text.literal("Morphed into " + profile.displayName() + "!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), true);
        return true;
    }

    private void clearMorph(ServerPlayerEntity player, boolean notify) {
        ActiveMorph old = ACTIVE_MORPHS.remove(player.getUuid());
        if (old != null) {
            if (old.disguise != null && !old.disguise.isRemoved()) old.disguise.discard();
            player.removeStatusEffect(StatusEffects.INVISIBILITY);
            if (old.profile.canFly()) {
                FlightSystem.revoke(player, FlightSystem.Source.SHADOW_ARCHER_MORPH);
                if (!player.isCreative() && !player.isSpectator()) {
                    player.getAbilities().setFlySpeed(0.05f);
                    player.sendAbilitiesUpdate();
                }
            }
            YPNetworking.sendMorphView(player, false, -1, 1.62f, 1.8f, "");
            if (notify) player.sendMessage(Text.literal("Returned to human form.").formatted(Formatting.GRAY), true);
        }
    }

    private void useMorphAbility(ServerPlayerEntity player, boolean primary) {
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph == null || !(player.getEntityWorld() instanceof ServerWorld world) || world.getServer() == null) return;
        String id = morph.profile.entityId();
        Vec3d look = CombatUtil.safeLook(player);
        CooldownSystem cds = CooldownSystem.get(world.getServer());

        if (primary) {
            switch (id) {
                case "minecraft:blaze", "minecraft:ghast" -> {
                    boolean isGhast = id.equals("minecraft:ghast");
                    FireballEntity fb = new FireballEntity(world, player, look.multiply(0.1), 0) {
                        @Override
                        protected void onEntityHit(net.minecraft.util.hit.EntityHitResult entityHitResult) {
                            if (this.getEntityWorld() instanceof ServerWorld sw) {
                                detonateMorphFireball(sw, this, entityHitResult.getEntity(), isGhast);
                            }
                        }

                        @Override
                        protected void onCollision(HitResult hitResult) {
                            if (!(this.getEntityWorld() instanceof ServerWorld sw)) {
                                super.onCollision(hitResult);
                                return;
                            }
                            if (hitResult.getType() == HitResult.Type.ENTITY) {
                                onEntityHit((net.minecraft.util.hit.EntityHitResult) hitResult);
                                return;
                            }
                            detonateMorphFireball(sw, this, null, isGhast);
                        }
                    };
                    fb.setPosition(player.getEyePos().add(look.multiply(1.4)));
                    fb.setVelocity(look.multiply(1.7));
                    world.spawnEntity(fb);
                    VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS, 1.0f, 1.1f);
                }
                case "minecraft:enderman" -> {
                    Vec3d dest = findEndermanTeleportDest(player);
                    if (dest != null) {
                        player.requestTeleport(dest.x, dest.y, dest.z);
                        VfxSystem.burst(world, ParticleTypes.PORTAL, dest, 20, 0.5, 0.1);
                        VfxSystem.playSound(world, dest, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 1.0f, 1.0f);
                    }
                }
                case "minecraft:creeper" -> {
                    Box area = player.getBoundingBox().expand(4.5);
                    for (LivingEntity t : world.getEntitiesByClass(LivingEntity.class, area, e -> CombatUtil.canHarm(player, e))) {
                        if (t.getEntityPos().distanceTo(player.getEntityPos()) <= 4.5) {
                            t.damage(world, world.getDamageSources().indirectMagic(player, player), 10.0f);
                        }
                    }
                    VfxSystem.flash(world, player.getEntityPos().add(0, 1.0, 0));
                    VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.3f, 1.0f);
                }
                case "minecraft:warden" -> {
                    Vec3d eye = player.getEyePos();
                    VfxSystem.beam(world, ParticleTypes.SONIC_BOOM, eye, eye.add(look.multiply(18.0)), 14);
                    Box box = player.getBoundingBox().stretch(look.multiply(18.0)).expand(1.75);
                    for (LivingEntity t : world.getEntitiesByClass(LivingEntity.class, box, e -> CombatUtil.canHarm(player, e))) {
                        Vec3d rel = t.getBoundingBox().getCenter().subtract(eye);
                        double proj = rel.dotProduct(look);
                        if (proj < 0.0 || proj > 18.0) continue;
                        if (eye.add(look.multiply(proj)).squaredDistanceTo(t.getBoundingBox().getCenter()) <= 1.75 * 1.75) {
                            t.damage(world, world.getDamageSources().sonicBoom(player), 12.0f);
                        }
                    }
                    VfxSystem.playSound(world, player.getEntityPos(), SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.4f, 1.0f);
                }
                default -> {
                    player.setVelocity(look.x * 1.5, Math.max(0.4, look.y * 1.3), look.z * 1.5);
                    ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
                    VfxSystem.burst(world, ParticleTypes.CLOUD, player.getEntityPos(), 10, 0.3, 0.08);
                }
            }
            cds.set(player.getUuid(), CD_MORPH_PRIMARY, 100);
        } else {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 1));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 0));
            VfxSystem.ring(world, ParticleTypes.PORTAL, player.getEntityPos().add(0, 0.4, 0), 2.5, 20, 0.04);
            cds.set(player.getUuid(), CD_MORPH_SECONDARY, 160);
        }
    }

    private static Vec3d findEndermanTeleportDest(ServerPlayerEntity player) {
        if (!(player.getEntityWorld() instanceof ServerWorld world)) return null;
        Vec3d look = CombatUtil.safeLook(player);
        HitResult hit = player.raycast(24.0, 0.0f, false);
        Vec3d dest = hit.getPos().subtract(look.multiply(0.7));
        var bp = net.minecraft.util.math.BlockPos.ofFloored(dest);
        if (world.getWorldBorder().contains(bp)
                && world.getBlockState(bp).getCollisionShape(world, bp).isEmpty()
                && world.getBlockState(bp.up()).getCollisionShape(world, bp.up()).isEmpty()) {
            return dest;
        }
        return null;
    }

    @Override
    public ActionResult onAttackEntity(ServerPlayerEntity player, Hand hand, Entity target) {
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph != null && morph.disguise == target) {
            return ActionResult.FAIL; // never punch own disguise
        }
        return ActionResult.PASS;
    }

    @Override
    public ActionResult onUseEntity(ServerPlayerEntity player, Hand hand, Entity target) {
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph != null && morph.disguise == target) {
            return ActionResult.SUCCESS; // swallow accidental interaction with own disguise
        }
        return ActionResult.PASS;
    }

    @Override
    public boolean onArrowSpawned(ServerWorld world, PersistentProjectileEntity arrow) {
        return arrowHandler.onArrowSpawned(world, arrow);
    }

    @Override
    public boolean onProjectileCollision(ProjectileEntity projectile, HitResult hitResult) {
        return arrowHandler.onProjectileCollision(projectile, hitResult);
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        arrowHandler.serverTick(server);
        if (server.getTicks() % 20 == 0) {
            sweepUntrackedDisguises(server);
        }
    }

    private static void sweepUntrackedDisguises(MinecraftServer server) {
        Set<UUID> tracked = new HashSet<>();
        for (ActiveMorph m : ACTIVE_MORPHS.values()) {
            if (m.disguise != null) tracked.add(m.disguise.getUuid());
        }
        for (ServerWorld world : server.getWorlds()) {
            for (Entity e : world.iterateEntities()) {
                if (e.getCommandTags().contains(DISGUISE_TAG) && !tracked.contains(e.getUuid())) {
                    e.discard();
                }
            }
        }
    }

    @Override
    public void onPlayerTick(ServerPlayerEntity player) {
        if (player.getEntityWorld().getServer() != null && GraceSystem.isActive(player.getEntityWorld().getServer())) {
            releaseDominion(player);
        }
        if (player.getEntityWorld().getServer() != null && player.getEntityWorld().getServer().getTicks() % 20 == 0) {
            arrowHandler.checkInventoryUnlocks(player);
        }

        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph == null) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if ((server != null && com.yppowers.system.GraceSystem.isActive(server))
                || morph.disguise == null || morph.disguise.isRemoved()
                || morph.disguise.getEntityWorld() != player.getEntityWorld()) {
            clearMorph(player, false);
            return;
        }
        morph.disguise.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
        morph.disguise.setHeadYaw(player.getHeadYaw());
        StatusEffectInstance invis = player.getStatusEffect(StatusEffects.INVISIBILITY);
        if (invis != null && invis.getDuration() == StatusEffectInstance.INFINITE) {
            player.removeStatusEffect(StatusEffects.INVISIBILITY);
            invis = null;
        }
        if (invis == null || invis.getDuration() <= 10) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));
        }
        if (morph.profile.spiderClimb() && player.horizontalCollision
                && !player.isTouchingWater() && !player.isGliding()) {
            Vec3d vel = player.getVelocity();
            double climb = 0.28;
            if (vel.y < climb) {
                player.setVelocity(vel.x, climb, vel.z);
                ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
            }
            player.fallDistance = 0.0f;
        }
        if (morph.profile.aquatic()) {
            StatusEffectInstance wb = player.getStatusEffect(StatusEffects.WATER_BREATHING);
            if (wb == null || wb.getDuration() <= 10) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 40, 0, false, false));
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 40, 0, false, false));
            }
        }
        if (morph.profile.lavaStrider() && player.isInLava()) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 40, 0, false, false));
            player.setVelocity(player.getVelocity().x, 0.15, player.getVelocity().z);
            ((EntityVelocityAccessor) player).invokeYppowersScheduleVelocityUpdate();
        }
    }

    @Override
    public void onMobKilled(ServerPlayerEntity killer, MobEntity victim) {
        Identifier id = Registries.ENTITY_TYPE.getId(victim.getType());
        if (id == null) return;
        if (recordMobKill(killer, id.toString())) {
            YPNetworking.sendMorphCatalog(killer, getKilledMobs(killer));
            MorphRegistry.MorphProfile p = MorphRegistry.get(id.toString());
            String label = p != null ? p.displayName() : id.toString();
            killer.sendMessage(Text.literal("Morph Unlocked: " + label + " (Press V)!").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD), false);
        }
    }

    private static void detonateMorphFireball(ServerWorld world, FireballEntity fb, Entity directHit, boolean isGhast) {
        if (fb.isRemoved()) return;
        if (world.getServer() == null || com.yppowers.system.GraceSystem.isActive(world.getServer())
                || !(fb.getOwner() instanceof ServerPlayerEntity sp) || !sp.isAlive()) {
            fb.discard();
            return;
        }
        Vec3d pos = fb.getEntityPos();
        float directDmg = isGhast ? 9.0f : 6.0f;
        float splashDmg = isGhast ? 6.0f : 3.5f;
        double radius = isGhast ? 3.5 : 2.2;
        if (directHit instanceof LivingEntity living && CombatUtil.canHarm(sp, living)) {
            living.damage(world, world.getDamageSources().indirectMagic(fb, sp), directDmg);
            living.setOnFireFor(4);
        }
        Box area = fb.getBoundingBox().expand(radius);
        for (LivingEntity t : world.getEntitiesByClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (t == directHit || !CombatUtil.canHarm(sp, t)) continue;
            if (t.getEntityPos().distanceTo(pos) > radius) continue;
            t.damage(world, world.getDamageSources().indirectMagic(fb, sp), splashDmg);
            t.setOnFireFor(3);
        }
        VfxSystem.flash(world, pos);
        VfxSystem.playSound(world, pos, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.1f, 1.0f);
        fb.discard();
    }

    @Override
    public void onAssign(ServerPlayerEntity player) {
        YPNetworking.sendMorphCatalog(player, getKilledMobs(player));
        ensureDuskfall(player);
    }

    @Override
    public void onJoin(ServerPlayerEntity player) {
        YPNetworking.sendMorphCatalog(player, getKilledMobs(player));
        ensureDuskfall(player);
        ActiveMorph morph = ACTIVE_MORPHS.get(player.getUuid());
        if (morph != null && morph.disguise != null && !morph.disguise.isRemoved()) {
            StatusEffectInstance currentInvis = player.getStatusEffect(StatusEffects.INVISIBILITY);
            if (currentInvis != null && currentInvis.getDuration() == StatusEffectInstance.INFINITE) {
                player.removeStatusEffect(StatusEffects.INVISIBILITY);
                currentInvis = null;
            }
            if (currentInvis == null) {
                player.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 40, 0, false, false));
            }
            YPNetworking.sendMorphView(player, true, morph.disguise.getId(),
                    morph.profile.eyeHeight(), morph.profile.entityHeight(), morph.profile.entityId());
        } else {
            if (morph != null) clearMorph(player, false);
            StatusEffectInstance invis = player.getStatusEffect(StatusEffects.INVISIBILITY);
            if (invis != null && invis.getDuration() == StatusEffectInstance.INFINITE) {
                player.removeStatusEffect(StatusEffects.INVISIBILITY);
            }
            if (!player.isCreative() && !player.isSpectator() && player.getAbilities().getFlySpeed() != 0.05f) {
                player.getAbilities().setFlySpeed(0.05f);
                player.sendAbilitiesUpdate();
            }
            YPNetworking.sendMorphView(player, false, -1, 1.62f, 1.8f, "");
        }
    }

    @Override
    public void onRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        ensureDuskfall(newPlayer);
    }

    @Override
    public void onDisconnect(ServerPlayerEntity player) {
        releaseDominion(player);
        clearMorph(player, false);
        arrowHandler.clearPlayer(player.getUuid());
    }

    @Override
    public void onDeath(ServerPlayerEntity player) {
        releaseDominion(player);
        clearMorph(player, false);
    }

    @Override
    public void onGrimoireSuspend(ServerPlayerEntity player) {
        releaseDominion(player);
        clearMorph(player, false);
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (ACTIVE_MORPHS.containsKey(p.getUuid())) clearMorph(p, false);
        }
        for (ActiveMorph m : ACTIVE_MORPHS.values()) {
            if (m.disguise != null && !m.disguise.isRemoved()) m.disguise.discard();
        }
        ACTIVE_MORPHS.clear();
        sweepUntrackedDisguises(server);
    }

    @Override
    public void onServerStopped(MinecraftServer server) {
        DOMINION_MOBS.clear();
        ACTIVE_MORPHS.clear();
        arrowHandler.clearAll();
    }

    @Override
    public void onRemove(ServerPlayerEntity player) {
        releaseDominion(player);
        clearMorph(player, false);
        arrowHandler.clearPlayer(player.getUuid());
    }

    @Override
    public boolean shouldPreventDrop(ServerPlayerEntity player, ItemStack stack) {
        return SoulboundItemSystem.isSoulbound(stack, PowerId.SHADOW_ARCHER, DUSKFALL_TAG);
    }

    private void ensureDuskfall(ServerPlayerEntity player) {
        ItemStack stack = SoulboundItemSystem.ensureEquippedOrPresent(player, PowerId.SHADOW_ARCHER, DUSKFALL_TAG, () -> {
            ItemStack bow = new ItemStack(YPItems.DUSKFALL_BOW);
            bow.set(DataComponentTypes.CUSTOM_NAME, Text.literal("Duskfall").formatted(Formatting.LIGHT_PURPLE, Formatting.BOLD));
            bow.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
            var reg = player.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
            EnchantmentHelper.apply(bow, builder -> {
                builder.add(reg.getOrThrow(Enchantments.POWER), 5);
                builder.add(reg.getOrThrow(Enchantments.PUNCH), 2);
                builder.add(reg.getOrThrow(Enchantments.FLAME), 1);
                builder.add(reg.getOrThrow(Enchantments.UNBREAKING), 3);
                builder.add(reg.getOrThrow(Enchantments.INFINITY), 1);
            });
            return bow;
        });
        if (!stack.isEmpty()) {
            stack.set(DataComponentTypes.UNBREAKABLE, Unit.INSTANCE);
        }
    }

    private Set<String> getKilledMobs(ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return Set.of();
        NbtList list = PlayerDataStore.get(server).getPowerNbt(player.getUuid(), PowerId.SHADOW_ARCHER).getListOrEmpty(NBT_KILLS);
        Set<String> set = new HashSet<>();
        for (int i = 0; i < list.size(); i++) {
            String s = list.getString(i, "");
            if (!s.isBlank()) set.add(s);
        }
        return set;
    }

    private boolean recordMobKill(ServerPlayerEntity player, String entityId) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;
        PlayerDataStore store = PlayerDataStore.get(server);
        NbtCompound nbt = store.getPowerNbt(player.getUuid(), PowerId.SHADOW_ARCHER);
        NbtList list = nbt.getListOrEmpty(NBT_KILLS);
        for (int i = 0; i < list.size(); i++) {
            if (entityId.equals(list.getString(i, ""))) return false;
        }
        list.add(NbtString.of(entityId));
        nbt.put(NBT_KILLS, list);
        store.markDirty();
        return true;
    }
}
