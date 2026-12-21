package com.saintgeorgee.partyboat.client;

import com.saintgeorgee.partyboat.PartyBoatInputState;

public final class PartyBoatClientState {
	private static final int INPUT_TIMEOUT_TICKS = 20;
	private static int boatEntityId = -1;
	private static PartyBoatInputState combinedInput = PartyBoatInputState.EMPTY;
	private static int remainingTicks;
	private static boolean hostSteers;

	private PartyBoatClientState() {
	}

	public static void receiveCombinedInput(int boatId, PartyBoatInputState input, boolean steering) {
		if (boatId < 0) {
			clear();
			return;
		}
		hostSteers = steering;
		boatEntityId = boatId;
		combinedInput = input;
		remainingTicks = INPUT_TIMEOUT_TICKS;
	}

	public static PartyBoatInputState inputForBoat(int boatId, PartyBoatInputState local) {
		if (remainingTicks == 0 || boatEntityId != boatId) {
			return local;
		}
		PartyBoatInputState throttle = hostSteers ? combinedInput : local;
		PartyBoatInputState steering = hostSteers ? local : combinedInput;
		return new PartyBoatInputState(throttle.forward(), throttle.back(), steering.left(), steering.right());
	}

	public static void tick() {
		if (remainingTicks > 0 && --remainingTicks == 0) {
			clear();
		}
	}

	public static void clear() {
		boatEntityId = -1;
		combinedInput = PartyBoatInputState.EMPTY;
		remainingTicks = 0;
	}
}
