v0.3.1

- Added a configurable weapon-aligned class perk system, allowing classes to reward players for using specific weapons without restricting equipment choices.
  - Supports outgoing damage multipliers, incoming damage reduction, target effects, and self effects.
  - Supports configurable level requirements, activation chances, cooldowns, and damage cause filtering.
  - Supports exact item IDs, wildcard patterns, and TagCore tags for weapon matching.
  - Perk cooldowns are tracked independently per player, class, and perk, preventing weapon or class swapping from resetting cooldowns.
  - Weapon perks operate independently of existing class passives and equipment restrictions.
- Fixed class damage and stat systems not being registered when class item restrictions were disabled.
- Updated the example class configuration and added dedicated documentation for configuring weapon perks.
- Existing class configurations remain backwards compatible.