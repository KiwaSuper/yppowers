package com.yppowers.network;

import com.yppowers.YPPowersMod;
import com.yppowers.artifact.GrimoireSystem;
import com.yppowers.config.YPConfig;
import com.yppowers.core.AbilitySlot;
import com.yppowers.core.AbilitySpec;
import com.yppowers.core.PlayerDataStore;
import com.yppowers.core.Power;
import com.yppowers.core.PowerId;
import com.yppowers.core.PowerRegistry;
import com.yppowers.item.YPItems;
import com.yppowers.power.teleportgambit.TeleportGambitPower;
import com.yppowers.progression.AwakeningSystem;
import com.yppowers.progression.RitualSystem;
import com.yppowers.system.CombatTagSystem;
import com.yppowers.system.CooldownSystem;
import com.yppowers.system.EnergySystem;
import com.yppowers.system.FlightSystem;
import com.yppowers.system.GraceSystem;
import com.yppowers.system.TestModeSystem;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;

/** Clean typed CustomPayload networking for YP Powers 3.0. */
public final class YPNetworking {
    private static BiConsumer<ServerPlayerEntity, String> morphRequestHandler;

    private YPNetworking() {}

    public static void setMorphRequestHandler(BiConsumer<ServerPlayerEntity, String> handler) {
        morphRequestHandler = handler;
    }

    // -------------------------------------------------------------------------
    // C2S Payloads
    // -------------------------------------------------------------------------

