package com.enderdevelopment.eldoria;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ModCommands {
    private static final Map<UUID, Integer> QUESTS = new HashMap<>();

    private ModCommands() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("eldoria")
                .then(Commands.literal("help").executes(context -> help(context.getSource())))
                .then(Commands.literal("quest")
                        .executes(context -> showQuest(context.getSource()))
                        .then(Commands.literal("advance").executes(context -> advanceQuest(context.getSource()))))
                .then(Commands.literal("dungeon").executes(context -> createDungeon(context.getSource())))
                .then(Commands.literal("mob").executes(context -> summonWraith(context.getSource()))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("Eldoria commands: /eldoria quest, /eldoria quest advance, /eldoria dungeon, /eldoria mob"), false);
        return 1;
    }

    private static int showQuest(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        int stage = QUESTS.getOrDefault(player.getUUID(), 0);
        String objective = switch (stage) {
            case 0 -> "Awaken the relic: use /eldoria quest advance to receive the Dawn Shard.";
            case 1 -> "Find the ruins: use /eldoria dungeon to reveal the Warden's vault.";
            case 2 -> "Face the guardian: use /eldoria mob, then advance the quest.";
            default -> "The Shattered Realms are safe for now. You completed the Eldoria questline!";
        };
        source.sendSuccess(() -> Component.literal("Quest " + Math.min(stage + 1, 3) + "/3: " + objective), false);
        return 1;
    }

    private static int advanceQuest(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        int stage = QUESTS.getOrDefault(player.getUUID(), 0);
        if (stage == 0) {
            player.getInventory().add(new ItemStack(ModItems.DAWN_SHARD));
            QUESTS.put(player.getUUID(), 1);
            source.sendSuccess(() -> Component.literal("The Dawn Shard answers your call. Seek the ancient ruins."), false);
        } else if (stage == 1) {
            player.getInventory().add(new ItemStack(ModItems.WARDEN_SIGIL));
            QUESTS.put(player.getUUID(), 2);
            source.sendSuccess(() -> Component.literal("The Warden Sigil is yours. The guardian waits in the vault."), false);
        } else if (stage == 2) {
            QUESTS.put(player.getUUID(), 3);
            source.sendSuccess(() -> Component.literal("The guardian falls. Eldoria's first chapter is complete!"), false);
        } else {
            source.sendSuccess(() -> Component.literal("Your legend is already recorded in the Eldorian archives."), false);
        }
        return 1;
    }

    private static int createDungeon(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        ServerLevel level = source.getLevel();
        BlockPos origin = player.blockPosition().offset(4, 0, 4);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            for (int y = 0; y <= 4; y++) {
                boolean wall = x == -4 || x == 4 || z == -4 || z == 4 || y == 0 || y == 4;
                level.setBlock(origin.offset(x, y, z), wall ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
            }
        }
        level.setBlock(origin.offset(0, 1, -4), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(origin.offset(0, 2, -4), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(origin.offset(0, 1, 0), Blocks.CHEST.defaultBlockState(), 3);
        source.sendSuccess(() -> Component.literal("A Warden's vault rises nearby. The chest holds a forgotten relic."), false);
        return 1;
    }

    private static int summonWraith(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        ServerLevel level = source.getLevel();
        EntityType<?> vexType = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse("minecraft:vex"));
        Vex wraith = (Vex) vexType.create(level, EntitySpawnReason.COMMAND);
        if (wraith == null) return 0;
        wraith.setPos(player.getX(), player.getY() + 2, player.getZ());
        wraith.setCustomName(Component.literal("Rift Wraith"));
        wraith.setCustomNameVisible(true);
        level.addFreshEntity(wraith);
        source.sendSuccess(() -> Component.literal("The Rift Wraith tears through the veil!"), false);
        return 1;
    }
}
