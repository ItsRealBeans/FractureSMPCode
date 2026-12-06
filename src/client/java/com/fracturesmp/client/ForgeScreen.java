package com.fracturesmp.client;

import com.fracturesmp.forge.ForgeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {

    public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 166);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);

        int x = leftPos;
        int y = topPos;

        // Placeholder panel (swap for real art later).
        g.fill(x, y, x + 176, y + 166, 0xFF2B2B2B);
        g.fill(x + 2, y + 2, x + 174, y + 164, 0xFFC6C6C6);

        // A box behind every slot.
        for (Slot slot : menu.slots) {
            g.fill(x + slot.x - 1, y + slot.y - 1, x + slot.x + 17, y + slot.y + 17, 0xFF373737);
            g.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0xFF8B8B8B);
        }

        // Labels above the three input slots (centred on each 16px slot).
        g.centeredText(font, "Weapon", x + 18, y + 36, 0xFF404040);
        g.centeredText(font, "Gem", x + 66, y + 36, 0xFF404040);
        g.centeredText(font, "Imbue", x + 114, y + 36, 0xFF404040);
        g.centeredText(font, ">>", x + 136, y + 51, 0xFF404040);

        // Work-in-progress mark.
        g.centeredText(font, "W.I.P", x + 150, y + 6, 0xFFFFFFFF);

        // XP cost.
        int cost = menu.getCost();
        if (cost > 0 && minecraft != null && minecraft.player != null) {
            boolean affordable = minecraft.player.hasInfiniteMaterials()
                    || minecraft.player.experienceLevel >= cost;
            int color = affordable ? 0xFF2E8B2E : 0xFFB03030;
            g.centeredText(font, "XP cost: " + cost + " levels", x + 88, y + 22, color);
        }
    }
}