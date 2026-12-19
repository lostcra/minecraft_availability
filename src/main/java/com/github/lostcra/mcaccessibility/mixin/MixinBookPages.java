package com.github.lostcra.mcaccessibility.mixin;

import com.github.lostcra.mcaccessibility.navigation.TextCursorNarration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({BookViewScreen.class, BookEditScreen.class})
public class MixinBookPages {
    @Shadow(remap = false) private int currentPage;
    @Unique private int mcaccess$lastPage = -1;

    @Inject(method = "updateButtonVisibility", at = @At("RETURN"))
    private void afterPageChange(CallbackInfo ci) {
        boolean changed = mcaccess$lastPage >= 0 && currentPage != mcaccess$lastPage;
        mcaccess$lastPage = currentPage;
        Screen screen = (Screen) (Object) this;
        if (changed && TextCursorNarration.enabled() && Minecraft.getInstance().gui.screen() == screen) {
            TextCursorNarration.speak(screen.getNarrationMessage().getString());
        }
    }
}
