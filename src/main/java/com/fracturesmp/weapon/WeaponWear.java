package com.fracturesmp.weapon;

import com.fracturesmp.FractureConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

public final class WeaponWear {

    private static final String WEAR_KEY = "fracture_wear";
    private static final String BROKEN_KEY = "fracture_broken";
    private static final String IMBUE_KEY = "fracture_imbue";

    private WeaponWear() {
    }

    /** Swords, axes, spears, tridents, bows, crossbows and the mace count as weapons. */
    public static boolean isWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.MACE || stack.getItem() == Items.TRIDENT || isRanged(stack)) {
            return true;
        }
        return stack.is(holder -> holder.is(ItemTags.SWORDS)
                || holder.is(ItemTags.AXES)
                || holder.is(ItemTags.SPEARS));
    }

    /** True for a bow or a crossbow. */
    public static boolean isRanged(ItemStack stack) {
        return stack != null
                && !stack.isEmpty()
                && (stack.getItem() == Items.BOW || stack.getItem() == Items.CROSSBOW);
    }

    /**
     * Finds the player's own bow or crossbow that an arrow was fired from. The arrow only
     * carries a copy, so this looks for the same kind of weapon with the same imbue:
     * main hand first, then off hand, then the rest of the inventory.
     */
    public static ItemStack findFiredFrom(ServerPlayer player, ItemStack fired) {
        if (!isRanged(fired)) {
            return ItemStack.EMPTY;
        }
        String imbue = getImbue(fired);
        ItemStack main = player.getMainHandItem();
        if (sameKind(main, fired, imbue)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        if (sameKind(off, fired, imbue)) {
            return off;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (sameKind(stack, fired, imbue)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean sameKind(ItemStack stack, ItemStack fired, String imbue) {
        return !stack.isEmpty()
                && stack.getItem() == fired.getItem()
                && imbue.equals(getImbue(stack));
    }

    // ---- wear -------------------------------------------------------------

    public static int getWear(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : data.copyTag().getIntOr(WEAR_KEY, 0);
    }

    public static boolean isFractured(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getIntOr(BROKEN_KEY, 0) == 1;
    }

    public static int maxWear() {
        return FractureConfig.get("weapon_max_wear");
    }

    /** Adds wear. Does nothing if the weapon is already Fractured. */
    public static void addWear(ItemStack stack, int amount) {
        if (isFractured(stack)) {
            return;
        }
        setWear(stack, getWear(stack) + amount);
    }

    public static void setWear(ItemStack stack, int wear) {
        int clamped = Math.max(0, Math.min(maxWear(), wear));
        boolean broken = clamped >= maxWear();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            tag.putInt(WEAR_KEY, clamped);
            tag.putInt(BROKEN_KEY, broken ? 1 : 0);
        });
        updateLore(stack);
    }

    public static void fracture(ItemStack stack) {
        setWear(stack, maxWear());
    }

    public static void repair(ItemStack stack) {
        setWear(stack, 0);
    }

    // ---- imbuement --------------------------------------------------------

    /** The imbue id on a weapon ("fire", "stun"), or "" if it has none. */
    public static String getImbue(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getStringOr(IMBUE_KEY, "");
    }

    public static void setImbue(ItemStack stack, String id) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(IMBUE_KEY, id));
        updateLore(stack);
    }

    public static String imbueName(String id) {
        return switch (id) {
            case "fire" -> "Fire";
            case "stun" -> "Stun";
            case "smash" -> "Smash";
            case "hunter" -> "Hunter";
            case "surge" -> "Surge";
            case "static" -> "Static";
            case "overload" -> "Overload";
            case "tremor" -> "Tremor";
            default -> id;
        };
    }

    // ---- gems -------------------------------------------------------------

    /** True for the Fractured Gem (the one that also lowers Strain). */
    public static boolean isFracturedGem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getIntOr("fractured_gem", 0) == 1;
    }

    /** The imbue id an imbue gem carries ("fire", "stun"), or "" if it isn't one. */
    public static String getGemImbue(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? "" : data.copyTag().getStringOr("imbue_gem", "");
    }

    // ---- tooltip ----------------------------------------------------------

    /** Rewrites the tooltip text. (This replaces any other lore on the weapon.) */
    private static void updateLore(ItemStack stack) {
        int wear = getWear(stack);
        int max = maxWear();
        Style gray = Style.EMPTY.withColor(0xAAAAAA).withItalic(false);
        Style red = Style.EMPTY.withColor(0xFF5555).withItalic(false);
        Style gold = Style.EMPTY.withColor(0xFFAA00).withItalic(false);

        List<Component> lines = new ArrayList<>();
        if (isFractured(stack)) {
            lines.add(Component.literal("FRACTURED").withStyle(red));
            lines.add(Component.literal("Deals " + FractureConfig.get("weapon_fracture_damage_cut")
                    + "% less damage until repaired.").withStyle(gray));
        } else {
            lines.add(Component.literal("Wear: " + wear + " / " + max).withStyle(gray));
        }
        String imbue = getImbue(stack);
        if (!imbue.isEmpty()) {
            lines.add(Component.literal("Imbued: " + imbueName(imbue)).withStyle(gold));
        }
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }
}