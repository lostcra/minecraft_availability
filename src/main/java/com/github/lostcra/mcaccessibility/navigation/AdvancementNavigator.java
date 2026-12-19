package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.mixin.AccessorAdvancementTab;
import com.github.lostcra.mcaccessibility.mixin.AccessorAdvancementWidget;
import com.github.lostcra.mcaccessibility.mixin.AccessorAdvancementsScreen;
import com.github.lostcra.mcaccessibility.tts.SpeechEngine;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class AdvancementNavigator {
    private static WeakReference<AdvancementWidget> selectedWidgetRef = new WeakReference<>(null);
    private static WeakReference<AdvancementWidget> lastHoveredWidgetRef = new WeakReference<>(null);
    private static WeakReference<AdvancementTab> lastTabRef = new WeakReference<>(null);
    private static double lastMouseX;
    private static double lastMouseY;
    private static boolean keyboardFocus;

    public static void onScreenClosed() {
        selectedWidgetRef = new WeakReference<>(null);
        lastHoveredWidgetRef = new WeakReference<>(null);
        lastTabRef = new WeakReference<>(null);
        keyboardFocus = false;
    }

    public static void onTick(AdvancementsScreen screen) {
        if (screen == null) return;
        AccessorAdvancementsScreen acc = (AccessorAdvancementsScreen) screen;
        AdvancementTab tab = acc.mcaccess$getSelectedTab();
        if (tab == null) return;
        if (tab != lastTabRef.get()) {
            keyboardFocus = false;
            announceTab(tab, "mcaccessibility.navigation.tab");
            return;
        }

        Minecraft client = Minecraft.getInstance();
        double mouseX = client.mouseHandler.getScaledXPos(client.getWindow());
        double mouseY = client.mouseHandler.getScaledYPos(client.getWindow());
        if (mouseX != lastMouseX || mouseY != lastMouseY) {
            keyboardFocus = false;
        }
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        if (keyboardFocus) return;

        AdvancementWidget hovered = ((AccessorAdvancementTab) tab).mcaccess$getHovered();
        if (hovered != lastHoveredWidgetRef.get()) {
            lastHoveredWidgetRef = new WeakReference<>(hovered);
            if (hovered != null) {
                selectedWidgetRef = new WeakReference<>(hovered);
                announceWidget(hovered, true);
            }
        }
    }

    public static void onMouseClicked() {
        if (keyboardFocus) {
            keyboardFocus = false;
            lastHoveredWidgetRef.clear();
        }
    }

    private static void focusKeyboard() {
        Minecraft client = Minecraft.getInstance();
        lastMouseX = client.mouseHandler.getScaledXPos(client.getWindow());
        lastMouseY = client.mouseHandler.getScaledYPos(client.getWindow());
        keyboardFocus = true;
        lastHoveredWidgetRef.clear();
    }

    public static void onScreenOpened(AdvancementsScreen screen) {
        AccessorAdvancementsScreen acc = (AccessorAdvancementsScreen) screen;
        AdvancementTab tab = acc.mcaccess$getSelectedTab();
        if (tab == null) {
            Collection<AdvancementTab> tabs = acc.mcaccess$getTabs().values();
            if (!tabs.isEmpty()) {
                tab = tabs.iterator().next();
                acc.mcaccess$setSelectedTab(tab);
            }
        }
        if (tab != null) {
            focusKeyboard();
            announceTab(tab, "mcaccessibility.advancements.opened");
        } else {
            onScreenClosed();
            SpeechEngine.getInstance().speak(Component.translatable("mcaccessibility.advancements.empty").getString(), true);
        }
    }

    public static void cycleTab(AdvancementsScreen screen, boolean forward) {
        AccessorAdvancementsScreen acc = (AccessorAdvancementsScreen) screen;
        List<AdvancementTab> tabList = new ArrayList<>(acc.mcaccess$getTabs().values());
        if (tabList.isEmpty()) {
            return;
        }

        AdvancementTab cur = acc.mcaccess$getSelectedTab();
        int curIdx = tabList.indexOf(cur);
        if (curIdx < 0) curIdx = 0;

        int nextIdx = forward ? (curIdx + 1) % tabList.size() : (curIdx - 1 + tabList.size()) % tabList.size();
        AdvancementTab nextTab = tabList.get(nextIdx);
        acc.mcaccess$setSelectedTab(nextTab);
        focusKeyboard();
        announceTab(nextTab, "mcaccessibility.navigation.tab");
    }

    private static void announceTab(AdvancementTab tab, String prefixKey) {
        lastTabRef = new WeakReference<>(tab);
        lastHoveredWidgetRef = new WeakReference<>(null);
        AccessorAdvancementTab tabAcc = (AccessorAdvancementTab) tab;
        AdvancementWidget root = tabAcc.mcaccess$getRoot();
        selectedWidgetRef = new WeakReference<>(root);
        String prefix = Component.translatable(prefixKey, tab.getTitle()).getString();
        String body = buildAnnouncement(root);
        SpeechEngine.getInstance().speak(body.isEmpty() ? prefix : prefix + ". " + body, true);
    }

    public static void navigate(AdvancementsScreen screen, int dirX, int dirY) {
        AccessorAdvancementsScreen acc = (AccessorAdvancementsScreen) screen;
        AdvancementTab tab = acc.mcaccess$getSelectedTab();
        if (tab == null) return;
        focusKeyboard();

        if (tab != lastTabRef.get()) {
            lastTabRef = new WeakReference<>(tab);
            selectedWidgetRef = new WeakReference<>(null);
        }

        AccessorAdvancementTab tabAcc = (AccessorAdvancementTab) tab;
        AdvancementWidget selectedWidget = selectedWidgetRef.get();
        if (selectedWidget == null) {
            selectedWidget = tabAcc.mcaccess$getRoot();
            selectedWidgetRef = new WeakReference<>(selectedWidget);
            if (selectedWidget != null) {
                announceWidget(selectedWidget, true);
            }
            return;
        }

        AccessorAdvancementWidget widgetAcc = (AccessorAdvancementWidget) selectedWidget;
        AdvancementWidget target = null;

        if (dirX > 0) { // Right -> Child
            List<AdvancementWidget> children = widgetAcc.mcaccess$getChildren();
            if (children != null && !children.isEmpty()) {
                target = children.get(0);
            }
        } else if (dirX < 0) { // Left -> Parent
            target = widgetAcc.mcaccess$getParent();
        } else if (dirY != 0) { // Up / Down -> Siblings
            AdvancementWidget parent = widgetAcc.mcaccess$getParent();
            if (parent != null) {
                AccessorAdvancementWidget parentAcc = (AccessorAdvancementWidget) parent;
                List<AdvancementWidget> siblings = parentAcc.mcaccess$getChildren();
                if (siblings != null && siblings.size() > 1) {
                    int idx = siblings.indexOf(selectedWidget);
                    if (idx >= 0) {
                        int nextIdx = idx + (dirY > 0 ? 1 : -1);
                        if (nextIdx >= 0 && nextIdx < siblings.size()) {
                            target = siblings.get(nextIdx);
                        }
                    }
                }
            }
        }

        // Spatial fallback if tree structure didn't find adjacent
        if (target == null && tabAcc.mcaccess$getWidgets() != null) {
            target = findClosestInDirection(selectedWidget, tabAcc.mcaccess$getWidgets().values(), dirX, dirY);
        }

        if (target != null) {
            selectedWidgetRef = new WeakReference<>(target);
            announceWidget(target, true);
        }
    }

    private static AdvancementWidget findClosestInDirection(AdvancementWidget current, Collection<AdvancementWidget> all, int dirX, int dirY) {
        int curX = current.getX();
        int curY = current.getY();
        AdvancementWidget best = null;
        double bestDist = Double.MAX_VALUE;

        for (AdvancementWidget other : all) {
            if (other == current) continue;
            int dx = other.getX() - curX;
            int dy = other.getY() - curY;

            if (dirX > 0 && dx <= 0) continue;
            if (dirX < 0 && dx >= 0) continue;
            if (dirY > 0 && dy <= 0) continue;
            if (dirY < 0 && dy >= 0) continue;

            double dist = (dx * dx) + (dy * dy);
            if (dist < bestDist) {
                bestDist = dist;
                best = other;
            }
        }
        return best;
    }

    public static void repeatCurrent(AdvancementsScreen screen) {
        AdvancementWidget current = selectedWidgetRef.get();
        if (current == null || ((AccessorAdvancementsScreen) screen).mcaccess$getSelectedTab() != lastTabRef.get()) {
            onScreenOpened(screen);
            return;
        }
        focusKeyboard();
        announceWidget(current, true);
    }

    public static void announceCompleted(AdvancementHolder holder) {
        if (holder == null || holder.value() == null) return;
        holder.value().display().ifPresent(display -> {
            String header = display.type().getDisplayName().getString().trim();
            String title = display.title() != null ? display.title().getString().trim() : "";
            String desc = display.description() != null ? normalizeDescription(display.description().getString()) : "";

            StringBuilder sb = new StringBuilder();
            if (!header.isEmpty()) {
                sb.append(header);
            }
            if (!title.isEmpty()) {
                if (sb.length() > 0) sb.append(": ");
                sb.append(title);
            }
            if (!desc.isEmpty()) {
                if (sb.length() > 0) sb.append(". ");
                sb.append(desc);
            }
            if (sb.length() > 0) {
                SpeechEngine.getInstance().speak(sb.toString(), false);
            }
        });
    }

    public static void announceWidget(AdvancementWidget widget, boolean interrupt) {
        String text = buildAnnouncement(widget);
        if (!text.isEmpty()) {
            SpeechEngine.getInstance().speak(text, interrupt);
        }
    }

    public static String buildAnnouncement(AdvancementWidget widget) {
        if (widget == null) return "";
        DisplayInfo display = widget.getDisplay();
        if (display == null) return "";

        StringBuilder sb = new StringBuilder();
        String title = display.title() != null ? display.title().getString().trim() : "";
        if (!title.isEmpty()) {
            sb.append(title).append(". ");
        }

        String description = display.description() != null ? normalizeDescription(display.description().getString()) : "";
        if (description.isEmpty()) {
            description = extractWrappedDescription(widget);
        }
        if (!description.isEmpty()) {
            sb.append(description).append(". ");
        }

        sb.append(display.type().getDisplayName().getString());

        AccessorAdvancementWidget widgetAcc = (AccessorAdvancementWidget) widget;
        AdvancementProgress progress = widgetAcc.mcaccess$getProgress();
        if (progress != null) {
            if (progress.isDone()) {
                sb.append(". ").append(Component.translatable("mcaccessibility.advancements.completed").getString());
            } else {
                sb.append(". ").append(Component.translatable("mcaccessibility.advancements.incomplete").getString());
                Component progressText = progress.getProgressText();
                if (progressText != null && !progressText.getString().trim().isEmpty()) {
                    sb.append(" (").append(progressText.getString().trim()).append(")");
                } else if (progress.hasProgress() && progress.getPercent() > 0) {
                    sb.append(", ").append(Component.translatable("mcaccessibility.advancements.progress",
                            Math.round(progress.getPercent() * 100)).getString());
                }
                sb.append(".");
            }
        }

        return sb.toString().trim();
    }

    private static String extractWrappedDescription(AdvancementWidget widget) {
        List<FormattedCharSequence> lines = ((AccessorAdvancementWidget) widget).mcaccess$getDescriptionLines();
        if (lines == null || lines.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (FormattedCharSequence line : lines) {
            if (line == null) continue;
            if (sb.length() > 0) sb.append(' ');
            line.accept((index, style, codePoint) -> {
                sb.appendCodePoint(codePoint);
                return true;
            });
        }
        return normalizeDescription(sb.toString());
    }

    private static String normalizeDescription(String text) {
        return text.replaceAll("[\\s\\p{Z}]+", " ").trim();
    }
}
