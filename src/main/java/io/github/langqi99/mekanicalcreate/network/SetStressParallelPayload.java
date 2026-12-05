package io.github.langqi99.mekanicalcreate.network;

import io.github.langqi99.mekanicalcreate.MekanicalCreate;
import io.github.langqi99.mekanicalcreate.content.BlockMekanicalMachine;
import io.github.langqi99.mekanicalcreate.content.SimulationChamberBlockEntity;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** 客户端 → 服务端：切换 4 级通用动力工厂的并联开关。 */
public record SetStressParallelPayload(BlockPos pos, boolean parallel) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<SetStressParallelPayload> TYPE = new CustomPacketPayload.Type<>(
            ResourceLocation.fromNamespaceAndPath(MekanicalCreate.MOD_ID, "set_stress_parallel"));

    public static final StreamCodec<ByteBuf, SetStressParallelPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetStressParallelPayload::pos,
            ByteBufCodecs.BOOL, SetStressParallelPayload::parallel,
            SetStressParallelPayload::new);

    @Override
    public CustomPacketPayload.Type<SetStressParallelPayload> type() {
        return TYPE;
    }

    public void handle(IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            Level level = player.level();
            // 与 SetStressSocketPayload 相同的距离上限（8 格）。
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (level.getBlockEntity(pos) instanceof SimulationChamberBlockEntity machine
                    && level.getBlockState(pos).getBlock() instanceof BlockMekanicalMachine) {
                machine.setStressParallel(parallel);
            }
        });
    }
}