package com.saintgeorgee.partyboat;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record PartyBoatCombinedInputPayload(int boatEntityId, PartyBoatInputState input, boolean hostSteers) implements CustomPayload {
	public static final CustomPayload.Id<PartyBoatCombinedInputPayload> ID = new CustomPayload.Id<>(PartyBoatProtocol.COMBINED_INPUT);
	public static final PacketCodec<RegistryByteBuf, PartyBoatCombinedInputPayload> CODEC = CustomPayload.codecOf(
			(payload, buf) -> {
				buf.writeVarInt(payload.boatEntityId);
				buf.writeBoolean(payload.input.forward());
				buf.writeBoolean(payload.input.back());
				buf.writeBoolean(payload.input.left());
				buf.writeBoolean(payload.input.right());
				buf.writeBoolean(payload.hostSteers());
			},
			buf -> new PartyBoatCombinedInputPayload(buf.readVarInt(), new PartyBoatInputState(
					buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean()), buf.readBoolean()));

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}
}
