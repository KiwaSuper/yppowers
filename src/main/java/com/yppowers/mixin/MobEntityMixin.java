package com.yppowers.mixin;

import com.yppowers.artifact.ArtifactSpawnSystem;
import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.system.AllianceSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.SummonSystem;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void yppowers$setTarget(LivingEntity target, CallbackInfo ci) {
        MobEntity mob = (MobEntity) (Object) this;
        if (mob.getEntityWorld().isClient()) return;
        if (target instanceof ServerPlayerEntity player && yppowers$shouldIgnore(mob, player)) {
            yppowers$clearTarget(mob);
            ci.cancel();
        } else if (target != null && yppowers$sameSide(mob, target)) {
            yppowers$clearTarget(mob);
            ci.cancel();
        }
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void yppowers$clearIgnoredTarget(CallbackInfo ci) {
        MobEntity mob = (MobEntity) (Object) this;
        if (mob.getEntityWorld().isClient()) return;
        SummonSystem.guardOrphan(mob);
        if (mob.isRemoved()) return;
        LivingEntity target = mob.getTarget();
        if (target == null) return;
        if (target instanceof ServerPlayerEntity player && yppowers$shouldIgnore(mob, player)) {
            yppowers$clearTarget(mob);
        } else if (yppowers$sameSide(mob, target)) {
            yppowers$clearTarget(mob);
        }
    }

    @Inject(method = "canGather", at = @At("HEAD"), cancellable = true)
    private void yppowers$blockArtifactGather(ServerWorld world, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (ArtifactSpawnSystem.isArtifact(stack)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "loot", at = @At("HEAD"), cancellable = true)
    private void yppowers$blockArtifactLoot(ServerWorld world, ItemEntity item, CallbackInfo ci) {
        if (item != null && ArtifactSpawnSystem.isArtifact(item.getStack())) {
            ci.cancel();
        }
    }

    @Unique
    private static void yppowers$clearTarget(MobEntity mob) {
        mob.setTarget(null);
        if (mob.getBrain() != null) {
            mob.getBrain().forget(MemoryModuleType.ATTACK_TARGET);
            mob.getBrain().forget(MemoryModuleType.ANGRY_AT);
        }
    }

    @Unique
    private static boolean yppowers$sameSide(MobEntity a, LivingEntity target) {
        if (!(target instanceof MobEntity b)) return false;
        if (SummonSystem.isRogue(a) || SummonSystem.isRogue(b)) return false;
        UUID ownerA = SummonSystem.getOwnerUuid(a);
        UUID ownerB = SummonSystem.getOwnerUuid(b);
        if (ownerA == null || ownerB == null) return false;
        if (ownerA.equals(ownerB)) return true;
        MinecraftServer server = a.getEntityWorld().getServer();
        return server != null && AllianceSystem.get(server).areAllied(ownerA, ownerB);
    }

    @Unique
    private static boolean yppowers$shouldIgnore(MobEntity mob, ServerPlayerEntity player) {
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return false;

        if (!SummonSystem.isRogue(mob)) {
            UUID ownerId = SummonSystem.getOwnerUuid(mob);
            if (ownerId != null) {
                if (GraceSystem.isActive(server)) return true;
                if (AllianceSystem.get(server).areAllied(ownerId, player.getUuid())) {
                    return true;
                }
            }
        }
        if (com.yppowers.artifact.GauntletSystem.shouldMobIgnoreBearer(player, mob)) {
            return true;
        }
        if (GraceSystem.isActive(server)) return false;
        if (GrimoireSystem.isSkillsetActive(player)) return false;
        Power power = PlayerDataStore.get(server).getPower(player);
        return power != null && power.shouldMobIgnore(player, mob);
    }
}
