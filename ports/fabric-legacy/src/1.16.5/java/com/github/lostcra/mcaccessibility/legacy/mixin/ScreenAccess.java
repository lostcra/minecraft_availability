package com.github.lostcra.mcaccessibility.legacy.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.ErrorScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

public interface ScreenAccess {
    @Mixin(AbstractWidget.class)
    interface Widget {
        @Invoker("createNarrationMessage") MutableComponent mcaccess$narration();
    }

    @Mixin(AbstractSelectionList.class)
    interface Rows {
        @Invoker("ensureVisible") void mcaccess$show(AbstractSelectionList.Entry<?> row);
    }

    @Mixin(DisconnectedScreen.class)
    interface Disconnect {
        @Accessor("reason") Component mcaccess$reason();
    }

    @Mixin(ErrorScreen.class)
    interface Error {
        @Accessor("message") Component mcaccess$message();
    }

    @Mixin(BackupConfirmScreen.class)
    interface Backup {
        @Accessor("description") Component mcaccess$description();
    }
}
