package com.saintgeorgee.partyboat.paper;

import java.util.UUID;

final class PartyBoatParty {
	private final UUID hostUuid;
	private final UUID memberUuid;
	private PartyBoatInputState hostInput = PartyBoatInputState.EMPTY;
	private PartyBoatInputState memberInput = PartyBoatInputState.EMPTY;
	private int hostInputAge;
	private int memberInputAge;
	private boolean hostSteers = true;

	PartyBoatParty(UUID hostUuid, UUID memberUuid) {
		this.hostUuid = hostUuid;
		this.memberUuid = memberUuid;
	}

	UUID hostUuid() {
		return hostUuid;
	}

	UUID memberUuid() {
		return memberUuid;
	}

	boolean hostSteers() {
		return hostSteers;
	}

	void switchControls() {
		hostSteers = !hostSteers;
	}

	void setInput(UUID playerUuid, PartyBoatInputState input) {
		if (hostUuid.equals(playerUuid)) {
			hostInput = input;
			hostInputAge = 0;
		} else if (memberUuid.equals(playerUuid)) {
			memberInput = input;
			memberInputAge = 0;
		}
	}

	void tick() {
		if (++hostInputAge > 10) {
			hostInput = PartyBoatInputState.EMPTY;
		}
		if (++memberInputAge > 10) {
			memberInput = PartyBoatInputState.EMPTY;
		}
	}

	PartyBoatInputState combinedInput() {
		PartyBoatInputState throttle = hostSteers ? memberInput : hostInput;
		PartyBoatInputState steering = hostSteers ? hostInput : memberInput;
		return new PartyBoatInputState(throttle.forward(), throttle.back(), steering.left(), steering.right());
	}
}
