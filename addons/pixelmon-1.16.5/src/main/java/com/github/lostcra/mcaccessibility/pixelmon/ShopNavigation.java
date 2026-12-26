package com.github.lostcra.mcaccessibility.pixelmon;

import com.pixelmonmod.pixelmon.client.gui.npc.AbstractShopScreen;
import com.pixelmonmod.pixelmon.client.gui.npc.ClientShopItem;
import com.pixelmonmod.pixelmon.client.gui.npc.ShopkeeperScreen;
import com.pixelmonmod.pixelmon.client.gui.npc.ShopkeeperScreens;
import com.pixelmonmod.pixelmon.entities.npcs.registry.EnumBuySell;
import com.pixelmonmod.pixelmon.storage.ClientData;
import com.pixelmonmod.pixelmon.client.gui.vendingmachine.VendingMachineScreen;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import org.lwjgl.glfw.GLFW;

final class ShopNavigation {
    private static final Field MODE = NativeScreens.field(ShopkeeperScreen.class, "screen");
    private static final Field TAB = NativeScreens.field(AbstractShopScreen.class, "currentTab");
    private static final Field SELECTED = NativeScreens.field(AbstractShopScreen.class, "selectedItem");
    private static final Field QUANTITY = NativeScreens.field(AbstractShopScreen.class, "quantity");
    private static final Field BUY_START = NativeScreens.field(AbstractShopScreen.class, "buyStartIndex");
    private static final Field SELL_START = NativeScreens.field(AbstractShopScreen.class, "sellStartIndex");
    private int index;

    void reset() { index = 0; }

    String dialogue(AbstractShopScreen screen) {
        if (!(screen instanceof ShopkeeperScreen) || ShopkeeperScreen.chat == null) return "";
        ShopkeeperScreens mode = NativeScreens.get(MODE, screen);
        if (mode == ShopkeeperScreens.Hello) return ShopkeeperScreen.chat.hello;
        if (mode == ShopkeeperScreens.Goodbye) return ShopkeeperScreen.chat.goodbye;
        return "";
    }

    private boolean trading(AbstractShopScreen screen) {
        return screen instanceof VendingMachineScreen
                || screen instanceof ShopkeeperScreen && NativeScreens.get(MODE, screen) == ShopkeeperScreens.Buy;
    }

    String summary(AbstractShopScreen screen) {
        if (!trading(screen)) {
            String dialogue = dialogue(screen);
            return (dialogue == null || dialogue.trim().isEmpty() ? "" : dialogue + ". ") + PixelmonText.tr("shop.continue");
        }
        boolean sell = selling(screen);
        String tab = PixelmonText.tr(sell ? "shop.sell" : "shop.buy");
        String balance = ClientData.playerMoney == null ? "" : ". " + PixelmonText.tr("shop.balance", ClientData.playerMoney.toPlainString());
        List<ClientShopItem> entries = items(sell);
        if (entries.isEmpty()) return tab + ". " + PixelmonText.tr("shop.empty") + balance;
        int selected = NativeScreens.get(SELECTED, screen);
        int position = selected >= 0 && selected < entries.size() ? selected : Math.min(index, entries.size() - 1);
        ClientShopItem item = entries.get(position);
        int price = sell ? item.getSell() : item.getBuy();
        String offer = tab + ". " + PixelmonText.tr("shop.offer", position + 1, entries.size(), PixelmonText.item(item.getItemStack()), price);
        if (sell) offer += ". " + PixelmonText.tr("shop.owned", item.amount);
        if (selected == position) {
            int quantity = NativeScreens.get(QUANTITY, screen);
            return offer + ". " + PixelmonText.tr("shop.quantity", quantity, (long) price * quantity) + balance
                    + ". " + PixelmonText.tr(screen instanceof VendingMachineScreen ? "vending.confirm" : "shop.confirm_help");
        }
        return offer + balance + ". " + PixelmonText.tr(screen instanceof VendingMachineScreen ? "vending.list" : "shop.list_help");
    }

