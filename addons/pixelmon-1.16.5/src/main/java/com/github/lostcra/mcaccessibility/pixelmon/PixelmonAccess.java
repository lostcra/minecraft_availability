package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility;
import com.github.lostcra.mcaccessibility.forge.ForgeSpeech;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.glfw.GLFW;

@Mod(PixelmonAccess.ID)
public final class PixelmonAccess {
    public static final String ID = "mcaccessibility_pixelmon";

    public PixelmonAccess() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, server) -> true));
        PixelmonRussianPack.register(Minecraft.getInstance().getResourcePackRepository());
        ForgeAccessibility.register(new ForgeAccessibility.Addon() {
            private final NativeScreens screens = new NativeScreens();

            @Override
            public boolean handles(Screen screen) {
                return !(screen instanceof ContainerScreen) && (NativeScreens.supports(screen) || screen instanceof PartyScreen);
            }

            @Override
            public boolean screenKey(Screen screen, int key, int modifiers) {
                return !(screen instanceof ContainerScreen) && screens.key(screen, key, modifiers);
            }

            @Override
            public void update(Screen screen) {
                screens.update(screen instanceof ContainerScreen ? null : screen);
            }

            @Override
            public void draw(Screen screen, MatrixStack matrices) {
                screens.draw(screen, matrices);
            }

            @Override
            public boolean shortcut(Minecraft client, int key) {
                if (client.screen != null || client.player == null) return false;
                if (key == GLFW.GLFW_KEY_P) {
                    client.setScreen(new PartyScreen());
                    return true;
                }
                if (key != GLFW.GLFW_KEY_R || !(client.hitResult instanceof EntityRayTraceResult)) return false;
                net.minecraft.entity.Entity entity = ((EntityRayTraceResult) client.hitResult).getEntity();
                if (!(entity instanceof PixelmonEntity)) return false;
                PixelmonEntity target = (PixelmonEntity) entity;
                String summary = PixelmonText.pokemon(target.getPokemon(), false);
                if (target.getBossTier() != null && target.getBossTier().isBoss()) {
                    summary = PixelmonText.tr("pokemon.boss", summary, target.getBossTier().getName());
                }
                ForgeSpeech.say(summary, true);
                return true;
            }

            @Override
            public void appendItemText(ItemStack stack, Set<String> lines) {
                PixelmonText.expandItemDescription(stack, lines);
            }

            @Override
            public List<ForgeAccessibility.Section> inventorySections(ContainerScreen<?> screen) {
                return PartyInventory.sections(screen);
            }
        });
    }
}
