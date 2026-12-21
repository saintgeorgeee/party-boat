package com.saintgeorgee.partyboat.client;

import com.saintgeorgee.partyboat.PartyBoatCombinedInputPayload;
import com.saintgeorgee.partyboat.PartyBoatHelloPayload;
import com.saintgeorgee.partyboat.PartyBoatInputPayload;
import com.saintgeorgee.partyboat.PartyBoatInputState;
import com.saintgeorgee.partyboat.PartyBoatProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public final class PartyBoatClientNetworking {
	private PartyBoatClientNetworking() {
	}

	public static void registerPayloads() {
		PayloadTypeRegistry.playC2S().register(PartyBoatHelloPayload.ID, PartyBoatHelloPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(PartyBoatInputPayload.ID, PartyBoatInputPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(PartyBoatCombinedInputPayload.ID, PartyBoatCombinedInputPayload.CODEC);
		// Fabric advertises receiver channels to vanilla/Paper servers through minecraft:register.
		// The Paper payload itself is decoded by PluginPayloadS2CPacketMixin before this receiver runs.
		ClientPlayNetworking.registerGlobalReceiver(PartyBoatCombinedInputPayload.ID, (payload, context) ->
				PartyBoatClientState.receiveCombinedInput(payload.boatEntityId(), payload.input(), payload.hostSteers()));
	}

	public static void sendHello() {
		ClientPlayNetworking.send(new PartyBoatHelloPayload(PartyBoatProtocol.VERSION));
	}

	public static void sendInput(PartyBoatInputState input) {
		ClientPlayNetworking.send(new PartyBoatInputPayload(input.forward(), input.back(), input.left(), input.right()));
	}
}