    boolean key(AbstractShopScreen screen, int key) {
        boolean confirm = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE;
        if (!trading(screen)) {
            if (confirm && screen instanceof ShopkeeperScreen) {
                click(screen, 0, 0);
                PixelmonText.say(summary(screen), true);
                return true;
            }
            if (key == GLFW.GLFW_KEY_R) PixelmonText.say(summary(screen), true);
            return key == GLFW.GLFW_KEY_R;
        }
        boolean sell = selling(screen);
        List<ClientShopItem> entries = items(sell);
        int selected = NativeScreens.get(SELECTED, screen);
        boolean quantity = selected >= 0 && selected < entries.size();
        double x = screen.width / 2.0;
        double y = screen.height / 2.0;
        if (key == GLFW.GLFW_KEY_R) {
            PixelmonText.say(summary(screen), true);
        } else if (quantity && (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN)) {
            click(screen, x - 60, y - (key == GLFW.GLFW_KEY_UP ? 55 : 39));
            PixelmonText.say(summary(screen), true);
        } else if (quantity && confirm) {
            ClientShopItem item = entries.get(selected);
            int count = NativeScreens.get(QUANTITY, screen);
            if (sell ? count > item.amount : ClientData.playerMoney == null
                    || ClientData.playerMoney.compareTo(BigDecimal.valueOf((long) item.getBuy() * count)) < 0) {
                PixelmonText.say(PixelmonText.tr(sell ? "shop.not_owned" : "shop.not_affordable"), true);
                return true;
            }
            click(screen, x - 70, y - 20);
            boolean submitted = Integer.valueOf(-1).equals(NativeScreens.get(SELECTED, screen));
            PixelmonText.say(PixelmonText.tr(submitted ? "shop.submitted" : "shop.unavailable") + ". " + summary(screen), true);
        } else if (quantity && (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_ESCAPE)) {
            NativeScreens.set(SELECTED, screen, -1);
            PixelmonText.say(summary(screen), true);
        } else if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_TAB) {
            if (screen instanceof VendingMachineScreen) {
                PixelmonText.say(summary(screen), true);
                return true;
            }
            boolean nextSale = key == GLFW.GLFW_KEY_TAB ? !sell : key == GLFW.GLFW_KEY_RIGHT;
            if (nextSale != sell) {
                click(screen, x + (nextSale ? 50 : -10), y - 78);
                index = 0;
                showRow(screen, nextSale, items(nextSale).size());
            }
            PixelmonText.say(summary(screen), true);
        } else if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_DOWN) {
            if (!entries.isEmpty()) {
                index = Math.floorMod(index + (key == GLFW.GLFW_KEY_UP ? -1 : 1), entries.size());
                showRow(screen, sell, entries.size());
            }
            PixelmonText.say(summary(screen), true);
        } else if (confirm) {
            if (!entries.isEmpty()) {
                index = Math.min(index, entries.size() - 1);
                showRow(screen, sell, entries.size());
                int start = NativeScreens.get(sell ? SELL_START : BUY_START, screen);
                click(screen, x + 10, y - 39 + 21 * (index - start));
            }
            PixelmonText.say(summary(screen), true);
        } else return false;
        return true;
    }

    private void showRow(AbstractShopScreen screen, boolean sell, int size) {
        Field field = sell ? SELL_START : BUY_START;
        int current = NativeScreens.get(field, screen);
        int visible = Math.max(index - 5, Math.min(index, current));
        NativeScreens.set(field, screen, Math.min(visible, Math.max(0, size - 6)));
    }

    private static void click(AbstractShopScreen screen, double x, double y) {
        screen.mouseClicked(x, y, 0);
        screen.mouseReleased(x, y, 0);
    }

    private static boolean selling(AbstractShopScreen screen) { return !(screen instanceof VendingMachineScreen) && NativeScreens.get(TAB, screen) == EnumBuySell.Sell; }

    private static List<ClientShopItem> items(boolean sell) {
        List<ClientShopItem> entries = sell ? AbstractShopScreen.sellItems : AbstractShopScreen.buyItems;
        return entries == null ? Collections.emptyList() : entries;
    }
}
