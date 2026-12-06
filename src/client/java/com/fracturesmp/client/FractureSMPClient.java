package com.fracturesmp.client;

import com.fracturesmp.forge.ModBlockEntities;
import com.fracturesmp.forge.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import com.geckolib.renderer.GeoBlockRenderer;

public class FractureSMPClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModMenus.FORGE, ForgeScreen::new);
		BlockEntityRenderers.register(ModBlockEntities.FORGE,
				context -> new GeoBlockRenderer<>(context, ModBlockEntities.FORGE));
	}
}