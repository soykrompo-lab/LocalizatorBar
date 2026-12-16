package com.localizatorbar;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LocalizatorServer implements ModInitializer {

    public record EntradaJugador(UUID uuid, String nombre, double x, double y, double z) {
    }

    public record RadarPayload(List<EntradaJugador> jugadores) implements CustomPacketPayload {
        public static final Type<RadarPayload> TYPE =
                new Type<>(Identifier.fromNamespaceAndPath("localizatorbar", "sync"));

        public static final StreamCodec<FriendlyByteBuf, RadarPayload> CODEC = StreamCodec.of(
                (buf, payload) -> {
                    buf.writeVarInt(payload.jugadores.size());
                    for (EntradaJugador j : payload.jugadores) {
                        buf.writeUUID(j.uuid());
                        buf.writeUtf(j.nombre());
                        buf.writeDouble(j.x());
                        buf.writeDouble(j.y());
                        buf.writeDouble(j.z());
                    }
                },
                buf -> {
                    int n = buf.readVarInt();
                    List<EntradaJugador> lista = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        lista.add(new EntradaJugador(
                                buf.readUUID(), buf.readUtf(), buf.readDouble(), buf.readDouble(), buf.readDouble()));
                    }
                    return new RadarPayload(lista);
                }
        );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private int contadorTicks = 0;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(RadarPayload.TYPE, RadarPayload.CODEC);

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            contadorTicks++;
            if (contadorTicks < 10) {
                return;
            }
            contadorTicks = 0;

            List<ServerPlayer> conectados = server.getPlayerList().getPlayers();
            if (conectados.size() <= 1) {
                return;
            }

            for (ServerPlayer receptor : conectados) {
                if (!ServerPlayNetworking.canSend(receptor, RadarPayload.TYPE)) {
                    continue;
                }
                List<EntradaJugador> visibles = new ArrayList<>();
                for (ServerPlayer otro : conectados) {
                    if (otro == receptor || otro.level() != receptor.level()) {
                        continue;
                    }
                    if (receptor.distanceTo(otro) <= 10000.0) {
                        visibles.add(new EntradaJugador(
                                otro.getUUID(), otro.getName().getString(),
                                otro.getX(), otro.getY(), otro.getZ()));
                    }
                }
                ServerPlayNetworking.send(receptor, new RadarPayload(visibles));
            }
        });
    }
}
