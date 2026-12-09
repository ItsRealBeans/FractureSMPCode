package com.fracturesmp.client;

import com.fracturesmp.forge.ModBlockEntities;
import com.fracturesmp.forge.ModMenus;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import com.geckolib.renderer.GeoBlockRenderer;
import com.fracturesmp.weapon.ModEntities;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class FractureSMPClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EntityRenderers.register(ModEntities.TREMOR_CATALYST,
				context -> new GeoEntityRenderer<>(context, ModEntities.TREMOR_CATALYST));
		MenuScreens.register(ModMenus.FORGE, ForgeScreen::new);
		BlockEntityRenderers.register(ModBlockEntities.FORGE,
				context -> new GeoBlockRenderer<>(context, ModBlockEntities.FORGE));
	}
}