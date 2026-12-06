package com.fracturesmp.forge;

import com.fracturesmp.FractureSMP;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class ModMenus {

    public static final MenuType<ForgeMenu> FORGE =
            new MenuType<>(ForgeMenu::new, FeatureFlags.VANILLA_SET);

    private ModMenus() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.MENU,
                Identifier.fromNamespaceAndPath(FractureSMP.MOD_ID, "forge"), FORGE);
    }
}