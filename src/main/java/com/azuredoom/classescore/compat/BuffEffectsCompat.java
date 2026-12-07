package com.azuredoom.classescore.compat;

import buffeffects.api.ApplyOptions;
import buffeffects.api.BuffEffectsApi;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.plugin.PluginManager;

import java.util.UUID;

public final class BuffEffectsCompat {

    private BuffEffectsCompat() {}

    public static boolean apply(UUID target, String effect, UUID actor) {
        if (PluginManager.get().getPlugin(new PluginIdentifier("Hledjolf", "BuffEffects")) == null) {
            throw new IllegalStateException("BuffEffects is unavailable for effect: " + effect);
        }
        try {
            return ApiBridge.apply(target, effect, actor);
        } catch (LinkageError ex) {
            throw new IllegalStateException("Incompatible BuffEffects API for effect: " + effect, ex);
        }
    }

    private static final class ApiBridge {

        private static boolean apply(UUID target, String effect, UUID actor) {
            var api = BuffEffectsApi.forCaller("com.azuredoom:classescore");
            if (api == null) {
                throw new IllegalStateException("BuffEffects API is not ready");
            }
            var result = api.apply(target.toString(), effect, ApplyOptions.none().withActor(actor.toString()));
            if (result.applied()) {
                return true;
            }
            throw new IllegalStateException(
                "BuffEffects refused " + effect + ": " + result.code() + " - " + result.message()
            );
        }
    }
}
