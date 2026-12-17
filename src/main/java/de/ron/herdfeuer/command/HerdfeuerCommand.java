package de.ron.herdfeuer.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import de.ron.herdfeuer.config.HerdfeuerConfig;
import de.ron.herdfeuer.logic.BurnTimer;
import de.ron.herdfeuer.network.FireRecord;
import de.ron.herdfeuer.network.HerdfeuerManager;
import de.ron.herdfeuer.network.WaystoneRecord;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class HerdfeuerCommand {
    private HerdfeuerCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess registryAccess) {
        dispatcher.register(CommandManager.literal("herdfeuer")
                .then(CommandManager.literal("list").executes(HerdfeuerCommand::executeList))
                .then(CommandManager.literal("info").executes(HerdfeuerCommand::executeInfo))
                .then(CommandManager.literal("reload")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(HerdfeuerCommand::executeReload)));
    }

    private static int executeList(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        HerdfeuerManager manager = HerdfeuerManager.get();
        if (manager == null) {
            source.sendError(Text.translatable("command.herdfeuer.not_ready"));
            return 0;
        }
        List<FireRecord> fires = new ArrayList<>(manager.getFires());
        fires.sort(Comparator
                .comparing((FireRecord fire) -> !manager.isBurning(fire))
                .thenComparing(fire -> fire.dimension)
                .thenComparingInt(fire -> fire.pos.getX())
                .thenComparingInt(fire -> fire.pos.getY())
                .thenComparingInt(fire -> fire.pos.getZ()));
        int burning = 0;
        for (FireRecord fire : fires) {
            if (manager.isBurning(fire)) {
                burning++;
            }
        }
        final int burningCount = burning;
        source.sendFeedback(() -> Text.translatable("command.herdfeuer.list.header",
                fires.size(), burningCount, manager.getWaystones().size()).formatted(Formatting.GOLD), false);
        if (fires.isEmpty()) {
            source.sendFeedback(() -> Text.translatable("command.herdfeuer.list.empty").formatted(Formatting.GRAY), false);
        }
        int index = 1;
        for (FireRecord fire : fires) {
            final int number = index++;
            Text dimension = manager.dimensionText(fire.dimension);
            String coords = HerdfeuerManager.coordsText(fire.pos);
            if (manager.isBurning(fire)) {
                HerdfeuerManager.NetworkMembership membership = manager.networkOf(fire);
                int networkFires = membership == null ? 1 : membership.fireCount();
                int networkWaystones = membership == null ? 0 : membership.waystoneCount();
                String burningFor = BurnTimer.formatTicks(manager.burningForTicks(fire));
                String remaining = BurnTimer.formatTicks(manager.remainingTicks(fire));
                int integrity = manager.integrityPercent(fire);
                source.sendFeedback(() -> Text.translatable("command.herdfeuer.list.entry.burning",
                        number,
                        Text.translatable("command.herdfeuer.status.burning").formatted(Formatting.GREEN),
                        fire.ownerName, dimension, coords, burningFor, remaining, integrity, networkFires, networkWaystones), false);
            } else {
                source.sendFeedback(() -> Text.translatable("command.herdfeuer.list.entry.out",
                        number,
                        Text.translatable("command.herdfeuer.status.out").formatted(Formatting.DARK_GRAY),
                        fire.ownerName, dimension, coords), false);
            }
        }
        List<WaystoneRecord> waystones = new ArrayList<>(manager.getWaystones());
        if (!waystones.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < waystones.size(); i++) {
                WaystoneRecord stone = waystones.get(i);
                if (i > 0) {
                    builder.append("; ");
                }
                builder.append(manager.dimensionText(stone.dimension).getString())
                        .append(' ').append(HerdfeuerManager.coordsText(stone.pos));
            }
            String stoneText = builder.toString();
            source.sendFeedback(() -> Text.translatable("command.herdfeuer.list.waystones", waystones.size(), stoneText)
                    .formatted(Formatting.GRAY), false);
        }
        return 1;
    }

    private static int executeInfo(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        HerdfeuerManager manager = HerdfeuerManager.get();
        if (manager == null) {
            source.sendError(Text.translatable("command.herdfeuer.not_ready"));
            return 0;
        }
        HerdfeuerConfig config = manager.config();
        int burning = 0;
        for (FireRecord fire : manager.getFires()) {
            if (manager.isBurning(fire)) {
                burning++;
            }
        }
        final int burningCount = burning;
        source.sendFeedback(() -> Text.translatable("command.herdfeuer.info.header").formatted(Formatting.GOLD), false);
        source.sendFeedback(() -> Text.translatable("command.herdfeuer.info.config",
                config.burnDurationSeconds, config.auraRadius, config.teleportCooldownSeconds,
                config.mobDamage, config.fireLinkRange, config.waystoneLinkRange,
                config.teleportProximity, config.amuletCooldownSeconds).formatted(Formatting.WHITE), false);
        source.sendFeedback(() -> Text.translatable("command.herdfeuer.info.counts",
                burningCount, manager.getFires().size(), manager.getWaystones().size()), false);
        ServerPlayerEntity player = source.getPlayer();
        if (player != null) {
            int cooldown = manager.teleportCooldownRemaining(player.getUuid());
            source.sendFeedback(() -> Text.translatable("command.herdfeuer.info.player",
                    yesNo(manager.isNearBurningFire(player)),
                    yesNo(manager.isHoldingAmulet(player)),
                    cooldown), false);
        }
        return 1;
    }

    private static int executeReload(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        HerdfeuerManager manager = HerdfeuerManager.get();
        if (manager == null) {
            source.sendError(Text.translatable("command.herdfeuer.not_ready"));
            return 0;
        }
        manager.reloadConfig();
        HerdfeuerConfig config = manager.config();
        source.sendFeedback(() -> Text.translatable("command.herdfeuer.reloaded",
                config.burnDurationSeconds, config.auraRadius, config.teleportCooldownSeconds).formatted(Formatting.GREEN), true);
        return 1;
    }

    private static Text yesNo(boolean value) {
        return Text.translatable(value ? "command.herdfeuer.yes" : "command.herdfeuer.no");
    }
}
