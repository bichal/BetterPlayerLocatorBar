package net.bichal.bplb.server;

import net.bichal.bplb.network.HandshakePayload;
import net.bichal.bplb.network.PositionUpdatePayload;
import net.bichal.bplb.platform.Platform;
import net.bichal.bplb.server.PlayerTracker.Sample;
import net.bichal.bplb.util.HeadGear;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public class Server {
    private final PlayerTracker tracker = new PlayerTracker();
    private final List<Sample> samples = new ArrayList<>();

    public void init() {
        ServerConfig.getInstance();
    }

    public void onJoin(ServerPlayer player, MinecraftServer server) {
        tracker.resetViewer(player.getUUID());
        if (Platform.canSend(player, HandshakePayload.TYPE)) {
            boolean hasOp = server.getPlayerList().isOp(player.getGameProfile());
            Platform.send(player, new HandshakePayload(hasOp));
        }
    }

    public void onDisconnect(ServerPlayer player) {
        tracker.resetViewer(player.getUUID());
    }

    public void tick(MinecraftServer server) {
        ServerConfig config = ServerConfig.getInstance();
        if (server.getTickCount() % Math.max(1, config.positionUpdateRateTicks()) != 0) return;

        // Sample each entity once on the game thread, including targets without the mod.
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        samples.clear();
        for (ServerPlayer player : players) {
            samples.add(new Sample(player.getUUID(), player.getGameProfile().getName(), player.serverLevel().dimension(),
                    player.getX(), player.getY(), player.getZ(), player.isSpectator() || HeadGear.hidesPlayer(player)));
        }
        tracker.begin(samples);
        double radius = Math.max(0, config.maxRelevantDistance());
        double threshold = config.positionChangeThreshold();
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer viewer = players.get(i);
            if (!Platform.canSend(viewer, PositionUpdatePayload.TYPE)) {
                tracker.resetViewer(viewer.getUUID());
                continue;
            }
            PositionUpdatePayload update = tracker.update(samples.get(i), radius * radius, threshold * threshold);
            if (update != null) Platform.send(viewer, update);
        }
    }
}
