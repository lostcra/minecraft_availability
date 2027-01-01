package com.github.lostcra.mcaccessibility.pixelmon;

import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Control;
import com.github.lostcra.mcaccessibility.forge.ForgeAccessibility.Section;
import com.pixelmonmod.pixelmon.api.pokemon.Pokemon;
import com.pixelmonmod.pixelmon.api.storage.breeding.DayCareBox;
import com.pixelmonmod.pixelmon.blocks.tileentity.CookingPotTileEntity;
import com.pixelmonmod.pixelmon.blocks.tileentity.InfuserTileEntity;
import com.pixelmonmod.pixelmon.blocks.tileentity.WashingMachineTileEntity;
import com.pixelmonmod.pixelmon.client.gui.daycare.DayCareScreen;
import com.pixelmonmod.pixelmon.client.gui.daycare.DayCareSlot;
import com.pixelmonmod.pixelmon.client.gui.machines.cookingpot.CookingPotScreen;
import com.pixelmonmod.pixelmon.client.gui.machines.infuser.InfuserScreen;
import com.pixelmonmod.pixelmon.client.gui.machines.washingmachine.WashingMachineScreen;
import com.pixelmonmod.pixelmon.client.gui.widgets.InvisibleButtonWithTooltip;
import com.pixelmonmod.pixelmon.client.storage.ClientStorageManager;
import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.Widget;
import net.minecraft.client.resources.I18n;

final class MachineNavigation {
    private static final Field INFUSER = NativeScreens.field(InfuserScreen.class, "tileInfuser");
    private static final Field WASHER = NativeScreens.field(WashingMachineScreen.class, "washingMachine");
    private static final Field POT = NativeScreens.field(CookingPotScreen.class, "tileCookingPot");
    private static final Field BOX = NativeScreens.field(DayCareScreen.class, "box");
    private static final Field START = NativeScreens.field(DayCareScreen.class, "startSlot");
    private static final Field SLOTS = NativeScreens.field(DayCareScreen.class, "slots");

    private MachineNavigation() {}

    static String slotLabel(ContainerScreen<?> screen, int slot) {
        if (screen instanceof InfuserScreen) {
            if (slot == 0) return PixelmonText.tr("machine.fuel");
            if (slot == 3) return PixelmonText.tr("machine.output");
            return PixelmonText.tr("machine.input", slot);
        }
        if (screen instanceof WashingMachineScreen) {
            return slot == 0 ? PixelmonText.tr("machine.input", 1) : PixelmonText.tr("machine.output");
        }
        if (screen instanceof CookingPotScreen) {
            return slot == 10 ? PixelmonText.tr("machine.curry") : PixelmonText.tr("machine.berry", slot + 1);
        }
        return "";
    }

    static String status(ContainerScreen<?> screen) {
        String title = NativeScreens.screenTitle(screen);
        InfuserTileEntity infuser = NativeScreens.get(INFUSER, screen);
        if (infuser != null) return title + ". " + (infuser.isRunning()
                ? PixelmonText.tr("machine.infusion", infuser.getInfusionProgressScaled(100), infuser.getBurnTimeRemainingScaled(100))
                : PixelmonText.tr("machine.idle"));
        WashingMachineTileEntity washer = NativeScreens.get(WASHER, screen);
        if (washer != null) return title + ". " + (washer.isRunning()
                ? PixelmonText.tr("machine.progress", washer.getSmeltTimeRemainingScaled(100)) : PixelmonText.tr("machine.idle"));
        CookingPotTileEntity pot = NativeScreens.get(POT, screen);
        if (pot != null) return title + ". " + PixelmonText.tr(pot.isCooking() ? "machine.cooking"
                : pot.canStart() ? "machine.ready" : "machine.idle");
        DayCareBox box = NativeScreens.get(BOX, screen);
        if (box != null) {
            title += ". " + I18n.get("pixelmon.daycare.box." + box.getBoxId());
            if (box.hasBreedingBegun()) title += ". " + PixelmonText.tr("machine.progress", (int) box.getPercentComplete());
            if (box.getErrorMessage() != null) title += ". " + box.getErrorMessage().getString();
        }
        return title;
    }

