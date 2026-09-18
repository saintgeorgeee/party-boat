package com.saintgeorgee.partyboat;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

public record PartyBoatInputPayload(boolean forward, boolean back, boolean left, boolean right) implements CustomPayload {
	public static final CustomPayload.Id<PartyBoatInputPayload> ID = new CustomPayload.Id<>(PartyBoatProtocol.INPUT);
	public static final PacketCodec<RegistryByteBuf, PartyBoatInputPayload> CODEC = CustomPayload.codecOf(
			(payload, buf) -> {
				buf.writeBoolean(payload.forward);
				buf.writeBoolean(payload.back);
				buf.writeBoolean(payload.left);
				buf.writeBoolean(payload.right);
			},
			buf -> new PartyBoatInputPayload(buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean()));

	@Override
	public Id<? extends CustomPayload> getId() {
		return ID;
	}

	public PartyBoatInputState toInputState() {
		return new PartyBoatInputState(forward, back, left, right);
	}
}
