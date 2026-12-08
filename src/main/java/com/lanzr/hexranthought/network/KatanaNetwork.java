package com.lanzr.hexranthought.network;

import com.lanzr.hexranthought.HexRanthought;
import com.lanzr.hexranthought.client.KatanaClient;
import com.lanzr.hexranthought.items.KatanaCombat;
import com.lanzr.hexranthought.items.KatanaCombat.Action;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class KatanaNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HexRanthought.ID, "katana"), () -> VERSION, VERSION::equals, VERSION::equals);

    private KatanaNetwork() {}

    public static void init() {
        CHANNEL.registerMessage(0, Request.class, (msg, buf) -> buf.writeBoolean(msg.toggle),
                buf -> new Request(buf.readBoolean()), (msg, context) -> {
                    var ctx = context.get();
                    ctx.enqueueWork(() -> {
                        ServerPlayer player = ctx.getSender();
                        if (player != null) KatanaCombat.request(player, msg.toggle);
                    });
                    ctx.setPacketHandled(true);
                }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, Animation.class, Animation::encode, Animation::decode, (msg, context) -> {
            var ctx = context.get();
            ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> KatanaClient.play(msg.entity, msg.action, msg.start)));
            ctx.setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void request(boolean toggle) {
        CHANNEL.sendToServer(new Request(toggle));
    }

    public static void broadcast(ServerPlayer player, Action action, long start) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new Animation(player.getId(), action, start));
    }

    public static void send(ServerPlayer watcher, ServerPlayer player, Action action, long start) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), new Animation(player.getId(), action, start));
    }

    private record Request(boolean toggle) {}

    private record Animation(int entity, Action action, long start) {
        private void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(entity).writeEnum(action).writeVarLong(start);
        }

        private static Animation decode(FriendlyByteBuf buf) {
            return new Animation(buf.readVarInt(), buf.readEnum(Action.class), buf.readVarLong());
        }
    }
}
