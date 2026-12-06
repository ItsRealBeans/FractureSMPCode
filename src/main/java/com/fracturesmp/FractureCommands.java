package com.fracturesmp;

import com.fracturesmp.forge.ModBlocks;
import com.fracturesmp.strain.StrainManager;
import com.fracturesmp.strain.StrainState;
import com.fracturesmp.weapon.WeaponWear;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class FractureCommands {

    private FractureCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {

        // /fracture status  - anyone
        LiteralArgumentBuilder<CommandSourceStack> status = Commands.literal("status")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    StrainState state = StrainManager.get(player.getUUID());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "[Fracture] Strain " + state.getStrain() + "% (" + state.getTier().displayName
                                    + ") - healing -" + state.getTier().healingCutPercent()
                                    + "%, damage taken +" + state.getTier().extraDamagePercent() + "%"), false);
                    return 1;
                });

        // /fracture settings  - anyone: lists every setting
        LiteralArgumentBuilder<CommandSourceStack> settings = Commands.literal("settings")
                .executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "[Fracture] Settings (change with /fracture set <name> <value>):"), false);
                    for (FractureConfig.Setting s : FractureConfig.all()) {
                        ctx.getSource().sendSuccess(() -> Component.literal(
                                " " + s.key + " = " + s.get() + "  (default " + s.defaultValue
                                        + ", range " + s.min + "-" + s.max + ")  " + s.description), false);
                    }
                    return 1;
                });

        // /fracture set <name> <value>  - operators only
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for (FractureConfig.Setting setting : FractureConfig.all()) {
            set.then(Commands.literal(setting.key)
                    .then(Commands.argument("value", IntegerArgumentType.integer(setting.min, setting.max))
                            .executes(ctx -> {
                                int value = IntegerArgumentType.getInteger(ctx, "value");
                                FractureConfig.set(setting.key, value);
                                ctx.getSource().sendSuccess(() -> Component.literal(
                                        "[Fracture] " + setting.key + " is now " + value), true);
                                return 1;
                            })));
        }

        // /fracture strain <0-100>  - operators only: sets your own Strain (testing)
        LiteralArgumentBuilder<CommandSourceStack> strain = Commands.literal("strain")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            StrainState state = StrainManager.get(player.getUUID());
                            state.setStrain(IntegerArgumentType.getInteger(ctx, "percent"));
                            state.touchCombat();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[Fracture] Your Strain is now " + state.getStrain() + "%"), false);
                            return 1;
                        }));

        // /fracture defaults  - operators only: reset every setting
        LiteralArgumentBuilder<CommandSourceStack> defaults = Commands.literal("defaults")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> {
                    FractureConfig.resetAll();
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "[Fracture] All settings reset to defaults."), true);
                    return 1;
                });

        // /fracture relief  - used by the Fractured Gem (needs operator or a function)
        LiteralArgumentBuilder<CommandSourceStack> relief = Commands.literal("relief")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    StrainState state = StrainManager.get(player.getUUID());
                    int amount = FractureConfig.get("relief_amount");
                    state.setStrain(state.getStrain() - amount);
                    StrainEffects.relief(player, amount);
                    return 1;
                });

        // /fracture weapon ...  - operators only: debug tools for the weapon in your main hand
        LiteralArgumentBuilder<CommandSourceStack> weapon = Commands.literal("weapon")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("status")
                        .executes(ctx -> weaponAction(ctx.getSource(), "status", 0)))
                .then(Commands.literal("fracture")
                        .executes(ctx -> weaponAction(ctx.getSource(), "fracture", 0)))
                .then(Commands.literal("repair")
                        .executes(ctx -> weaponAction(ctx.getSource(), "repair", 0)))
                .then(Commands.literal("wear")
                        .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100000))
                                .executes(ctx -> weaponAction(ctx.getSource(), "wear",
                                        IntegerArgumentType.getInteger(ctx, "amount")))));

        // /fracture give forge  - operators only: gives you a Fracture Forge block
        LiteralArgumentBuilder<CommandSourceStack> give = Commands.literal("give")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("forge")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ItemStack stack = new ItemStack(ModBlocks.FORGE_ITEM);
                            if (!player.addItem(stack)) {
                                player.drop(stack, false);
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "[Fracture] Gave you a Fracture Forge."), false);
                            return 1;
                        }));

        dispatcher.register(Commands.literal("fracture")
                .then(status)
                .then(settings)
                .then(set)
                .then(strain)
                .then(defaults)
                .then(relief)
                .then(weapon)
                .then(give));
    }

    private static int weaponAction(CommandSourceStack source, String action, int amount)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (!WeaponWear.isWeapon(stack)) {
            source.sendFailure(Component.literal("[Fracture] Hold a sword, axe, mace or spear."));
            return 0;
        }
        String message = switch (action) {
            case "fracture" -> {
                WeaponWear.fracture(stack);
                yield "Weapon fractured.";
            }
            case "repair" -> {
                WeaponWear.repair(stack);
                yield "Weapon repaired.";
            }
            case "wear" -> {
                WeaponWear.setWear(stack, amount);
                yield "Wear set to " + WeaponWear.getWear(stack) + " / " + WeaponWear.maxWear();
            }
            default -> "Wear " + WeaponWear.getWear(stack) + " / " + WeaponWear.maxWear()
                    + (WeaponWear.isFractured(stack) ? " (FRACTURED)" : "");
        };
        source.sendSuccess(() -> Component.literal("[Fracture] " + message), false);
        return 1;
    }
}