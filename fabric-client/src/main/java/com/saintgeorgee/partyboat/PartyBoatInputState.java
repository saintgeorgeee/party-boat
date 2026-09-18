package com.saintgeorgee.partyboat;

public record PartyBoatInputState(boolean forward, boolean back, boolean left, boolean right) {
	public static final PartyBoatInputState EMPTY = new PartyBoatInputState(false, false, false, false);

	public boolean anyPressed() {
		return forward || back || left || right;
	}

	public boolean sameAs(PartyBoatInputState other) {
		return forward == other.forward
				&& back == other.back
				&& left == other.left
				&& right == other.right;
	}

	public String debugString() {
		return "F=" + forward + " B=" + back + " L=" + left + " R=" + right;
	}
}