    static List<Section> sections(ContainerScreen<?> screen) {
        List<Section> result = new ArrayList<>(PartyInventory.sections(screen));
        if (!NativeScreens.supports(screen)) return result;
        List<Control> controls = new ArrayList<>();
        if (screen instanceof DayCareScreen) parents((DayCareScreen) screen, controls);
        int button = 0;
        for (IGuiEventListener child : screen.children()) {
            if (!(child instanceof Widget)) continue;
            Widget widget = (Widget) child;
            int id = button++;
            if (!widget.visible || !widget.active || widget.getWidth() <= 0 || widget.getHeight() <= 0) continue;
            // Forge already exposes ordinary buttons with a caption.
            if (!(widget instanceof TextFieldWidget) && !widget.getMessage().getString().trim().isEmpty()) continue;
            Rectangle area = new Rectangle(widget.x, widget.y, widget.getWidth(), widget.getHeight());
            Supplier<String> label = () -> widget instanceof TextFieldWidget ? NativeScreens.fieldLabel((TextFieldWidget) widget)
                    : PixelmonText.tr("control", id + 1);
            if (screen instanceof DayCareScreen && widget instanceof InvisibleButtonWithTooltip) {
                String text = dayCareLabel((DayCareScreen) screen, widget);
                if (text != null) label = () -> text;
            }
            Runnable click = () -> click(screen, area);
            controls.add(new Control("machine." + id, area, label, label, click, click));
        }
        if (!controls.isEmpty()) result.add(new Section("pixelmon.machine", status(screen), -1, controls));
        return result;
    }

    private static String dayCareLabel(DayCareScreen screen, Widget target) {
        int index = 0;
        for (IGuiEventListener child : screen.children()) {
            if (!(child instanceof InvisibleButtonWithTooltip)) continue;
            if (child == target) {
                // Pixelmon 9.1.13 registers the four actions before the box selectors.
                String[] actions = {"cancel", "confirm", "previous.page", "next.page"};
                if (index < actions.length) return I18n.get("pixelmon.daycare." + actions[index]);
                Integer start = NativeScreens.get(START, screen);
                if (start != null) return I18n.get("pixelmon.daycare.box." + (start + index - 4));
            }
            index++;
        }
        return null;
    }

    private static void parents(DayCareScreen screen, List<Control> controls) {
        int[] slots = NativeScreens.get(SLOTS, screen);
        DayCareBox box = NativeScreens.get(BOX, screen);
        if (slots == null || box == null) return;
        for (int i = 0; i < Math.min(slots.length, DayCareScreen.SLOTS.length); i++) {
            DayCareSlot slot = DayCareScreen.SLOTS[i];
            Rectangle area = new Rectangle(screen.getGUILeft() + (int) slot.getStartX(), screen.getGuiTop() + (int) slot.getStartY(),
                    (int) slot.getWidth(), (int) slot.getHeight());
            int number = i + 1;
            int partySlot = slots[i];
            Pokemon parent = !box.isEmpty() ? box.getParent(number)
                    : partySlot >= 0 && partySlot < 6 && ClientStorageManager.party != null ? ClientStorageManager.party.get(partySlot) : null;
            Supplier<String> label = () -> PixelmonText.tr("daycare.parent", number, PixelmonText.pokemon(parent, false));
            Runnable click = () -> click(screen, area);
            controls.add(new Control("parent." + i, area, label, label, click, click));
        }
    }

    static void click(ContainerScreen<?> screen, Rectangle area) {
        if (Minecraft.getInstance().screen != screen) return;
        screen.mouseClicked(area.getCenterX(), area.getCenterY(), 0);
        if (Minecraft.getInstance().screen == screen) screen.mouseReleased(area.getCenterX(), area.getCenterY(), 0);
    }
}
