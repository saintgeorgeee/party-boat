package com.saintgeorgee.partyboat;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record PartyBoatHelloPayload(int protocolVersion) implements CustomPayload {
	public static final CustomPayload.Id<PartyBoatHelloPayload> ID = new CustomPayload.Id<>(PartyBoatProtocol.HELLO);
	public static final PacketCodec<RegistryByteBuf, PartyBoatHelloPayload> CODEC =
			CustomPayload.codecOf((payload, buf) -> buf.writeVarInt(payload.protocolVersion), buf -> new PartyBoatHelloPayload(buf.readVarInt()));

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
