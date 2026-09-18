package com.saintgeorgee.partyboat.client;

import com.saintgeorgee.partyboat.PartyBoatInputState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;

public final class PartyBoatClient implements ClientModInitializer {
	private static final int INPUT_HEARTBEAT_TICKS = 5;
	private PartyBoatInputState lastInput = PartyBoatInputState.EMPTY;
	private int ticksSinceInput;

	@Override
	public void onInitializeClient() {
		PartyBoatClientNetworking.registerPayloads();
		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> PartyBoatClientNetworking.sendHello());
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			lastInput = PartyBoatInputState.EMPTY;
			ticksSinceInput = 0;
			PartyBoatClientState.clear();
		});
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(MinecraftClient client) {
		if (client.player == null || client.getNetworkHandler() == null) {
			return;
		}
		PartyBoatInputState input = new PartyBoatInputState(
				client.options.forwardKey.isPressed(),
				client.options.backKey.isPressed(),
				client.options.leftKey.isPressed(),
				client.options.rightKey.isPressed());
		ticksSinceInput++;
		if (!input.sameAs(lastInput) || ticksSinceInput >= INPUT_HEARTBEAT_TICKS) {
			PartyBoatClientNetworking.sendInput(input);
			lastInput = input;
			ticksSinceInput = 0;
		}
		PartyBoatClientState.tick();
	}
}
