package com.saintgeorgee.partyboat.paper;

import java.util.UUID;

final class PartyBoatParty {
	private final UUID hostUuid;
	private final UUID memberUuid;
	private PartyBoatInputState hostInput = PartyBoatInputState.EMPTY;
	private PartyBoatInputState memberInput = PartyBoatInputState.EMPTY;
	private int hostInputAge;
	private int memberInputAge;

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

	boolean contains(UUID playerUuid) {
		return hostUuid.equals(playerUuid) || memberUuid.equals(playerUuid);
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
		return new PartyBoatInputState(hostInput.forward(), hostInput.back(), memberInput.left(), memberInput.right());
	}
}
