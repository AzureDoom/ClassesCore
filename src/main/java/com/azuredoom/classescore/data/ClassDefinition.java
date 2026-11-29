package com.azuredoom.classescore.data;

import com.azuredoom.hytalecustomassetloader.model.AssetSource;

import java.util.Collections;
import java.util.List;

/**
 * Represents the definition of a class, including its unique identifier, display information, statistics, passive
 * effects, and equipment rules. This class is immutable and ensures consistent handling of null collections by
 * substituting them with empty versions.
 *
 * @param id             The unique identifier of the class.
 * @param displayName    The human-readable name of the class.
 * @param description    A textual description of the class, providing additional details.
 * @param stats          A list of {@link StatDefinition} objects defining the base statistics and growth rates for the
 *                       class.
 * @param passives       A list of {@link PassiveDefinition} objects representing passive abilities or effects
 *                       associated with the class.
 * @param equipmentRules The {@link EquipmentRules} instance that defines the allowed weapons and armor for the class.
 * @param source         The source the class was loaded from
 */
public record ClassDefinition(
    String id,
    String displayName,
    String description,
    List<StatDefinition> stats,
    List<PassiveDefinition> passives,
    EquipmentRules equipmentRules,
    AssetSource source,
    List<WeaponPerkDefinition> weaponPerks
) {

    public ClassDefinition(
        String id,
        String displayName,
        String description,
        List<StatDefinition> stats,
        List<PassiveDefinition> passives,
        EquipmentRules equipmentRules,
        AssetSource source
    ) {
        this(id, displayName, description, stats, passives, equipmentRules, source, List.of());
    }

    public ClassDefinition {
        stats = stats == null ? List.of() : List.copyOf(stats);
        passives = passives == null ? List.of() : List.copyOf(passives);
        equipmentRules = equipmentRules == null
            ? new EquipmentRules(Collections.emptySet(), Collections.emptySet())
            : equipmentRules;
        weaponPerks = weaponPerks == null ? List.of() : List.copyOf(weaponPerks);
    }
}
