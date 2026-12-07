package com.azuredoom.classescore;

import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerInputActionEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.util.Config;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.logging.Level;

import com.azuredoom.classescore.bootstrap.ClassesBootstrap;
import com.azuredoom.classescore.command.ClassSelectionCommand;
import com.azuredoom.classescore.compat.HStats;
import com.azuredoom.classescore.compat.placeholderapi.PlaceholderAPICompat;
import com.azuredoom.classescore.config.ClassesCoreConfig;
import com.azuredoom.classescore.data.ClassDefinition;
import com.azuredoom.classescore.data.ClassRegistry;
import com.azuredoom.classescore.exceptions.ClassesCoreException;
import com.azuredoom.classescore.gameplay.services.armor.ArmorBlockClassSystem;
import com.azuredoom.classescore.gameplay.services.damage.ClassDamageSystem;
import com.azuredoom.classescore.gameplay.services.damage.WeaponPerkSystem;
import com.azuredoom.classescore.gameplay.services.items.*;
import com.azuredoom.classescore.service.ClassServiceImpl;
import com.azuredoom.classescore.util.PlayerClassContextManager;

public class ClassesCore extends JavaPlugin {

    public static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private static Config<ClassesCoreConfig> config;

    private static ClassServiceImpl classService;

    private static ClassRegistry classRegistry;

    private static final PlayerRestrictionCache playerRestrictionCache = new PlayerRestrictionCache();

    public static final ItemBlockPacketManager itemBlockPacketManager = new ItemBlockPacketManager(
        playerRestrictionCache
    );

    public static final ArmorBlockClassSystem equipBlockManager = new ArmorBlockClassSystem(playerRestrictionCache);

    private ClassesBootstrap bootstrap;

    private ClassesBootstrap.BootstrapResult activeBootstrap;

    public ClassesCore(@NotNull JavaPluginInit init) {
        super(init);
        config = this.withConfig("classescore", ClassesCoreConfig.CODEC);
    }

    @Override
    protected void setup() {
        config.save();

        this.bootstrap = new ClassesBootstrap(this, config.get());

        activeBootstrap = bootstrap.bootstrap();
        classService = activeBootstrap.service();
        classRegistry = activeBootstrap.registry();

        this.getCommandRegistry().registerCommand(new ClassSelectionCommand(this));
        this.registerInputAction(
            PlayerInputActionEvent.Started.class,
            "ClassesCore_OpenClassSelection",
            event -> CommandManager.get().handleCommand(event.getPlayerRefComponent(), "class")
        );

        equipBlockManager.setTaskRegistry(getTaskRegistry());
        this.registerAllSystems();
        if (config.get().isEnableClassItemRestrictions()) {
            itemBlockPacketManager.start();
        }
        this.getEventRegistry()
            .registerGlobal(PlayerReadyEvent.class, (event) -> {
                var player = event.getPlayer();
                var playerRef = player.getReference();
                if (playerRef == null) {
                    LOGGER.at(Level.WARNING).log("Player reference is null");
                    return;
                }
                var playerRefComponent = playerRef.getStore()
                    .getComponent(playerRef, PlayerRef.getComponentType());
                if (playerRefComponent == null) {
                    LOGGER.at(Level.WARNING).log("Player ref component is null");
                    return;
                }
                var playerId = playerRefComponent.getUuid();

                PlayerClassContextManager.trackPlayer(
                    playerId,
                    player,
                    playerRef.getStore(),
                    playerRef
                );
                ClassesCore.getClassServiceIfPresent().ifPresent(service -> {
                    if (service.hasSelectedClass(playerId)) {
                        service.getSelectedClassDefinition(playerId)
                            .ifPresentOrElse(
                                classDef -> playerRestrictionCache.setClass(playerId, classDef),
                                () -> playerRestrictionCache.clear(playerId)
                            );
                    } else {
                        if (config.get().isEnableClassSelectionUIOnJoin())
                            CommandManager.get().handleCommand(playerRefComponent, "class");
                        playerRestrictionCache.clear(playerId);
                    }
                    if (config.get().isEnableClassItemRestrictions()) {
                        equipBlockManager.validateArmorOnReady(event.getPlayer());
                    }
                });
            });
        this.getEventRegistry()
            .registerGlobal(PlayerDisconnectEvent.class, (event) -> {
                var playerId = event.getPlayerRef().getUuid();

                PlayerClassContextManager.clear(playerId);

                ClassesCore.getClassServiceIfPresent()
                    .ifPresent(service -> service.evictPlayer(playerId));

                if (config.get().isEnableClassItemRestrictions()) {
                    ClassesCore.getPlayerRestrictionCache().clear(playerId);
                    itemBlockPacketManager.getHandCheckState().remove(playerId);
                    itemBlockPacketManager.clearPlayer(playerId);
                    playerRestrictionCache.clear(playerId);
                }
            });
        LOGGER.at(Level.INFO)
            .log("ClassesCore setup complete. Loaded " + classRegistry.all().size() + " classes.");
        LOGGER.at(Level.INFO)
            .log(
                "ClassesCore loaded the following classes: " + classRegistry.all()
                    .stream()
                    .map(ClassDefinition::id)
                    .toList()
            );
        new HStats("213bd24b-c5bb-4d50-a897-eb8bf7956a5e", "0.1.4", LOGGER, getTaskRegistry());
    }

    @Override
    protected void start() {
        com.azuredoom.classescore.util.StatApplier.registerStatLevelListeners();
        if (PluginManager.get().getPlugin(new PluginIdentifier("HelpChat", "PlaceholderAPI")) != null) {
            PlaceholderAPICompat.register();
        }
    }

    @Override
    protected void shutdown() {
        if (config.get().isEnableClassItemRestrictions()) {
            itemBlockPacketManager.shutdown();
        }

        try {
            if (activeBootstrap != null) {
                activeBootstrap.closeable().close();
            }
        } catch (Exception e) {
            throw new ClassesCoreException("Failed to close resources", e);
        }
    }

    public void registerAllSystems() {
        if (config.get().isEnableClassItemRestrictions()) {
            getEntityStoreRegistry().registerSystem(
                new HandGateTickingSystem(itemBlockPacketManager.getHandCheckState())
            );
            getEntityStoreRegistry().registerSystem(equipBlockManager);
        }
        getEntityStoreRegistry().registerSystem(new ClassDamageSystem());
        getEntityStoreRegistry().registerSystem(new WeaponPerkSystem());
        getEntityStoreRegistry().registerSystem(new WeaponPerkSystem.Effects());
    }

    public static Config<ClassesCoreConfig> getConfig() {
        return config;
    }

    public static ClassServiceImpl getClassService() {
        return classService;
    }

    public static Optional<ClassServiceImpl> getClassServiceIfPresent() {
        return Optional.ofNullable(classService);
    }

    public static ClassRegistry getClassRegistry() {
        return classRegistry;
    }

    public static Optional<ClassRegistry> getClassRegistryIfPresent() {
        return Optional.ofNullable(classRegistry);
    }

    public static PlayerRestrictionCache getPlayerRestrictionCache() {
        return playerRestrictionCache;
    }

    public void reloadClasses() {
        try {
            var newBootstrap = new ClassesBootstrap(this, config.get()).bootstrap();

            if (activeBootstrap != null) {
                activeBootstrap.closeable().close();
            }

            activeBootstrap = newBootstrap;
            classRegistry = newBootstrap.registry();
            classService = newBootstrap.service();
        } catch (Exception e) {
            throw new ClassesCoreException("Failed to reload classes", e);
        }
    }
}
