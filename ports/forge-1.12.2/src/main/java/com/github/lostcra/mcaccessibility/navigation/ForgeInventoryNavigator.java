package com.github.lostcra.mcaccessibility.navigation;

import com.github.lostcra.mcaccessibility.tts.SpeechTextProcessor;
import com.mojang.text2speech.Narrator;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiOptions;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.chat.NarratorChatListener;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Slot;
import net.minecraft.util.text.ChatType;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.GuiContainerEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

@Mod(modid = "mcaccessibility", useMetadata = true, clientSideOnly = true, acceptedMinecraftVersions = "[1.12.2]")
public final class ForgeInventoryNavigator {
    private static final Field RENAME_FIELD = ReflectionHelper.findField(GuiRepair.class, "nameField", "field_147091_w");
    private static final Comparator<Slot> BY_POSITION =
            Comparator.comparingInt((Slot slot) -> slot.yPos).thenComparingInt(slot -> slot.xPos);
    private final Slot[] selections = new Slot[3];
    private boolean enabled = true;
    private boolean chat = true;
    private GuiContainer screen;
    private int group;
    private Narrator narrator;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onScreenOpen(GuiOpenEvent event) {
        screen = null;
        if (event.getGui() instanceof GuiMainMenu) speak(I18n.format("menu.game"));
        if (event.getGui() instanceof GuiOptions) speak(I18n.format("options.title"));
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent event) {
        if (chat && event.getType() != ChatType.GAME_INFO) speak(event.getMessage().getUnformattedText());
    }

    @SubscribeEvent
    public void onWorldKeyboard(InputEvent.KeyInputEvent event) {
        if (Minecraft.getMinecraft().currentScreen == null && pressed()) shortcut(Keyboard.getEventKey());
    }

    @SubscribeEvent
    public void onScreenKeyboard(GuiScreenEvent.KeyboardInputEvent.Pre event) {
        if (!pressed()) return;
        int key = Keyboard.getEventKey();
        if (shortcut(key)) {
            event.setCanceled(true);
            return;
        }
        if (enabled && event.getGui() == screen && navigate(key)) event.setCanceled(true);
    }

    @SubscribeEvent
    public void drawSelection(GuiContainerEvent.DrawForeground event) {
        GuiContainer container = event.getGuiContainer();
        if (!enabled || container instanceof GuiContainerCreative) return;
        if (screen != container) {
            screen = container;
            Arrays.fill(selections, null);
            group = 0;
            GuiTextField name = renameField();
            if (name != null) {
                name.setCanLoseFocus(true);
                name.setFocused(false);
            }
        }
        if (editing()) return;
        Slot slot = selection();
        if (slot == null) {
            selectFirstAvailable(groups());
            slot = selection();
        }
        if (slot == null) return;
        int x = slot.xPos - 1;
        int y = slot.yPos - 1;
        Gui.drawRect(x, y, x + 18, y + 1, 0xFFFFFFFF);
        Gui.drawRect(x, y + 17, x + 18, y + 18, 0xFFFFFFFF);
        Gui.drawRect(x, y + 1, x + 1, y + 17, 0xFFFFFFFF);
        Gui.drawRect(x + 17, y + 1, x + 18, y + 17, 0xFFFFFFFF);
    }

    private boolean navigate(int key) {
        if (key == Keyboard.KEY_TAB) {
            cycle(shift() ? -1 : 1);
            return true;
        }
        if (editing()) return false;
        Slot slot = selection();
        if (slot == null) return false;
        switch (key) {
            case Keyboard.KEY_LEFT: move(slot, -1, 0); return true;
            case Keyboard.KEY_RIGHT: move(slot, 1, 0); return true;
            case Keyboard.KEY_UP: move(slot, 0, -1); return true;
            case Keyboard.KEY_DOWN: move(slot, 0, 1); return true;
            case Keyboard.KEY_R: announce(slot); return true;
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_SPACE:
                Minecraft client = Minecraft.getMinecraft();
                client.playerController.windowClick(screen.inventorySlots.windowId, slot.slotNumber, control() ? 1 : 0,
                        shift() ? ClickType.QUICK_MOVE : ClickType.PICKUP, client.player);
                announce(slot);
                return true;
            default: return false;
        }
    }

    private void cycle(int direction) {
        GuiTextField name = renameField();
        boolean editing = name != null && name.isFocused();
        if (editing) name.setFocused(false);
        boolean hasName = name != null && screen.inventorySlots.getSlot(0).getHasStack();
        int current = editing ? 1 : group == 0 ? 0 : group + 1;
        List<List<Slot>> groups = groups();
        for (int step = 1; step <= 4; step++) {
            int next = Math.floorMod(current + direction * step, 4);
            if (next == 1) {
                if (!hasName) continue;
                name.setFocused(true);
                speak(I18n.format("mcaccessibility.workstation.slot.anvil_name") + ". " + name.getText());
                return;
            }
            int target = next == 0 ? 0 : next - 1;
            if (!groups.get(target).isEmpty()) {
                selectGroup(groups, target);
                return;
            }
        }
    }

