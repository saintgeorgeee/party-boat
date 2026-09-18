package com.saintgeorgee.partyboat.client;

import com.saintgeorgee.partyboat.PartyBoatInputState;

public final class PartyBoatClientState {
	private static final int INPUT_TIMEOUT_TICKS = 20;
	private static int boatEntityId = -1;
	private static PartyBoatInputState combinedInput = PartyBoatInputState.EMPTY;
	private static int remainingTicks;

	private PartyBoatClientState() {
	}

	public static void receiveCombinedInput(int boatId, PartyBoatInputState input) {
		boatEntityId = boatId;
		combinedInput = input;
		remainingTicks = INPUT_TIMEOUT_TICKS;
	}

	public static PartyBoatInputState inputForBoat(int boatId, PartyBoatInputState fallback) {
		return remainingTicks > 0 && boatEntityId == boatId ? combinedInput : fallback;
	}

	public static void tick() {
		if (remainingTicks > 0 && --remainingTicks == 0) {
			boatEntityId = -1;
			combinedInput = PartyBoatInputState.EMPTY;
		}
	}

	public static void clear() {
		boatEntityId = -1;
		combinedInput = PartyBoatInputState.EMPTY;
		remainingTicks = 0;
	}
}
