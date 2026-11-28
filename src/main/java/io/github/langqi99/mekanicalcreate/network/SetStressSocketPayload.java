package io.github.langqi99.mekanicalcreate.network;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.github.langqi99.mekanicalcreate.content.StressSocket;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端 → 服务端：设置 4 级通用动力工厂的应力输入面。 */
public record SetStressSocketPayload(BlockPos pos, StressSocket socket) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetStressSocketPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(MekanicalCreate.MOD_ID, "set_stress_socket"));

    private static final StreamCodec<ByteBuf, StressSocket> SOCKET_CODEC = ByteBufCodecs.BYTE.map(
            id -> {
                StressSocket[] values = StressSocket.values();
                return id >= 0 && id < values.length ? values[id] : StressSocket.NONE;
            },
            socket -> (byte) socket.ordinal());

    public static final StreamCodec<ByteBuf, SetStressSocketPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetStressSocketPayload::pos,
            SOCKET_CODEC, SetStressSocketPayload::socket,
            SetStressSocketPayload::new);

    @Override
    public CustomPacketPayload.Type<SetStressSocketPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Level level = player.level();
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (level.getBlockEntity(pos) instanceof SimulationChamberBlockEntity
                    && level.getBlockState(pos).getBlock() instanceof BlockMekanicalMachine) {
                var state = level.getBlockState(pos);
                if (state.getValue(BlockMekanicalMachine.SOCKET) != socket) {
                    level.setBlock(pos, state.setValue(BlockMekanicalMachine.SOCKET, socket), 3);
                }
            }
        });
    }
}
