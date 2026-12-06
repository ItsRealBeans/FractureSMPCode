package com.fracturesmp.forge;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SmithingTableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ForgeBlock extends SmithingTableBlock implements EntityBlock {

    private static final Component TITLE = Component.literal("Fracture Forge");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(0, 0, 0, 16, 6, 16),
            // pillar 1
            Block.box(13, 6, 0, 16, 10, 3),
            Block.box(12, 10, 1, 15, 12, 4),
            Block.box(10, 12, 2, 14, 14, 6),
            // pillar 2
            Block.box(0, 6, 0, 3, 10, 3),
            Block.box(1, 10, 1, 4, 12, 4),
            Block.box(2, 12, 2, 6, 14, 6),
            // pillar 3
            Block.box(0, 6, 13, 3, 10, 16),
            Block.box(1, 10, 12, 4, 12, 15),
            Block.box(2, 12, 10, 6, 14, 14),
            // pillar 4
            Block.box(13, 6, 13, 16, 10, 16),
            Block.box(12, 10, 12, 15, 12, 15),
            Block.box(10, 12, 10, 14, 14, 14));

    public ForgeBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return ModBlockEntities.FORGE.create(pos, state);
    }

    @Override
    protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new ForgeMenu(id, inventory, ContainerLevelAccess.create(level, pos)), TITLE);
    }
}