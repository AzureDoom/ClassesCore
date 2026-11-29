package com.azuredoom.classescore.data;

import java.util.Set;

public record WeaponPerkDefinition(
    String id,
    Type type,
    Set<String> weapons,
    Set<String> damageCauses,
    int minLevel,
    int cooldownSeconds,
    double chance,
    float value,
    String effectId
) {

    public enum Type {
        DAMAGE_MULTIPLIER,
        DAMAGE_REDUCTION,
        TARGET_EFFECT,
        SELF_EFFECT
    }

    public WeaponPerkDefinition {
        if (
            id == null || id.isBlank() || type == null || weapons == null || weapons.isEmpty()
                || weapons.stream().anyMatch(String::isBlank) || minLevel < 1 || cooldownSeconds < 0
                || !Double.isFinite(chance) || chance < 0 || chance > 1 || !Float.isFinite(value)
        ) {
            throw new IllegalArgumentException("Invalid weapon perk: " + id);
        }
        weapons = Set.copyOf(weapons);
        damageCauses = Set.copyOf(damageCauses);
        if (damageCauses.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("Blank damage cause: " + id);
        }
        if (type == Type.DAMAGE_MULTIPLIER && value < 1) {
            throw new IllegalArgumentException("Damage multiplier must be at least 1: " + id);
        }
        if (type == Type.DAMAGE_REDUCTION && (value < 0 || value > 1)) {
            throw new IllegalArgumentException("Damage reduction must be between 0 and 1: " + id);
        }
        if (
            (type == Type.TARGET_EFFECT || type == Type.SELF_EFFECT)
                && (effectId == null || effectId.isBlank() || cooldownSeconds == 0 || damageCauses.isEmpty())
        ) {
            throw new IllegalArgumentException(
                "Effect perks require an effectId, positive cooldown and damageCauses: " + id
            );
        }
    }
}
