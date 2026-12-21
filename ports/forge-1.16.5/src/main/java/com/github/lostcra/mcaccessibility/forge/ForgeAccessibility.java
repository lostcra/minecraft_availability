package com.github.lostcra.mcaccessibility.forge;

import com.mojang.blaze3d.matrix.MatrixStack;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import net.minecraftforge.fml.loading.FMLPaths;
import org.apache.commons.lang3.tuple.Pair;

@Mod(ForgeAccessibility.ID)
public final class ForgeAccessibility {
    public static final String ID = "mcaccessibility";
    private static final List<Addon> ADDONS = new CopyOnWriteArrayList<>();

    public ForgeAccessibility() {
        com.github.lostcra.mcaccessibility.config.AccessibilityConfig.setConfigDirectory(FMLPaths.CONFIGDIR.get().toFile());
        ForgeSpeech.reloadCustom();
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, server) -> true));
    }

    public static void register(Addon addon) {
        ADDONS.add(addon);
    }

    static boolean handles(Screen screen) {
        for (Addon addon : ADDONS) if (addon.handles(screen)) return true;
        return false;
    }

    static boolean screenKey(Screen screen, int key, int modifiers) {
        for (Addon addon : ADDONS) if (addon.screenKey(screen, key, modifiers)) return true;
        return false;
    }

    static boolean shortcut(Minecraft client, int key) {
        for (Addon addon : ADDONS) if (addon.shortcut(client, key)) return true;
        return false;
    }

    static void update(Screen screen) {
        for (Addon addon : ADDONS) addon.update(screen);
    }

    static void draw(Screen screen, MatrixStack matrices) {
        for (Addon addon : ADDONS) addon.draw(screen, matrices);
    }

    static void appendItemText(ItemStack stack, Set<String> lines) {
        for (Addon addon : ADDONS) addon.appendItemText(stack, lines);
    }

    static List<Section> sections(ContainerScreen<?> screen) {
        List<Section> result = new ArrayList<>();
        for (Addon addon : ADDONS) result.addAll(addon.inventorySections(screen));
        return result;
    }

    public interface Addon {
        default boolean handles(Screen screen) { return false; }
        default boolean screenKey(Screen screen, int key, int modifiers) { return false; }
        default boolean shortcut(Minecraft client, int key) { return false; }
        default void update(Screen screen) {}
        default void draw(Screen screen, MatrixStack matrices) {}
        default void appendItemText(ItemStack stack, Set<String> lines) {}
        default List<Section> inventorySections(ContainerScreen<?> screen) { return Collections.emptyList(); }
    }

    public static final class Section {
        final String id;
        final String label;
        final int shortcut;
        final List<Control> controls;

        public Section(String id, String label, int shortcut, List<Control> controls) {
            this.id = id;
            this.label = label;
            this.shortcut = shortcut;
            this.controls = controls;
        }
    }

    public static final class Control {
        final String id;
        final Rectangle bounds;
        final Supplier<String> label;
        final Supplier<String> details;
        final Runnable activate;
        final Runnable alternate;

        public Control(String id, Rectangle bounds, Supplier<String> label, Supplier<String> details,
                       Runnable activate, Runnable alternate) {
            this.id = id;
            this.bounds = bounds;
            this.label = label;
            this.details = details;
            this.activate = activate;
            this.alternate = alternate;
        }
    }
}
