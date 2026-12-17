package de.ron.herdfeuer.networking;

import de.ron.herdfeuer.HerdfeuerMain;
import de.ron.herdfeuer.network.HerdfeuerManager;
import io.netty.handler.codec.DecoderException;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Network payloads between server and client. The client never sends trusted state: it only requests
 * a snapshot or a teleport by fire id, and the server validates everything.
 */
public final class HerdfeuerNetworking {
    private static final int MAX_LIST_SIZE = 4096;

    private HerdfeuerNetworking() {
    }

    public record FireView(UUID id, String dimensionId, int x, int y, int z, String ownerName,
                           long burningForTicks, long remainingTicks, boolean burning, int integrityPercent,
                           int networkFireCount, int networkWaystoneCount) {
        void write(RegistryByteBuf buf) {
            buf.writeUuid(id);
            buf.writeString(dimensionId);
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeString(ownerName);
            buf.writeLong(burningForTicks);
            buf.writeLong(remainingTicks);
            buf.writeBoolean(burning);
            buf.writeInt(integrityPercent);
            buf.writeInt(networkFireCount);
            buf.writeInt(networkWaystoneCount);
        }

        static FireView read(RegistryByteBuf buf) {
            return new FireView(buf.readUuid(), buf.readString(256), buf.readInt(), buf.readInt(), buf.readInt(),
                    buf.readString(64), buf.readLong(), buf.readLong(), buf.readBoolean(), buf.readInt(), buf.readInt(), buf.readInt());
        }
    }

    public record WaystoneView(String dimensionId, int x, int y, int z, String ownerName) {
        void write(RegistryByteBuf buf) {
            buf.writeString(dimensionId);
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeString(ownerName);
        }

        static WaystoneView read(RegistryByteBuf buf) {
            return new WaystoneView(buf.readString(256), buf.readInt(), buf.readInt(), buf.readInt(), buf.readString(64));
        }
    }

    public record NetworkSnapshot(long sentAtMillis, int cooldownSeconds, int teleportProximity,
                                  boolean canTeleportNow, boolean holdingAmulet, int cooldownRemainingSeconds,
                                  int burningFires, List<FireView> fires, List<WaystoneView> waystones) {
        void write(RegistryByteBuf buf) {
            buf.writeLong(sentAtMillis);
            buf.writeInt(cooldownSeconds);
            buf.writeInt(teleportProximity);
            buf.writeBoolean(canTeleportNow);
            buf.writeBoolean(holdingAmulet);
            buf.writeInt(cooldownRemainingSeconds);
            buf.writeInt(burningFires);
            buf.writeInt(fires.size());
            for (FireView fire : fires) {
                fire.write(buf);
            }
            buf.writeInt(waystones.size());
            for (WaystoneView waystone : waystones) {
                waystone.write(buf);
            }
        }

        static NetworkSnapshot read(RegistryByteBuf buf) {
            long sentAtMillis = buf.readLong();
            int cooldownSeconds = buf.readInt();
            int teleportProximity = buf.readInt();
            boolean canTeleportNow = buf.readBoolean();
            boolean holdingAmulet = buf.readBoolean();
            int cooldownRemainingSeconds = buf.readInt();
            int burningFires = buf.readInt();
            int fireCount = readListSize(buf);
            List<FireView> fires = new ArrayList<>(fireCount);
            for (int i = 0; i < fireCount; i++) {
                fires.add(FireView.read(buf));
            }
            int waystoneCount = readListSize(buf);
            List<WaystoneView> waystones = new ArrayList<>(waystoneCount);
            for (int i = 0; i < waystoneCount; i++) {
                waystones.add(WaystoneView.read(buf));
            }
            return new NetworkSnapshot(sentAtMillis, cooldownSeconds, teleportProximity, canTeleportNow, holdingAmulet,
                    cooldownRemainingSeconds, burningFires, List.copyOf(fires), List.copyOf(waystones));
        }
    }

    private static int readListSize(RegistryByteBuf buf) {
        int size = buf.readInt();
        if (size < 0 || size > MAX_LIST_SIZE) {
            throw new DecoderException("Invalid Herdfeuer list size: " + size);
        }
        return size;
    }

    public record OpenPanelS2CPayload(NetworkSnapshot snapshot) implements CustomPayload {
        public static final Id<OpenPanelS2CPayload> ID = new Id<>(HerdfeuerMain.id("open_panel"));
        public static final PacketCodec<RegistryByteBuf, OpenPanelS2CPayload> CODEC = PacketCodec.ofStatic(
                (RegistryByteBuf buf, OpenPanelS2CPayload payload) -> payload.snapshot().write(buf),
                (RegistryByteBuf buf) -> new OpenPanelS2CPayload(NetworkSnapshot.read(buf))
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record RequestSnapshotC2SPayload() implements CustomPayload {
        public static final Id<RequestSnapshotC2SPayload> ID = new Id<>(HerdfeuerMain.id("request_snapshot"));
        public static final RequestSnapshotC2SPayload INSTANCE = new RequestSnapshotC2SPayload();
        public static final PacketCodec<RegistryByteBuf, RequestSnapshotC2SPayload> CODEC = PacketCodec.unit(INSTANCE);

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record TeleportRequestC2SPayload(UUID fireId) implements CustomPayload {
        public static final Id<TeleportRequestC2SPayload> ID = new Id<>(HerdfeuerMain.id("teleport_request"));
        public static final PacketCodec<RegistryByteBuf, TeleportRequestC2SPayload> CODEC = PacketCodec.ofStatic(
                (RegistryByteBuf buf, TeleportRequestC2SPayload payload) -> buf.writeUuid(payload.fireId()),
                (RegistryByteBuf buf) -> new TeleportRequestC2SPayload(buf.readUuid())
        );

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    /** Registers payload types and server-side receivers. Safe on a dedicated server. */
    public static void registerCommon() {
        PayloadTypeRegistry.playC2S().register(RequestSnapshotC2SPayload.ID, RequestSnapshotC2SPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TeleportRequestC2SPayload.ID, TeleportRequestC2SPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(OpenPanelS2CPayload.ID, OpenPanelS2CPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(RequestSnapshotC2SPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    HerdfeuerManager manager = HerdfeuerManager.get();
                    if (manager != null) {
                        manager.sendSnapshot(context.player());
                    }
                }));

        ServerPlayNetworking.registerGlobalReceiver(TeleportRequestC2SPayload.ID, (payload, context) ->
                context.server().execute(() -> {
                    HerdfeuerManager manager = HerdfeuerManager.get();
                    if (manager != null) {
                        manager.teleport(context.player(), payload.fireId());
                    }
                }));
    }

    public static void sendOpenPanel(net.minecraft.server.network.ServerPlayerEntity player, NetworkSnapshot snapshot) {
        if (ServerPlayNetworking.canSend(player, OpenPanelS2CPayload.ID)) {
            ServerPlayNetworking.send(player, new OpenPanelS2CPayload(snapshot));
        }
    }
}
