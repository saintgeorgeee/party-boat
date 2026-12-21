package com.saintgeorgee.partyboat;

import net.minecraft.util.Identifier;

public final class PartyBoatProtocol {
	public static final String MOD_ID = "partyboat";
	public static final int VERSION = 2;
	public static final Identifier HELLO = Identifier.of(MOD_ID, "hello");
	public static final Identifier INPUT = Identifier.of(MOD_ID, "input");
	public static final Identifier COMBINED_INPUT = Identifier.of(MOD_ID, "combined_input");

	private PartyBoatProtocol() {
	}
}
