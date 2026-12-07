package com.azuredoom.classescore.gameplay.services.damage;

import com.azuredoom.levelingcore.api.LevelingCoreApi;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.entityeffect.config.EntityEffect;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.entity.effect.EffectControllerComponent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageCause;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import com.azuredoom.classescore.ClassesCore;
import com.azuredoom.classescore.compat.BuffEffectsCompat;
import com.azuredoom.classescore.data.WeaponPerkDefinition;
import com.azuredoom.classescore.util.ItemPatternMatcher;

public class WeaponPerkSystem extends DamageEventSystem {

    private final boolean effectsOnly;

    private final Map<Key, Long> cooldowns = new HashMap<>();

    private long lastSweep = System.nanoTime();

    private record Key(
        UUID player,
        String classId,
        String perkId
    ) {}

    public WeaponPerkSystem() {
        this(false);
    }

    protected WeaponPerkSystem(boolean effectsOnly) {
        this.effectsOnly = effectsOnly;
    }

    public static final class Effects extends WeaponPerkSystem {

        public Effects() {
            super(true);
        }
    }

    @Override
    public void handle(
        int index,
        @NotNull ArchetypeChunk<EntityStore> chunk,
        @NotNull Store<EntityStore> store,
        @NotNull CommandBuffer<EntityStore> cb,
        Damage damage
    ) {
        if (!(damage.getAmount() > 0) || !(damage.getSource() instanceof Damage.EntitySource source))
            return;
        var attacker = source.getRef();
        if (!attacker.isValid() || attacker.getStore() != store)
            return;
        var victim = chunk.getReferenceTo(index);
        var victimPlayer = cb.getComponent(victim, PlayerRef.getComponentType());
        var attackerPlayer = cb.getComponent(attacker, PlayerRef.getComponentType());
        boolean defending = victimPlayer != null;
        if (
            defending
                ? cb.getComponent(attacker, NPCComponent.getComponentType()) == null
                : attackerPlayer == null || cb.getComponent(victim, NPCComponent.getComponentType()) == null
        )
            return;
        var player = defending ? victimPlayer : attackerPlayer;
        var playerEntity = defending ? victim : attacker;
        var service = ClassesCore.getClassService();
        if (service == null)
            return;
        var definition = service.getSelectedClassDefinition(player.getUuid()).orElse(null);
        if (definition == null || definition.weaponPerks().isEmpty())
            return;
        var hand = InventoryComponent.getItemInHand(cb, playerEntity);
        if (hand == null || ItemStack.isEmpty(hand))
            return;
        var levelService = LevelingCoreApi.getLevelServiceIfPresent().orElse(null);
        if (levelService == null)
            return;
        var level = levelService.getLevel(player.getUuid());
        var cause = DamageCause.getAssetMap().getAsset(damage.getDamageCauseIndex());
        if (cause == null || cause.getId() == null)
            return;
        for (var perk : definition.weaponPerks()) {
            boolean effect = perk.type() == WeaponPerkDefinition.Type.TARGET_EFFECT
                || perk.type() == WeaponPerkDefinition.Type.SELF_EFFECT;
            if (
                effect != effectsOnly || (defending && perk.type() != WeaponPerkDefinition.Type.DAMAGE_REDUCTION)
                    || (!defending && perk.type() == WeaponPerkDefinition.Type.DAMAGE_REDUCTION)
                    || level < perk.minLevel() || !ItemPatternMatcher.matches(perk.weapons(), hand.getItemId())
                    || (!perk.damageCauses().isEmpty() && !perk.damageCauses().contains(cause.getId()))
            )
                continue;
            if (!(damage.getAmount() > 0))
                break;
            var key = new Key(player.getUuid(), definition.id(), perk.id());
            synchronized (cooldowns) {
                long now = System.nanoTime();
                if (now - lastSweep >= 60_000_000_000L) {
                    cooldowns.values().removeIf(expiry -> now - expiry >= 0);
                    lastSweep = now;
                }
                var expiry = cooldowns.get(key);
                if (expiry != null && now - expiry < 0)
                    continue;
                if (ThreadLocalRandom.current().nextDouble() >= perk.chance())
                    continue;
                if (perk.cooldownSeconds() > 0) {
                    cooldowns.put(key, now + perk.cooldownSeconds() * 1_000_000_000L);
                }
                boolean applied;
                try {
                    applied = switch (perk.type()) {
                        case DAMAGE_MULTIPLIER -> scale(damage, perk.value());
                        case DAMAGE_REDUCTION -> scale(damage, 1 - perk.value());
                        case TARGET_EFFECT -> applyEffect(cb, victim, perk, player.getUuid());
                        case SELF_EFFECT -> applyEffect(cb, playerEntity, perk, player.getUuid());
                    };
                } catch (RuntimeException ex) {
                    cooldowns.remove(key);
                    ClassesCore.LOGGER.atWarning()
                        .withCause(ex)
                        .log("Weapon perk failed: " + perk.id() + " player=" + player.getUuid());
                    debug(player, definition.id(), perk.id(), "FAILED: " + ex.getMessage());
                    continue;
                }
                if (!applied && perk.cooldownSeconds() > 0)
                    cooldowns.remove(key);
                debug(
                    player,
                    definition.id(),
                    perk.id(),
                    applied ? "ACTIVATED" : "NOT APPLIED: effect rejected or damage unchanged"
                );
            }
        }
    }

    public static void debug(PlayerRef player, String classId, String perkId, String status) {
        var config = ClassesCore.getConfig().get();
        var message = "[ClassesCore] " + classId + "/" + perkId + ": " + status;
        if (config.isWeaponPerkDebugChat()) {
            player.sendMessage(Message.raw(message));
        }
        if (config.isWeaponPerkDebugLog()) {
            ClassesCore.LOGGER.atInfo().log(message + " player=" + player.getUuid());
        }
    }

    private static boolean scale(Damage damage, float factor) {
        float result = damage.getAmount() * factor;
        if (!Float.isFinite(result) || result == damage.getAmount())
            return false;
        damage.setAmount(result);
        return true;
    }

    private static boolean applyEffect(
        CommandBuffer<EntityStore> cb,
        Ref<EntityStore> target,
        WeaponPerkDefinition perk,
        UUID actor
    ) {
        if (!target.isValid() || target.getStore() != cb.getStore()) {
            throw new IllegalStateException("Invalid effect target");
        }
        var effect = EntityEffect.getAssetMap().getAsset(perk.effectId());
        if (effect == null && perk.effectId().contains("/")) {
            var targetPlayer = cb.getComponent(target, PlayerRef.getComponentType());
            var uuid = cb.getComponent(target, UUIDComponent.getComponentType());
            var targetId = targetPlayer != null ? targetPlayer.getUuid() : uuid != null ? uuid.getUuid() : null;
            if (targetId == null) {
                throw new IllegalStateException("Missing BuffEffects target UUID");
            }
            return BuffEffectsCompat.apply(targetId, perk.effectId(), actor);
        }
        var controller = cb.getComponent(target, EffectControllerComponent.getComponentType());
        if (effect == null || controller == null) {
            throw new IllegalStateException(
                effect == null ? "Unknown effect: " + perk.effectId() : "Missing effect controller"
            );
        }
        return controller.addEffect(target, effect, cb);
    }

    @Override
    public SystemGroup<EntityStore> getGroup() {
        return effectsOnly ? DamageModule.get().getInspectDamageGroup() : DamageModule.get().getFilterDamageGroup();
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Query.or(PlayerRef.getComponentType(), NPCComponent.getComponentType());
    }
}