    public record AbilityTriggerPayload(int slotWireId) implements CustomPayload {
        public static final Id<AbilityTriggerPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "ability_trigger"));
        public static final PacketCodec<RegistryByteBuf, AbilityTriggerPayload> CODEC = PacketCodec.of(
                (p, buf) -> buf.writeVarInt(p.slotWireId()),
                buf -> new AbilityTriggerPayload(buf.readVarInt())
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record MorphRequestPayload(String mobId) implements CustomPayload {
        public static final Id<MorphRequestPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "morph_request"));
        public static final PacketCodec<RegistryByteBuf, MorphRequestPayload> CODEC = PacketCodec.of(
                (p, buf) -> buf.writeString(p.mobId(), 128),
                buf -> new MorphRequestPayload(buf.readString(128))
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record PoseidonConfirmPayload(boolean confirmed) implements CustomPayload {
        public static final Id<PoseidonConfirmPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "poseidon_confirm"));
        public static final PacketCodec<RegistryByteBuf, PoseidonConfirmPayload> CODEC = PacketCodec.of(
                (p, buf) -> buf.writeBoolean(p.confirmed()),
                buf -> new PoseidonConfirmPayload(buf.readBoolean())
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record StructureTeleportPayload(String structureId) implements CustomPayload {
        public static final Id<StructureTeleportPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "structure_teleport"));
        public static final PacketCodec<RegistryByteBuf, StructureTeleportPayload> CODEC = PacketCodec.of(
                (p, buf) -> buf.writeString(p.structureId(), 128),
                buf -> new StructureTeleportPayload(buf.readString(128))
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    // -------------------------------------------------------------------------
    // S2C Payloads
    // -------------------------------------------------------------------------

    public record SyncHudPayload(HudSnapshot snapshot) implements CustomPayload {
        public static final Id<SyncHudPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_hud"));
        public static final PacketCodec<RegistryByteBuf, SyncHudPayload> CODEC = PacketCodec.of(
                (p, buf) -> HudSnapshot.write(p.snapshot(), buf),
                buf -> new SyncHudPayload(HudSnapshot.read(buf))
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncHudWarningPayload(String text, int ticks) implements CustomPayload {
        public static final Id<SyncHudWarningPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_hud_warning"));
        public static final PacketCodec<RegistryByteBuf, SyncHudWarningPayload> CODEC = PacketCodec.of(
                (p, buf) -> {
                    buf.writeString(p.text(), 128);
                    buf.writeVarInt(p.ticks());
                },
                buf -> new SyncHudWarningPayload(buf.readString(128), buf.readVarInt())
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncTimeStopVisualPayload(int entityId, boolean frozen) implements CustomPayload {
        public static final Id<SyncTimeStopVisualPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_time_stop_visual"));
        public static final PacketCodec<RegistryByteBuf, SyncTimeStopVisualPayload> CODEC = PacketCodec.of(
                (p, buf) -> {
                    buf.writeVarInt(p.entityId());
                    buf.writeBoolean(p.frozen());
                },
                buf -> new SyncTimeStopVisualPayload(buf.readVarInt(), buf.readBoolean())
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncMorphCatalogPayload(String encodedIds) implements CustomPayload {
        public static final Id<SyncMorphCatalogPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_morph_catalog"));
        public static final PacketCodec<RegistryByteBuf, SyncMorphCatalogPayload> CODEC = PacketCodec.of(
                (p, buf) -> buf.writeString(p.encodedIds(), 32767),
                buf -> new SyncMorphCatalogPayload(buf.readString(32767))
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncMorphViewPayload(boolean morphed, int disguiseEntityId, float eyeHeight, float entityHeight, String mobId) implements CustomPayload {
        public static final Id<SyncMorphViewPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_morph_view"));
        public static final PacketCodec<RegistryByteBuf, SyncMorphViewPayload> CODEC = PacketCodec.of(
                (p, buf) -> {
                    buf.writeBoolean(p.morphed());
                    buf.writeVarInt(p.disguiseEntityId());
                    buf.writeFloat(p.eyeHeight());
                    buf.writeFloat(p.entityHeight());
                    buf.writeString(p.mobId(), 128);
                },
                buf -> new SyncMorphViewPayload(
                        buf.readBoolean(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readString(128))
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record SyncIceEmperorFormPayload(String playerUuid, String form, boolean active) implements CustomPayload {
        public static final Id<SyncIceEmperorFormPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "sync_ice_emperor_form"));
        public static final PacketCodec<RegistryByteBuf, SyncIceEmperorFormPayload> CODEC = PacketCodec.of(
                (p, buf) -> {
                    buf.writeString(p.playerUuid(), 36);
                    buf.writeString(p.form(), 16);
                    buf.writeBoolean(p.active());
                },
                buf -> new SyncIceEmperorFormPayload(buf.readString(36), buf.readString(16), buf.readBoolean())
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenGuideScreenPayload() implements CustomPayload {
        public static final Id<OpenGuideScreenPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "open_guide_screen"));
        public static final PacketCodec<RegistryByteBuf, OpenGuideScreenPayload> CODEC = PacketCodec.unit(new OpenGuideScreenPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenPoseidonConfirmPayload() implements CustomPayload {
        public static final Id<OpenPoseidonConfirmPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "open_poseidon_confirm"));
        public static final PacketCodec<RegistryByteBuf, OpenPoseidonConfirmPayload> CODEC = PacketCodec.unit(new OpenPoseidonConfirmPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record OpenStructureScreenPayload() implements CustomPayload {
        public static final Id<OpenStructureScreenPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "open_structure_screen"));
        public static final PacketCodec<RegistryByteBuf, OpenStructureScreenPayload> CODEC = PacketCodec.unit(new OpenStructureScreenPayload());
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record VfxEventPayload(
            String effectId,
            String shape,
            double x,
            double y,
            double z,
            double tx,
            double ty,
            double tz,
            float radius,
            float intensity
    ) implements CustomPayload {
        public static final Id<VfxEventPayload> ID = new Id<>(Identifier.of(YPPowersMod.MOD_ID, "vfx_event"));
        public static final PacketCodec<RegistryByteBuf, VfxEventPayload> CODEC = PacketCodec.of(
                (p, buf) -> {
                    buf.writeString(p.effectId(), 32);
                    buf.writeString(p.shape(), 24);
                    buf.writeDouble(p.x());
                    buf.writeDouble(p.y());
                    buf.writeDouble(p.z());
                    buf.writeDouble(p.tx());
                    buf.writeDouble(p.ty());
                    buf.writeDouble(p.tz());
                    buf.writeFloat(p.radius());
                    buf.writeFloat(p.intensity());
                },
                buf -> new VfxEventPayload(
                        buf.readString(32),
                        buf.readString(24),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readDouble(),
                        buf.readFloat(),
                        buf.readFloat()
                )
        );
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    // -------------------------------------------------------------------------
    // Registration & Dispatch
    // -------------------------------------------------------------------------

    public static void registerServerReceivers() {
        PayloadTypeRegistry.playC2S().register(AbilityTriggerPayload.ID, AbilityTriggerPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(MorphRequestPayload.ID, MorphRequestPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PoseidonConfirmPayload.ID, PoseidonConfirmPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(StructureTeleportPayload.ID, StructureTeleportPayload.CODEC);

        PayloadTypeRegistry.playS2C().register(SyncHudPayload.ID, SyncHudPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncHudWarningPayload.ID, SyncHudWarningPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncTimeStopVisualPayload.ID, SyncTimeStopVisualPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncMorphCatalogPayload.ID, SyncMorphCatalogPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncMorphViewPayload.ID, SyncMorphViewPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(SyncIceEmperorFormPayload.ID, SyncIceEmperorFormPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenGuideScreenPayload.ID, OpenGuideScreenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPoseidonConfirmPayload.ID, OpenPoseidonConfirmPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenStructureScreenPayload.ID, OpenStructureScreenPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(VfxEventPayload.ID, VfxEventPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(AbilityTriggerPayload.ID, (payload, context) -> {
            AbilitySlot slot = AbilitySlot.fromWireId(payload.slotWireId());
            if (slot == null) return;
            context.server().execute(() -> handleAbilityTrigger(context.player(), slot));
        });

        ServerPlayNetworking.registerGlobalReceiver(MorphRequestPayload.ID, (payload, context) -> {
            String mobId = payload.mobId();
            context.server().execute(() -> {
                ServerPlayerEntity p = context.player();
                if (p == null || !p.isAlive() || p.isRemoved() || p.isSpectator() || GrimoireSystem.isSkillsetActive(p)) return;
                boolean unmorph = mobId == null || mobId.isBlank() || "human".equalsIgnoreCase(mobId);
                if (!unmorph) {
                    if (com.yppowers.system.FreezeSystem.isFrozen(p)) return;
                    if (GraceSystem.blockAbility(p)) return;
                    if (EnergySystem.get(context.server()).isBleeding(p.getUuid())) {
                        p.sendMessage(Text.literal("You are Bleeding. Morphing is disabled.").formatted(Formatting.RED), true);
                        return;
                    }
                }
                if (morphRequestHandler != null) {
                    morphRequestHandler.accept(p, mobId);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(PoseidonConfirmPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    ServerPlayerEntity p = context.player();
                    if (p == null || p.isRemoved()) return;
                    if (!payload.confirmed()) {
                        AwakeningSystem.clearPendingConfirmation(p.getUuid());
                        return;
                    }
                    if (!p.isAlive() || p.isSpectator() || com.yppowers.system.FreezeSystem.isFrozen(p)) return;
                    if (GraceSystem.blockAbility(p) || GrimoireSystem.isSkillsetActive(p)) return;
                    if (EnergySystem.get(context.server()).isBleeding(p.getUuid())) return;
                    AwakeningSystem.confirmDestructiveAction(p);
                    syncHud(p);
                }));

        ServerPlayNetworking.registerGlobalReceiver(StructureTeleportPayload.ID, (payload, context) -> {
            String structureId = payload.structureId();
            context.server().execute(() -> {
                ServerPlayerEntity p = context.player();
                if (p == null || !p.isAlive() || p.isRemoved() || p.isSpectator() || com.yppowers.system.FreezeSystem.isFrozen(p)) return;
                if (GraceSystem.blockAbility(p) || GrimoireSystem.isSkillsetActive(p)) return;
                MinecraftServer server = p.getEntityWorld().getServer();
                if (server == null || EnergySystem.get(server).isBleeding(p.getUuid())) return;
                if (!PlayerDataStore.get(server).hasPower(p, PowerId.GAMBIT)) return;
                if (!AwakeningSystem.isAwakened(server, p.getUuid(), PowerId.GAMBIT)) return;
                if (PowerRegistry.get(PowerId.GAMBIT) instanceof TeleportGambitPower gambit) {
                    gambit.teleportToStructure(p, structureId);
                    syncHud(p);
                }
            });
        });
    }

    private static void handleAbilityTrigger(ServerPlayerEntity player, AbilitySlot slot) {
        if (player == null || !player.isAlive() || player.isRemoved() || player.isSpectator()) return;
        if (com.yppowers.system.FreezeSystem.isFrozen(player)) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        if (server == null) return;

        if (slot == AbilitySlot.CONFIRM_DESTRUCTIVE) {
            if (!GrimoireSystem.isSkillsetActive(player)) {
                AwakeningSystem.confirmDestructiveAction(player);
                syncHud(player);
            }
            return;
        }

        if (slot == AbilitySlot.AWAKENING && !GrimoireSystem.isSkillsetActive(player)) {
            Power assigned = PlayerDataStore.get(server).getPower(player);
            if (assigned != null
                    && !AwakeningSystem.isAwakened(server, player.getUuid(), assigned.id())
                    && GrimoireSystem.hasGrimoire(player)) {
                if (AwakeningSystem.tryGrimoireUnlock(player)) {
                    syncHud(player);
                    return;
                }
            }
        }

        // Shift+V toggles Grimoire Mode whenever carrying the Grimoire in hand (or already in Grimoire Mode)
        if (slot == AbilitySlot.AWAKENING && (GrimoireSystem.isSkillsetActive(player)
                || player.getMainHandStack().isOf(YPItems.GRIMOIRE_OF_LIGHT)
                || player.getOffHandStack().isOf(YPItems.GRIMOIRE_OF_LIGHT))) {
            GrimoireSystem.toggleSkillset(player);
            syncHud(player);
            return;
        }

        // Grimoire skillset lockout & Beam routing (2xSpace flight is handled natively by vanilla allowFlying)
        if (GrimoireSystem.isSkillsetActive(player)) {
            if (slot == AbilitySlot.DOUBLE_JUMP) return;
            if (slot == AbilitySlot.PRIMARY || slot == AbilitySlot.PRIMARY_ALT) {
                GrimoireSystem.toggleBeam(player);
                syncHud(player);
            } else {
                player.sendMessage(Text.literal("Grimoire Mode active (Shift+V to exit).").formatted(Formatting.YELLOW), true);
            }
            return;
        }

        Power power = PlayerDataStore.get(server).getPower(player);
        if (power == null) return;

        // Route Awakening trigger cleanly unless this power handles Shift+V directly (e.g. Ice Heat Blast, Kitsune Transform)
        if (slot == AbilitySlot.AWAKENING && !power.supportsSlot(player, AbilitySlot.AWAKENING)) {
            AwakeningSystem.activate(player);
            syncHud(player);
            return;
        }

        // Smart Sneak Fallback so crouching in PvP never swallows an ability without a Shift variant
        if (slot == AbilitySlot.PRIMARY_ALT && !power.supportsSlot(player, AbilitySlot.PRIMARY_ALT)
                && power.supportsSlot(player, AbilitySlot.PRIMARY)) {
            slot = AbilitySlot.PRIMARY;
        } else if (slot == AbilitySlot.SECONDARY_ALT && !power.supportsSlot(player, AbilitySlot.SECONDARY_ALT)
                && power.supportsSlot(player, AbilitySlot.SECONDARY)) {
            slot = AbilitySlot.SECONDARY;
        }

        if (!power.supportsSlot(player, slot)) return;
        if (GraceSystem.blockAbility(player)) return;

        int lockout = power.abilityLockoutTicks(player, slot);
        if (lockout > 0) {
            player.sendMessage(Text.literal(power.id().displayName() + " abilities locked for "
                    + CooldownSystem.formatSeconds(lockout) + ".").formatted(Formatting.YELLOW), true);
            return;
        }

        if (!power.canActivate(player, slot)) return;

        boolean testMode = TestModeSystem.isEnabled(player.getUuid());
        final AbilitySlot targetSlot = slot;
        if (!testMode && !power.handlesOwnEnergy(player, targetSlot)) {
            double cost = power.energyCost(player, targetSlot);
            if (cost > 0.0) {
                String label = power.hudAbilities(player).stream()
                        .filter(spec -> spec.slot() == targetSlot)
                        .map(AbilitySpec::label)
                        .findFirst()
                        .orElse(targetSlot.name());
                if (!EnergySystem.get(server).trySpend(player, cost, label)) {
                    return;
                }
            } else if (EnergySystem.get(server).isBleeding(player.getUuid())) {
                boolean turningOffToggle = power.hudAbilities(player).stream()
                        .anyMatch(spec -> spec.slot() == targetSlot && spec.isToggle() && power.isToggleActive(player, targetSlot));
                boolean isCancel = power.isCancelOrDeactivateAction(player, targetSlot);
                if (!turningOffToggle && !isCancel) {
                    player.sendMessage(Text.literal("You are Bleeding. Abilities are disabled until the effect ends.")
                            .formatted(Formatting.RED), true);
                    return;
                }
            }
        }

        power.activate(player, slot);
        syncHud(player);
    }

    // -------------------------------------------------------------------------
    // Server -> Client Sync Helpers
    // -------------------------------------------------------------------------

    public static void syncPlayerFull(ServerPlayerEntity player) {
        syncHud(player);
    }

    public static void syncHud(ServerPlayerEntity player) {
        if (player == null || player.getEntityWorld().getServer() == null) return;
        MinecraftServer server = player.getEntityWorld().getServer();
        PlayerDataStore store = PlayerDataStore.get(server);
        EnergySystem energySys = EnergySystem.get(server);
        CooldownSystem cooldowns = CooldownSystem.get(server);
        PowerId powerId = store.getPowerId(player.getUuid());
        Power power = store.getPower(player);

        double energy = energySys.getEnergy(player.getUuid());
        double maxEnergy = Math.max(1.0, YPConfig.get().energy.maxEnergy);
        int bleeding = energySys.getBleedingTicks(player.getUuid());
        boolean grace = GraceSystem.isActive(server);
        int lockout = power == null ? 0 : power.abilityLockoutTicks(player, AbilitySlot.PRIMARY);
        int combatTicks = CombatTagSystem.getRemainingTicks(player.getUuid());
        int maxCombatTicks = YPConfig.get().combat.durationTicks();
        boolean grimoireActive = GrimoireSystem.isSkillsetActive(player);
        boolean awakened = powerId != null && AwakeningSystem.isAwakened(server, player.getUuid(), powerId);
        boolean hasActiveAwakening = power != null && power.hasActiveAwakening();
        int awakeCd = power == null ? 0 : cooldowns.getRemaining(player.getUuid(), power.awakeningCooldownKey());
        int awakeMaxCd = power == null ? 0 : cooldowns.getMaxDuration(player.getUuid(), power.awakeningCooldownKey());
        String ritualSummary = powerId == null ? "" : RitualSystem.progressSummary(server, player.getUuid(), powerId);
        String chip = grimoireActive
                ? (GrimoireSystem.isBeamActive(player.getUuid()) ? "GRIMOIRE • BEAM ON" : "GRIMOIRE MODE")
                : (power == null ? "" : power.hudStatusChip(player));

        List<HudSnapshot.SlotEntry> entries = new ArrayList<>();
        if (grimoireActive) {
            entries.add(new HudSnapshot.SlotEntry(
                    AbilitySlot.PRIMARY.wireId(), "Light Beam", 0, 0, true, GrimoireSystem.isBeamActive(player.getUuid()), true));
            entries.add(new HudSnapshot.SlotEntry(
                    AbilitySlot.DOUBLE_JUMP.wireId(), "Flight", 0, 0, true,
                    player.getAbilities().flying, true));
            entries.add(new HudSnapshot.SlotEntry(
                    AbilitySlot.AWAKENING.wireId(), "Exit Grimoire", 0, 0, false, false, true));
        } else if (power != null) {
            for (AbilitySpec spec : power.hudAbilities(player)) {
                int cd = spec.cooldownKey().isEmpty() ? 0 : cooldowns.getRemaining(player.getUuid(), spec.cooldownKey());
                int maxCd = spec.cooldownKey().isEmpty() ? 0 : cooldowns.getMaxDuration(player.getUuid(), spec.cooldownKey());
                boolean toggleOn = spec.isToggle() && power.isToggleActive(player, spec.slot());
                double cost = power.handlesOwnEnergy(player, spec.slot()) ? 0.0 : power.energyCost(player, spec.slot());
                boolean canAfford = TestModeSystem.isEnabled(player.getUuid()) || cost <= 0.0 || energy + 1.0e-6 >= cost;
                entries.add(new HudSnapshot.SlotEntry(
                        spec.slot().wireId(), spec.label(), cd, maxCd, spec.isToggle(), toggleOn, canAfford
                ));
            }
            if (awakened && power.hasActiveAwakening()) {
                double awakeCost = power.awakeningEnergyCost(player);
                boolean awakeCanAfford = TestModeSystem.isEnabled(player.getUuid())
                        || awakeCost <= 0.0 || energy + 1.0e-6 >= awakeCost;
                entries.add(new HudSnapshot.SlotEntry(
                        AbilitySlot.AWAKENING.wireId(), "Awakening", awakeCd, awakeMaxCd, false, false, awakeCanAfford
                ));
            }
        }

        HudSnapshot snapshot = new HudSnapshot(
                powerId == null ? "" : powerId.id(),
                chip == null ? "" : chip,
                energy,
                maxEnergy,
                bleeding,
                grace,
                lockout,
                combatTicks,
                maxCombatTicks,
                awakened,
                hasActiveAwakening,
                awakeCd,
                awakeMaxCd,
                grimoireActive,
                ritualSummary,
                entries
        );
        ServerPlayNetworking.send(player, new SyncHudPayload(snapshot));
    }

    public static void sendHudWarning(ServerPlayerEntity player, String text, int ticks) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new SyncHudWarningPayload(text == null ? "" : text, Math.max(0, ticks)));
    }

    public static void sendTimeStopVisual(ServerPlayerEntity player, int entityId, boolean frozen) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new SyncTimeStopVisualPayload(entityId, frozen));
    }

    public static void broadcastTimeStopVisual(MinecraftServer server, int entityId, boolean frozen) {
        if (server == null) return;
        SyncTimeStopVisualPayload payload = new SyncTimeStopVisualPayload(entityId, frozen);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    public static void sendMorphCatalog(ServerPlayerEntity player, Collection<String> unlockedIds) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new SyncMorphCatalogPayload(String.join(",", unlockedIds)));
    }

    public static void sendMorphView(ServerPlayerEntity player, boolean morphed, int disguiseEntityId,
                                     float eyeHeight, float entityHeight, String mobId) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new SyncMorphViewPayload(morphed, disguiseEntityId, eyeHeight, entityHeight, mobId == null ? "" : mobId));
    }

    public static void broadcastIceEmperorForm(MinecraftServer server, ServerPlayerEntity owner, String form, boolean active) {
        if (server == null || owner == null) return;
        SyncIceEmperorFormPayload payload = new SyncIceEmperorFormPayload(owner.getUuid().toString(), form == null ? "" : form, active);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    public static void sendIceEmperorForm(ServerPlayerEntity target, String ownerUuid, String form, boolean active) {
        if (target == null) return;
        ServerPlayNetworking.send(target, new SyncIceEmperorFormPayload(ownerUuid, form == null ? "" : form, active));
    }

    public static void sendOpenGuide(ServerPlayerEntity player) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new OpenGuideScreenPayload());
    }

    public static void sendOpenPoseidonConfirm(ServerPlayerEntity player) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new OpenPoseidonConfirmPayload());
    }

    public static void sendOpenStructureScreen(ServerPlayerEntity player) {
        if (player == null) return;
        ServerPlayNetworking.send(player, new OpenStructureScreenPayload());
    }

    public static void broadcastVfxEvent(ServerWorld world, String effectId, String shape,
                                         double x, double y, double z,
                                         double tx, double ty, double tz,
                                         float radius, float intensity) {
        if (world == null) return;
        VfxEventPayload payload = new VfxEventPayload(
                effectId == null ? "spark" : effectId,
                shape == null ? "BURST" : shape,
                x, y, z, tx, ty, tz, radius, intensity
        );
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(x, y, z) <= 72.0 * 72.0) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }
}
