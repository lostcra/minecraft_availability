package com.github.lostcra.mcaccessibility.forge;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.toasts.AdvancementToast;
import net.minecraft.client.gui.toasts.IToast;
import net.minecraft.client.gui.toasts.RecipeToast;
import net.minecraft.client.gui.toasts.ToastGui;
import net.minecraft.client.gui.toasts.TutorialToast;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

final class ToastReader {
    // ToastGui exposes only the first matching toast through its public API.
    private static final Field VISIBLE = ObfuscationReflectionHelper.findField(ToastGui.class, "field_191791_g");
    private static final Field TOAST = toastField(VISIBLE.getType().getComponentType());
    private static final Map<IToast, Integer> seen = new WeakHashMap<>();

    private ToastReader() {}

    private static <T> Field toastField(Class<T> type) {
        return ObfuscationReflectionHelper.findField(type, "field_193688_b");
    }

    static void update(ToastGui gui) {
        try {
            for (Object instance : (Object[]) VISIBLE.get(gui)) {
                if (instance == null) continue;
                IToast toast = (IToast) TOAST.get(instance);
                if (toast instanceof RecipeToast) {
                    if (ForgeSpeech.config().isHintNarrationEnabled()) recipes((RecipeToast) toast);
                } else if (seen.put(toast, 1) == null) {
                    if (toast instanceof AdvancementToast && ForgeSpeech.config().isAdvancementNarrationEnabled()) {
                        Advancement advancement = ObfuscationReflectionHelper.getPrivateValue(
                                AdvancementToast.class, (AdvancementToast) toast, "field_193679_c");
                        DisplayInfo display = advancement.getDisplay();
                        if (display != null) ForgeSpeech.say(I18n.get("mcaccessibility.advancements.completed")
                                + " " + display.getTitle().getString() + ". " + display.getDescription().getString(), false);
                    } else if (toast instanceof TutorialToast && ForgeSpeech.config().isHintNarrationEnabled()) {
                        ITextComponent title = ObfuscationReflectionHelper.getPrivateValue(
                                TutorialToast.class, (TutorialToast) toast, "field_193672_d");
                        ITextComponent message = ObfuscationReflectionHelper.getPrivateValue(
                                TutorialToast.class, (TutorialToast) toast, "field_193673_e");
                        ForgeSpeech.say(title.getString() + (message == null ? "" : ". " + message.getString()), false);
                    }
                }
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void recipes(RecipeToast toast) {
        List<IRecipe<?>> recipes = ObfuscationReflectionHelper.getPrivateValue(RecipeToast.class, toast, "field_202906_c");
        int start = seen.getOrDefault(toast, 0);
        if (start >= recipes.size()) return;
        seen.put(toast, recipes.size());
        StringBuilder text = new StringBuilder(I18n.get("recipe.toast.title"));
        for (int i = start; i < recipes.size(); i++) {
            if (!recipes.get(i).getResultItem().isEmpty()) text.append(". ").append(recipes.get(i).getResultItem().getHoverName().getString());
        }
        ForgeSpeech.say(text.toString(), false);
    }
}
