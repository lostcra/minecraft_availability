package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility;
import com.github.lostcra.mcaccessibility.forge.ForgeSpeech;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.pixelmonmod.pixelmon.entities.pixelmon.PixelmonEntity;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import java.util.List;
import java.util.Set;
import net.minecraft.inventory.container.Slot;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.block.Block;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraft.util.text.ChatType;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.glfw.GLFW;

@Mod(PixelmonAccess.ID)
@Mod.EventBusSubscriber(modid = PixelmonAccess.ID, value = Dist.CLIENT)
public final class PixelmonAccess {
    public static final String ID = "mcaccessibility_pixelmon";

    @SubscribeEvent
    public static void onPokemonSentOut(EntityJoinWorldEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (!(event.getEntity() instanceof PixelmonEntity) || event.getWorld() != client.level
                || client.screen != null || ClientStorageManager.party == null || !PixelmonText.enabled()) return;
        for (int i = 0; i < 6; i++) {
            Pokemon pokemon = ClientStorageManager.party.get(i);
            if (pokemon != null && pokemon.getUUID().equals(event.getEntity().getUUID())) {
                PixelmonText.say(PixelmonText.pokemonProfile(pokemon), false);
                break;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onNpcChat(ClientChatReceivedEvent event) {
        if (event.getType() == ChatType.CHAT && !new java.util.UUID(0, 0).equals(event.getSenderUUID())) return;
        String original = event.getMessage().getString();
        String translated = NpcRussian.translate(original);
        if (!original.equals(translated)) {
            event.setMessage(new StringTextComponent(translated).setStyle(event.getMessage().getStyle()));
        }
    }

    public PixelmonAccess() {
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
                () -> Pair.of(() -> FMLNetworkConstants.IGNORESERVERONLY, (remote, server) -> true));
        PixelmonRussianPack.register(Minecraft.getInstance().getResourcePackRepository());
        ForgeAccessibility.register(new ForgeAccessibility.Addon() {
            private final NativeScreens screens = new NativeScreens();
            private Screen lastContainer;

            @Override
            public boolean handles(Screen screen) {
                return screen instanceof PartyScreen || NativeScreens.supports(screen)
                        && (!(screen instanceof ContainerScreen) || ForgeSpeech.inventoryEnabled());
            }

            @Override
            public boolean screenKey(Screen screen, int key, int modifiers) {
                if (!ForgeSpeech.screenNarrationEnabled()) return false;
                if (!(screen instanceof ContainerScreen)) return screens.key(screen, key, modifiers);
                int chord = GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT;
                if (!NativeScreens.supports(screen) || key != GLFW.GLFW_KEY_R || (modifiers & chord) != chord) return false;
                PixelmonText.say(MachineNavigation.status((ContainerScreen<?>) screen), true);
                return true;
            }

            @Override
            public void update(Screen screen) {
                boolean enabled = ForgeSpeech.screenNarrationEnabled();
                screens.update(enabled && !(screen instanceof ContainerScreen) ? screen : null);
                Screen container = enabled && screen instanceof ContainerScreen && NativeScreens.supports(screen) ? screen : null;
                if (container != null && lastContainer != container) {
                    PixelmonText.say(MachineNavigation.status((ContainerScreen<?>) container), true);
                }
                lastContainer = container;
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
                if (key != GLFW.GLFW_KEY_R) return false;
                if (client.level != null && client.hitResult instanceof BlockRayTraceResult
                        && client.hitResult.getType() == RayTraceResult.Type.BLOCK) {
                    BlockRayTraceResult hit = (BlockRayTraceResult) client.hitResult;
                    Block block = client.level.getBlockState(hit.getBlockPos()).getBlock();
                    if (block.getRegistryName() == null) return false;
                    String namespace = block.getRegistryName().getNamespace();
                    if (!"pixelmon".equals(namespace) && !"tcg".equals(namespace)) return false;
                    ForgeSpeech.say(block.getName().getString(), true);
                    return true;
                }
                if (!(client.hitResult instanceof EntityRayTraceResult)) return false;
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
            public String slotLabel(ContainerScreen<?> screen, Slot slot) {
                if (slot.container instanceof PlayerInventory) return "";
                return MachineNavigation.slotLabel(screen, slot.getSlotIndex());
            }

            @Override
            public List<ForgeAccessibility.Section> inventorySections(ContainerScreen<?> screen) {
                return MachineNavigation.sections(screen);
            }
        });
    }
}
