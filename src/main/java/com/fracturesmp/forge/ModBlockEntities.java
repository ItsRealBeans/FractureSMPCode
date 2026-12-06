package com.fracturesmp.forge;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class ModBlockEntities {

    public static BlockEntityType<ForgeBlockEntity> FORGE;

    private ModBlockEntities() {
    }

    public static void register() {
        FORGE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ModBlocks.FORGE_ID,
                FabricBlockEntityTypeBuilder.create(ForgeBlockEntity::new, ModBlocks.FORGE).build());
    }
}