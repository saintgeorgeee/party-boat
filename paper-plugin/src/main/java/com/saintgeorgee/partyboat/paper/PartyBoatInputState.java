package com.saintgeorgee.partyboat.paper;

record PartyBoatInputState(boolean forward, boolean back, boolean left, boolean right) {
	static final PartyBoatInputState EMPTY = new PartyBoatInputState(false, false, false, false);
}
