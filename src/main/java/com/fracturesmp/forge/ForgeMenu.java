package com.fracturesmp.forge;

import com.fracturesmp.FractureConfig;
import com.fracturesmp.weapon.Achievements;
import com.fracturesmp.weapon.ImbueRules;
import com.fracturesmp.weapon.WeaponWear;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Slots: 0 = weapon, 1 = Fractured Gem, 2 = imbue gem, 3 = result. */
public class ForgeMenu extends ItemCombinerMenu {

    private final DataSlot cost = DataSlot.standalone();
    private boolean imbuing = false;

    // Used by the server when a player opens a real Forge block.
    public ForgeMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.FORGE, containerId, inventory, access, createSlotDefinition());
        addDataSlot(cost);
    }

    // Used by the client when the server tells it to open the screen.
    public ForgeMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    private static ItemCombinerMenuSlotDefinition createSlotDefinition() {
        return ItemCombinerMenuSlotDefinition.create()
                .withSlot(0, 10, 47, WeaponWear::isWeapon)
                .withSlot(1, 58, 47, WeaponWear::isFracturedGem)
                .withSlot(2, 106, 47, stack -> !WeaponWear.getGemImbue(stack).isEmpty())
                .withResultSlot(3, 150, 47)
                .build();
    }

    public int getCost() {
        return cost.get();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.getBlock() == ModBlocks.FORGE;
    }

    @Override
    public void createResult() {
        ItemStack weapon = inputSlots.getItem(0);
        ItemStack fracturedGem = inputSlots.getItem(1);
        ItemStack imbueGem = inputSlots.getItem(2);

        ItemStack result = ItemStack.EMPTY;
        int levels = 0;
        imbuing = false;

        if (WeaponWear.isWeapon(weapon)
                && WeaponWear.isFractured(weapon)
                && WeaponWear.isFracturedGem(fracturedGem)) {
            if (imbueGem.isEmpty()) {
                // Repair only.
                result = weapon.copy();
                WeaponWear.repair(result);
                levels = FractureConfig.get("forge_repair_levels");
            } else {
                String imbue = WeaponWear.getGemImbue(imbueGem);
                boolean validImbue = imbue != null && !imbue.isEmpty();
                // Each weapon only takes the imbues it is allowed (see ImbueRules).
                if (validImbue && !ImbueRules.canApply(imbue, weapon)) {
                    validImbue = false;
                }
                // An enchanted mace can't take Smash.
                if (validImbue && "smash".equals(imbue) && weapon.isEnchanted()) {
                    validImbue = false;
                }
                if (validImbue) {
                    // Repair and imbue.
                    result = weapon.copy();
                    WeaponWear.repair(result);
                    WeaponWear.setImbue(result, imbue);
                    levels = FractureConfig.get("forge_imbue_levels");
                    imbuing = true;
                }
            }
        }

        resultSlots.setItem(0, result);
        cost.set(levels);
        broadcastChanges();
    }

    @Override
    protected boolean mayPickup(Player player, boolean hasItem) {
        int levels = cost.get();
        return levels > 0 && (player.hasInfiniteMaterials() || player.experienceLevel >= levels);
    }

    @Override
    protected void onTake(Player player, ItemStack stack) {
        int levels = cost.get();
        boolean usedImbueGem = imbuing;

        if (!player.hasInfiniteMaterials()) {
            player.giveExperienceLevels(-levels);
        }

        // Taking an imbued weapon earns that imbue's achievement.
        if (usedImbueGem && player instanceof ServerPlayer serverPlayer) {
            Achievements.grantImbue(serverPlayer, WeaponWear.getImbue(stack));
        }

        inputSlots.setItem(0, ItemStack.EMPTY);

        ItemStack fracturedGem = inputSlots.getItem(1);
        fracturedGem.shrink(1);
        inputSlots.setItem(1, fracturedGem.isEmpty() ? ItemStack.EMPTY : fracturedGem);

        if (usedImbueGem) {
            ItemStack imbueGem = inputSlots.getItem(2);
            imbueGem.shrink(1);
            inputSlots.setItem(2, imbueGem.isEmpty() ? ItemStack.EMPTY : imbueGem);
        }

        createResult();
    }
}
