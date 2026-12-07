v0.3.2

### Added
- Added optional integration with BuffEffects, allowing weapon perks to apply custom sidecar effects alongside native Hytale effects.
- Added BuffEffects support for both `target_effect` and `self_effect` weapon perks.
- Added support for BuffEffects effect rejection messages through weapon perk diagnostics.
- Added effect source attribution for custom BuffEffects applications.
- Added a configuration option to disable the bundled Blademaster class.
- Added optional weapon perk activation messages in player chat.
- Added optional weapon perk activation logging.
- Added diagnostic reporting for unsuccessful perk applications.

### Fixed
- Fixed an exploit allowing players to stack class stats by repeatedly leaving and selecting classes.
- Fixed class removal not correctly subtracting base and level-scaled stat bonuses.
- Fixed removed class definitions remaining registered after a reload.
- Fixed weapon perk cooldowns being consumed when BuffEffects rejects an effect application.
