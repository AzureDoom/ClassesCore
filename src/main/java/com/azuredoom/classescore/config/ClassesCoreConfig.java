package com.azuredoom.classescore.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

public class ClassesCoreConfig {

    public static final BuilderCodec<ClassesCoreConfig> CODEC = BuilderCodec.builder(
        ClassesCoreConfig.class,
        ClassesCoreConfig::new
    )
        .append(
            new KeyedCodec<>("JDBC_Connection", Codec.STRING),
            (exConfig, aString, _) -> exConfig.jdbcConnection = aString,
            (exConfig, _) -> exConfig.jdbcConnection
        )
        .add()
        .append(
            new KeyedCodec<>("Enable_Class_Item_Restrictions", Codec.BOOLEAN),
            (exConfig, aBoolean, _) -> exConfig.enableClassItemRestrictions = aBoolean,
            (exConfig, _) -> exConfig.enableClassItemRestrictions
        )
        .add()
        .append(
            new KeyedCodec<>("Enable_Class_Selection_UI_On_Join", Codec.BOOLEAN),
            (exConfig, aBoolean, _) -> exConfig.enableClassSelectionUIOnJoin = aBoolean,
            (exConfig, _) -> exConfig.enableClassSelectionUIOnJoin
        )
        .add()
        .append(
            new KeyedCodec<>("Enable_Blademaster_Template", Codec.BOOLEAN),
            (c, v, _) -> c.enableBlademasterTemplate = v,
            (c, _) -> c.enableBlademasterTemplate
        )
        .add()
        .append(
            new KeyedCodec<>("Weapon_Perk_Debug_Chat", Codec.BOOLEAN),
            (c, v, _) -> c.weaponPerkDebugChat = v,
            (c, _) -> c.weaponPerkDebugChat
        )
        .add()
        .append(
            new KeyedCodec<>("Weapon_Perk_Debug_Log", Codec.BOOLEAN),
            (c, v, _) -> c.weaponPerkDebugLog = v,
            (c, _) -> c.weaponPerkDebugLog
        )
        .add()
        .build();

    private String jdbcConnection = "jdbc:h2:file:./mods/com.azuredoom_classescore/data/classescore;MODE=PostgreSQL";

    private boolean enableClassItemRestrictions = true;

    private boolean enableClassSelectionUIOnJoin = true;

    private boolean enableBlademasterTemplate = true;

    private boolean weaponPerkDebugChat;

    private boolean weaponPerkDebugLog;

    public boolean isEnableBlademasterTemplate() {
        return enableBlademasterTemplate;
    }

    public boolean isWeaponPerkDebugChat() {
        return weaponPerkDebugChat;
    }

    public boolean isWeaponPerkDebugLog() {
        return weaponPerkDebugLog;
    }

    private ClassesCoreConfig() {}

    public String getJDBCConnection() {
        return jdbcConnection;
    }

    public boolean isEnableClassItemRestrictions() {
        return enableClassItemRestrictions;
    }

    public boolean isEnableClassSelectionUIOnJoin() {
        return enableClassSelectionUIOnJoin;
    }
}
