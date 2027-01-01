package com.github.lostcra.mcaccessibility.legacy.mixin;

import com.github.lostcra.mcaccessibility.api.NarrationFeature;
import com.github.lostcra.mcaccessibility.config.AccessibilityConfig;
import com.github.lostcra.mcaccessibility.legacy.LegacyAccessibility;
import com.github.lostcra.mcaccessibility.legacy.LegacySpeech;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.screens.advancements.AdvancementTab;
import net.minecraft.client.gui.screens.advancements.AdvancementWidget;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.client.resources.language.I18n;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AdvancementsScreen.class)
abstract class AdvancementsNavigationMixin {
    @Shadow @Final private Map<Advancement, AdvancementTab> tabs;
    @Shadow @Final private ClientAdvancements advancements;
    @Shadow private AdvancementTab selectedTab;
    @Shadow public abstract AdvancementWidget getAdvancementWidget(Advancement advancement);
    @Unique private Advancement mcaccess$focus;

    @Inject(method = "onSelectedTabChanged", at = @At("RETURN"))
    private void tabChanged(Advancement root, CallbackInfo ci) {
        mcaccess$focus = root;
        if (enabled() && root != null && selectedTab != null) {
            LegacySpeech.speak(tr("opened", selectedTab.getTitle().getString()) + ". " + root.getDisplay().getDescription().getString());
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void navigate(int key, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> ci) {
        if (!enabled()) return;
        if (key == GLFW.GLFW_KEY_TAB && !tabs.isEmpty()) {
            List<Advancement> roots = new ArrayList<>(tabs.keySet());
            int current = selectedTab == null ? -1 : roots.indexOf(selectedTab.getAdvancement());
            int next = current < 0 ? 0
                    : Math.floorMod(current + ((modifiers & GLFW.GLFW_MOD_SHIFT) == 0 ? 1 : -1), roots.size());
            advancements.setSelectedTab(roots.get(next), true);
            ci.setReturnValue(true);
            return;
        }
        if (key == GLFW.GLFW_KEY_R) {
            announce();
            ci.setReturnValue(true);
            return;
        }
        if (mcaccess$focus == null) return;
        Advancement next;
        switch (key) {
            case GLFW.GLFW_KEY_LEFT:
                next = mcaccess$focus.getParent();
                break;
            case GLFW.GLFW_KEY_RIGHT:
                List<Advancement> children = visibleChildren(mcaccess$focus);
                next = children.isEmpty() ? null : children.get(0);
                break;
            case GLFW.GLFW_KEY_UP:
            case GLFW.GLFW_KEY_DOWN:
                List<Advancement> siblings = visibleChildren(mcaccess$focus.getParent());
                int index = siblings.indexOf(mcaccess$focus) + (key == GLFW.GLFW_KEY_UP ? -1 : 1);
                next = index >= 0 && index < siblings.size() ? siblings.get(index) : null;
                break;
            default:
                return;
        }
        if (visible(next)) mcaccess$focus = next;
        announce();
        ci.setReturnValue(true);
    }

    @Unique
    private List<Advancement> visibleChildren(Advancement parent) {
        List<Advancement> result = new ArrayList<>();
        if (parent != null) {
            for (Advancement child : parent.getChildren()) {
                if (visible(child)) result.add(child);
            }
        }
        return result;
    }

    @Unique
    private boolean visible(Advancement advancement) {
        if (advancement == null || advancement.getDisplay() == null) return false;
        AdvancementWidget widget = getAdvancementWidget(advancement);
        if (widget == null) return false;
        AdvancementProgress progress = ((AdvancementProgressAccess) widget).mcaccess$progress();
        return !advancement.getDisplay().isHidden() || progress != null && progress.isDone();
    }

    @Unique
    private void announce() {
        if (!visible(mcaccess$focus)) {
            LegacySpeech.speak(tr("empty"));
            return;
        }
        DisplayInfo display = mcaccess$focus.getDisplay();
        AdvancementWidget widget = getAdvancementWidget(mcaccess$focus);
        AdvancementProgress progress = ((AdvancementProgressAccess) widget).mcaccess$progress();
        String status = progress != null && progress.isDone() ? tr("completed") : tr("incomplete");
        if (progress != null && !progress.isDone()) status += " " + tr("progress", Math.round(progress.getPercent() * 100));
        LegacySpeech.speak(display.getTitle().getString() + ". " + display.getDescription().getString() + ". " + status);
    }

    @Unique
    private static boolean enabled() {
        return LegacyAccessibility.enabled(NarrationFeature.ADVANCEMENTS) && AccessibilityConfig.get().isKeyboardAdvancementsNav();
    }

    @Unique
    private static String tr(String key, Object... args) {
        return I18n.get("mcaccessibility.advancements." + key, args);
    }
}