    private void move(Slot slot, int x, int y) {
        Slot next = SlotNavigation.findNeighbor(groups().get(group), slot, x, y,
                group == 0, candidate -> candidate.xPos, candidate -> candidate.yPos);
        if (next != null) {
            selections[group] = next;
            announce(next);
        }
    }

    private Slot selection() {
        Slot slot = selections[group];
        return slot != null && slot.isEnabled() && screen.inventorySlots.inventorySlots.contains(slot) ? slot : null;
    }

    private void selectFirstAvailable(List<List<Slot>> groups) {
        for (int i = 0; i < groups.size(); i++) {
            if (!groups.get(i).isEmpty()) {
                selectGroup(groups, i);
                return;
            }
        }
    }

    private void selectGroup(List<List<Slot>> groups, int target) {
        group = target;
        List<Slot> slots = groups.get(group);
        if (!slots.contains(selections[group])) selections[group] = slots.get(0);
        announce(selections[group]);
    }

    private List<List<Slot>> groups() {
        List<Slot> container = new ArrayList<>();
        List<Slot> inventory = new ArrayList<>();
        List<Slot> hotbar = new ArrayList<>();
        for (Slot slot : screen.inventorySlots.inventorySlots) {
            if (!slot.isEnabled() || slot.xPos < 0 || slot.yPos < 0) continue;
            if (!(slot.inventory instanceof InventoryPlayer)) container.add(slot);
            else if (slot.getSlotIndex() < InventoryPlayer.getHotbarSize()) hotbar.add(slot);
            else inventory.add(slot);
        }
        container.sort(BY_POSITION);
        inventory.sort(BY_POSITION);
        hotbar.sort(BY_POSITION);
        return Arrays.asList(container, inventory, hotbar);
    }

    private void announce(Slot slot) {
        int index = slot.getSlotIndex();
        String label;
        if (group == 1) label = I18n.format("mcaccessibility.inventory.grid_slot", index / 9, index % 9 + 1);
        else if (group == 2) label = I18n.format("mcaccessibility.inventory.hotbar_slot", index + 1);
        else label = I18n.format("mcaccessibility.inventory.slot", slot.slotNumber + 1);
        String item = slot.getHasStack() ? slot.getStack().getDisplayName() : I18n.format("mcaccessibility.inventory.empty");
        int count = slot.getStack().getCount();
        if (count > 1) item += ", " + I18n.format("mcaccessibility.inventory.count", count);
        speak(label + ". " + item);
    }

    private boolean editing() {
        GuiTextField name = renameField();
        return name != null && name.isFocused();
    }

    private GuiTextField renameField() {
        if (!(screen instanceof GuiRepair)) return null;
        try {
            return (GuiTextField) RENAME_FIELD.get(screen);
        } catch (IllegalAccessException error) {
            throw new IllegalStateException("Cannot read the anvil rename field", error);
        }
    }

    private boolean shortcut(int key) {
        if (!control() || !(Keyboard.isKeyDown(Keyboard.KEY_LMENU) || Keyboard.isKeyDown(Keyboard.KEY_RMENU))) {
            return false;
        }
        if (key == Keyboard.KEY_A) {
            enabled = !enabled;
            say(I18n.format(enabled ? "mcaccessibility.status.voiceover_on" : "mcaccessibility.status.voiceover_off"));
            return true;
        }
        if (key == Keyboard.KEY_C) {
            chat = !chat;
            speak(I18n.format(chat ? "mcaccessibility.status.chat_on" : "mcaccessibility.status.chat_off"));
            return true;
        }
        return false;
    }

    private static boolean pressed() {
        return Keyboard.getEventKeyState() && !Keyboard.isRepeatEvent();
    }

    private static boolean control() {
        return Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL);
    }

    private static boolean shift() {
        return Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT);
    }

    private void speak(String text) {
        if (enabled) say(text);
    }

    private void say(String text) {
        if (text.trim().isEmpty()) return;
        if (narrator == null) {
            narrator = ReflectionHelper.getPrivateValue(NarratorChatListener.class, NarratorChatListener.INSTANCE,
                    "narrator", "field_192580_a");
        }
        if (narrator.active()) {
            narrator.clear();
            narrator.say(SpeechTextProcessor.translateEmojis(text));
        }
    }
}
