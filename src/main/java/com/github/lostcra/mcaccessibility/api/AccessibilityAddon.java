package com.github.lostcra.mcaccessibility.api;

/**
 * Client entrypoint for Minecraft Availability add-ons. Declare the implementation
 * under {@code mcaccessibility:accessibility_v1} in {@code fabric.mod.json}.
 */
@FunctionalInterface
public interface AccessibilityAddon {
    /**
     * Called on the client thread after Minecraft Availability loads its settings
     * and speech engine. Register narration providers during this callback.
     */
    void initialize(AccessibilityApi api);
}
