package com.saintgeorgee.partyboat.paper;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PartyBoatPaperPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter, PluginMessageListener {
	private static final long INVITE_LIFETIME_MILLIS = 120_000L;
	private static final int PARTIES_PER_PAGE = 45;

	private final Map<UUID, Integer> clientVersions = new HashMap<>();
	private final Map<UUID, PendingInvite> invitesByTarget = new HashMap<>();
	private final Map<UUID, PartyBoatParty> partiesByPlayer = new HashMap<>();
	private boolean partyBoatEnabled;

	@Override
	public void onEnable() {
		saveDefaultConfig();
		partyBoatEnabled = getConfig().getBoolean("party-boat-enabled", true);
		getServer().getPluginManager().registerEvents(this, this);
		getServer().getMessenger().registerIncomingPluginChannel(this, PartyBoatProtocol.HELLO_CHANNEL, this);
		getServer().getMessenger().registerIncomingPluginChannel(this, PartyBoatProtocol.INPUT_CHANNEL, this);
		getServer().getMessenger().registerOutgoingPluginChannel(this, PartyBoatProtocol.COMBINED_INPUT_CHANNEL);
		Objects.requireNonNull(getCommand("partyboat")).setExecutor(this);
		Objects.requireNonNull(getCommand("partyboat")).setTabCompleter(this);
		getServer().getScheduler().runTaskTimer(this, this::tickParties, 1L, 1L);
		getLogger().info("Party Boat Paper is enabled.");
	}

	@Override
	public void onDisable() {
		for (PartyBoatParty party : new HashSet<>(partiesByPlayer.values())) {
			Player host = getServer().getPlayer(party.hostUuid());
			if (host != null) {
				sendCombinedInput(host, -1, PartyBoatInputState.EMPTY);
			}
		}
		partiesByPlayer.clear();
		invitesByTarget.clear();
		clientVersions.clear();
		getServer().getMessenger().unregisterIncomingPluginChannel(this);
		getServer().getMessenger().unregisterOutgoingPluginChannel(this);
	}

	@Override
	public void onPluginMessageReceived(String channel, Player player, byte[] message) {
		if (PartyBoatProtocol.HELLO_CHANNEL.equals(channel)) {
			int version = readVarInt(message);
			if (version == 1 || version == PartyBoatProtocol.VERSION) {
				clientVersions.put(player.getUniqueId(), version);
			}
			return;
		}
		if (!PartyBoatProtocol.INPUT_CHANNEL.equals(channel) || message.length != 4 || !hasPartyBoatMod(player)) {
			return;
		}
		PartyBoatParty party = partiesByPlayer.get(player.getUniqueId());
		if (party != null) {
			party.setInput(player.getUniqueId(), new PartyBoatInputState(message[0] != 0, message[1] != 0, message[2] != 0, message[3] != 0));
		}
	}

	@Override
	public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
		if (!(sender instanceof Player player)) {
			sender.sendMessage(Component.text("Only players can use Party Boat.", NamedTextColor.WHITE));
			return true;
		}
		if (!player.hasPermission("partyboat.use")) {
			message(player, Component.text("You do not have permission to use Party Boat.", NamedTextColor.WHITE));
			return true;
		}
		if (args.length == 0) {
			message(player, "Use /partyboat invite <player>, accept, decline, switch or leave.");
			return true;
		}
		if (!partyBoatEnabled && !(args.length == 1 && args[0].equalsIgnoreCase("operator") && player.isOp())) {
			message(player, Component.text("Party Boat is currently disabled by a server operator.", NamedTextColor.WHITE));
			return true;
		}
		if (args.length == 1 && args[0].equalsIgnoreCase("accept")) {
			acceptInvite(player);
			return true;
		}
		if (args.length == 1 && args[0].equalsIgnoreCase("decline")) {
			declineInvite(player);
			return true;
		}
		if (args.length == 1 && args[0].equalsIgnoreCase("switch")) {
			switchControls(player);
			return true;
		}
		if (args.length == 1 && args[0].equalsIgnoreCase("leave")) {
			leaveParty(player, player.getName() + " left the Party Boat party.");
			return true;
		}
		if (args.length == 1 && args[0].equalsIgnoreCase("operator")) {
			if (!player.isOp()) {
				message(player, Component.text("Only server operators can open the Party Boat panel.", NamedTextColor.WHITE));
				return true;
			}
			openOperatorPanel(player, 0);
			return true;
		}
		if (args.length != 2 || !args[0].equalsIgnoreCase("invite")) {
			message(player, Component.text("Usage: /partyboat invite <player>", NamedTextColor.WHITE));
			return true;
		}
		Player target = getServer().getPlayerExact(args[1]);
		if (target == null) {
			message(player, Component.text("That player is not online.", NamedTextColor.WHITE));
			return true;
		}
		invite(player, target);
		return true;
	}

	@Override
	public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
		if (args.length == 1) {
			return List.of("invite", "accept", "decline", "switch", "leave", "operator");
		}
		if (args.length == 2 && args[0].equalsIgnoreCase("invite")) {
			List<String> options = new ArrayList<>();
			for (Player online : getServer().getOnlinePlayers()) {
				options.add(online.getName());
			}
			return options;
		}
		return List.of();
	}

	@EventHandler
	private void onVehicleEnter(VehicleEnterEvent event) {
		if (event.getEntered() instanceof Player player) {
			getServer().getScheduler().runTask(this, () -> ensureMemberMounted(partiesByPlayer.get(player.getUniqueId())));
		}
	}

	@EventHandler
	private void onPlayerQuit(PlayerQuitEvent event) {
		UUID playerUuid = event.getPlayer().getUniqueId();
		clientVersions.remove(playerUuid);
		invitesByTarget.remove(playerUuid);
		invitesByTarget.entrySet().removeIf(entry -> entry.getValue().hostUuid().equals(playerUuid));
		leaveParty(event.getPlayer(), null);
	}

	private void invite(Player host, Player target) {
		if (!partyBoatEnabled) {
			message(host, Component.text("Party Boat is currently disabled by a server operator.", NamedTextColor.WHITE));
			return;
		}
		if (host.equals(target)) {
			message(host, Component.text("You cannot invite yourself.", NamedTextColor.WHITE));
			return;
		}
		if (!hasPartyBoatMod(host) || !hasPartyBoatMod(target)) {
			message(host, Component.text("Both players must have the Party Boat client mod installed.", NamedTextColor.WHITE));
			return;
		}
		if (partiesByPlayer.containsKey(host.getUniqueId()) || partiesByPlayer.containsKey(target.getUniqueId())) {
			message(host, Component.text("Both players must be outside an existing Party Boat party.", NamedTextColor.WHITE));
			return;
		}
		if (hasOutgoingInvite(host.getUniqueId())) {
			message(host, Component.text("You already have a pending Party Boat invite.", NamedTextColor.WHITE));
			return;
		}
		if (hasPendingInvite(target.getUniqueId())) {
			message(host, Component.text(target.getName() + " already has a pending Party Boat invite.", NamedTextColor.WHITE));
			return;
		}
		invitesByTarget.put(target.getUniqueId(), new PendingInvite(host.getUniqueId(), System.currentTimeMillis() + INVITE_LIFETIME_MILLIS));
		message(host, Component.text("Party invitation sent to ", NamedTextColor.WHITE)
				.append(Component.text(target.getName(), NamedTextColor.AQUA))
				.append(Component.text(".", NamedTextColor.WHITE)));
		Component accept = Component.text("[ACCEPT]", NamedTextColor.AQUA)
				.clickEvent(ClickEvent.runCommand("/partyboat accept"))
				.hoverEvent(HoverEvent.showText(Component.text("Join " + host.getName() + "'s Party Boat", NamedTextColor.WHITE)));
		Component decline = Component.text("[DECLINE]", NamedTextColor.WHITE)
				.clickEvent(ClickEvent.runCommand("/partyboat decline"))
				.hoverEvent(HoverEvent.showText(Component.text("Decline this Party Boat invitation", NamedTextColor.WHITE)));
		message(target, Component.text(host.getName(), NamedTextColor.AQUA)
				.append(Component.text(" invited you to a Party Boat.", NamedTextColor.WHITE))
				.append(Component.space())
				.append(accept)
				.append(Component.space())
				.append(decline));
	}

	private void acceptInvite(Player member) {
		if (!partyBoatEnabled) {
			message(member, Component.text("Party Boat is currently disabled by a server operator.", NamedTextColor.WHITE));
			return;
		}
		PendingInvite invite = invitesByTarget.remove(member.getUniqueId());
		if (invite == null || invite.expiresAtMillis() < System.currentTimeMillis()) {
			message(member, Component.text("You have no valid Party Boat invite.", NamedTextColor.WHITE));
			return;
		}
		Player host = getServer().getPlayer(invite.hostUuid());
		if (host == null || !hasPartyBoatMod(host) || !hasPartyBoatMod(member)) {
			message(member, Component.text("That Party Boat invite is no longer available.", NamedTextColor.WHITE));
			return;
		}
		if (partiesByPlayer.containsKey(host.getUniqueId()) || partiesByPlayer.containsKey(member.getUniqueId())) {
			message(member, Component.text("One of the players is already in a Party Boat party.", NamedTextColor.WHITE));
			return;
		}
		PartyBoatParty party = new PartyBoatParty(host.getUniqueId(), member.getUniqueId());
		partiesByPlayer.put(host.getUniqueId(), party);
		partiesByPlayer.put(member.getUniqueId(), party);
		message(host, Component.text(member.getName(), NamedTextColor.AQUA)
				.append(Component.text(" joined your Party Boat. Regular: you steer (A/D).", NamedTextColor.WHITE)));
		message(member, Component.text("Joined ", NamedTextColor.WHITE)
				.append(Component.text(host.getName(), NamedTextColor.AQUA))
				.append(Component.text("'s Party Boat. Regular: you control throttle (W/S).", NamedTextColor.WHITE)));
		ensureMemberMounted(party);
	}

	private void switchControls(Player player) {
		PartyBoatParty party = partiesByPlayer.get(player.getUniqueId());
		if (party == null) {
			message(player, "You are not in a Party Boat party.");
			return;
		}
		if (!party.hostUuid().equals(player.getUniqueId())) {
			message(player, "Only the host can switch controls.");
			return;
		}
		party.switchControls();
		Player member = getServer().getPlayer(party.memberUuid());
		String stance = party.hostSteers() ? "Regular" : "Goofy";
		String steer = stance + ": you steer (A/D).";
		String throttle = stance + ": you control throttle (W/S).";
		message(player, party.hostSteers() ? steer : throttle);
		if (member != null) {
			message(member, party.hostSteers() ? throttle : steer);
		}
	}

	private void declineInvite(Player member) {
		PendingInvite invite = invitesByTarget.remove(member.getUniqueId());
		if (invite == null || invite.expiresAtMillis() < System.currentTimeMillis()) {
			message(member, Component.text("You have no valid Party Boat invite.", NamedTextColor.WHITE));
			return;
		}
		Player host = getServer().getPlayer(invite.hostUuid());
		message(member, Component.text("Party Boat invitation declined.", NamedTextColor.WHITE));
		if (host != null) {
			message(host, Component.text(member.getName(), NamedTextColor.AQUA)
					.append(Component.text(" declined your Party Boat invitation.", NamedTextColor.WHITE)));
		}
	}

	private void leaveParty(Player player, String reason) {
		PartyBoatParty party = partiesByPlayer.remove(player.getUniqueId());
		if (party == null) {
			if (reason != null) {
				message(player, "You are not in a Party Boat party.");
			}
			return;
		}
		partiesByPlayer.remove(party.hostUuid());
		partiesByPlayer.remove(party.memberUuid());
		Player host = getServer().getPlayer(party.hostUuid());
		Player member = getServer().getPlayer(party.memberUuid());
		if (host != null) {
			sendCombinedInput(host, -1, PartyBoatInputState.EMPTY);
		}
		if (reason != null) {
			if (host != null && !host.equals(player)) {
				message(host, reason);
			}
			if (member != null && !member.equals(player)) {
				message(member, reason);
			}
			message(player, "You left the Party Boat party.");
		}
	}

	private void tickParties() {
		for (PartyBoatParty party : new HashSet<>(partiesByPlayer.values())) {
			Player host = getServer().getPlayer(party.hostUuid());
			Player member = getServer().getPlayer(party.memberUuid());
			if (host == null || member == null) {
				if (host != null) {
					leaveParty(host, "Party Boat ended because a player disconnected.");
				} else if (member != null) {
					leaveParty(member, "Party Boat ended because a player disconnected.");
				}
				continue;
			}
			party.tick();
			Boat boat = ensureMemberMounted(party);
			if (boat != null) {
				sendCombinedInput(host, boat.getEntityId(), party.combinedInput());
			}
		}
	}

	private Boat ensureMemberMounted(PartyBoatParty party) {
		if (party == null) {
			return null;
		}
		Player host = getServer().getPlayer(party.hostUuid());
		Player member = getServer().getPlayer(party.memberUuid());
		if (host == null || member == null || !(host.getVehicle() instanceof Boat boat)) {
			return null;
		}
		List<Entity> passengers = boat.getPassengers();
		if (passengers.isEmpty() || !passengers.getFirst().equals(host)) {
			return null;
		}
		if (member.getVehicle() == boat) {
			return boat;
		}
		if (member.isInsideVehicle()) {
			member.leaveVehicle();
		}
		Location seatLocation = boat.getLocation();
		member.teleport(seatLocation);
		boat.addPassenger(member);
		return member.getVehicle() == boat ? boat : null;
	}

	private boolean hasPartyBoatMod(Player player) {
		return clientVersions.containsKey(player.getUniqueId());
	}

	private boolean hasOutgoingInvite(UUID hostUuid) {
		return invitesByTarget.values().stream().anyMatch(invite -> invite.hostUuid().equals(hostUuid) && invite.expiresAtMillis() >= System.currentTimeMillis());
	}

	private boolean hasPendingInvite(UUID targetUuid) {
		PendingInvite invite = invitesByTarget.get(targetUuid);
		return invite != null && invite.expiresAtMillis() >= System.currentTimeMillis();
	}

	@EventHandler
	private void onOperatorInventoryClick(InventoryClickEvent event) {
		if (!(event.getWhoClicked() instanceof Player player) || event.getRawSlot() < 0 || event.getRawSlot() >= event.getInventory().getSize()) {
			return;
		}
		if (event.getInventory().getHolder() instanceof PartyBoatOperatorInventory panel) {
			event.setCancelled(true);
			PartyReference party = panel.partyAt(event.getRawSlot());
			if (party != null) {
				openStopConfirmation(player, party, panel.page());
				return;
			}
			if (event.getRawSlot() == 45 && panel.page() > 0) {
				openOperatorPanel(player, panel.page() - 1);
			} else if (event.getRawSlot() == 48) {
				setPartyBoatEnabled(!partyBoatEnabled, player);
				openOperatorPanel(player, panel.page());
			} else if (event.getRawSlot() == 49) {
				openOperatorPanel(player, panel.page());
			} else if (event.getRawSlot() == 53 && (panel.page() + 1) * PARTIES_PER_PAGE < currentParties().size()) {
				openOperatorPanel(player, panel.page() + 1);
			} else if (event.getRawSlot() == 50) {
				player.closeInventory();
			}
			return;
		}
		if (event.getInventory().getHolder() instanceof PartyBoatStopConfirmationInventory confirmation) {
			event.setCancelled(true);
			if (event.getRawSlot() == 11) {
				PartyBoatParty party = partiesByPlayer.get(confirmation.party().hostUuid());
				if (party == null || !party.memberUuid().equals(confirmation.party().memberUuid())) {
					message(player, Component.text("That Party Boat session has already ended.", NamedTextColor.WHITE));
				} else {
					endPartyByOperator(party, player);
				}
				openOperatorPanel(player, confirmation.returnPage());
			} else if (event.getRawSlot() == 15) {
				openOperatorPanel(player, confirmation.returnPage());
			}
		}
	}

	@EventHandler
	private void onOperatorInventoryDrag(InventoryDragEvent event) {
		if (event.getInventory().getHolder() instanceof PartyBoatOperatorInventory || event.getInventory().getHolder() instanceof PartyBoatStopConfirmationInventory) {
			event.setCancelled(true);
		}
	}

	private void openOperatorPanel(Player player, int requestedPage) {
		List<PartyBoatParty> parties = currentParties();
		int maxPage = Math.max(0, (parties.size() - 1) / PARTIES_PER_PAGE);
		int page = Math.clamp(requestedPage, 0, maxPage);
		PartyBoatOperatorInventory holder = new PartyBoatOperatorInventory(page);
		Inventory inventory = Bukkit.createInventory(holder, 54, Component.text("Party Boat Operator", NamedTextColor.DARK_AQUA));
		holder.setInventory(inventory);

		for (int slot = 0; slot < PARTIES_PER_PAGE; slot++) {
			int partyIndex = page * PARTIES_PER_PAGE + slot;
			if (partyIndex < parties.size()) {
				PartyBoatParty party = parties.get(partyIndex);
				holder.setParty(slot, new PartyReference(party.hostUuid(), party.memberUuid()));
				inventory.setItem(slot, createPartyItem(party, partyIndex + 1));
			} else {
				inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Component.text(" ", NamedTextColor.GRAY), List.of()));
			}
		}
		inventory.setItem(45, item(Material.ARROW, Component.text("Previous page", NamedTextColor.YELLOW), List.of(Component.text("Page " + page + " of " + (maxPage + 1), NamedTextColor.GRAY))));
		inventory.setItem(48, item(partyBoatEnabled ? Material.LEVER : Material.REDSTONE_TORCH,
				Component.text("Party Boat: " + (partyBoatEnabled ? "ENABLED" : "DISABLED"), partyBoatEnabled ? NamedTextColor.GREEN : NamedTextColor.RED), List.of(
					Component.text("Click to " + (partyBoatEnabled ? "disable" : "enable") + " Party Boat", NamedTextColor.GRAY),
					Component.text(partyBoatEnabled ? "Active parties will end when disabled" : "New party invitations are blocked", NamedTextColor.GRAY))));
		inventory.setItem(49, item(Material.CLOCK, Component.text("Refresh", NamedTextColor.AQUA), List.of(
				Component.text(parties.size() + " active party boat" + (parties.size() == 1 ? "" : "s"), NamedTextColor.GRAY),
				Component.text("Page " + (page + 1) + " of " + (maxPage + 1), NamedTextColor.GRAY))));
		inventory.setItem(50, item(Material.BARRIER, Component.text("Close", NamedTextColor.RED), List.of()));
		inventory.setItem(53, item(Material.ARROW, Component.text("Next page", NamedTextColor.YELLOW), List.of(Component.text("Page " + (page + 2) + " of " + (maxPage + 1), NamedTextColor.GRAY))));
		player.openInventory(inventory);
	}

	private void openStopConfirmation(Player player, PartyReference party, int returnPage) {
		PartyBoatStopConfirmationInventory holder = new PartyBoatStopConfirmationInventory(party, returnPage);
		Inventory inventory = Bukkit.createInventory(holder, 27, Component.text("Stop Party Boat?", NamedTextColor.DARK_RED));
		holder.setInventory(inventory);
		for (int slot = 0; slot < inventory.getSize(); slot++) {
			inventory.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, Component.text(" ", NamedTextColor.GRAY), List.of()));
		}
		Player host = getServer().getPlayer(party.hostUuid());
		Player member = getServer().getPlayer(party.memberUuid());
		inventory.setItem(4, item(Material.OAK_BOAT, Component.text("End this Party Boat session?", NamedTextColor.YELLOW), List.of(
				Component.text("Host: " + (host == null ? "Offline" : host.getName()), NamedTextColor.AQUA),
				Component.text("Member: " + (member == null ? "Offline" : member.getName()), NamedTextColor.LIGHT_PURPLE))));
		inventory.setItem(11, item(Material.RED_WOOL, Component.text("End Party", NamedTextColor.RED), List.of(Component.text("Stops shared controls for both players", NamedTextColor.GRAY))));
		inventory.setItem(15, item(Material.LIME_WOOL, Component.text("Keep Party", NamedTextColor.GREEN), List.of(Component.text("Return without changing the session", NamedTextColor.GRAY))));
		player.openInventory(inventory);
	}

	private void setPartyBoatEnabled(boolean enabled, Player operator) {
		partyBoatEnabled = enabled;
		getConfig().set("party-boat-enabled", enabled);
		saveConfig();
		if (enabled) {
			message(operator, Component.text("Party Boat is now enabled.", NamedTextColor.WHITE));
			return;
		}
		for (PartyBoatParty party : currentParties()) {
			endParty(party, Component.text("Your Party Boat session was ended because Party Boat was disabled by an operator.", NamedTextColor.WHITE));
		}
		message(operator, Component.text("Party Boat is now disabled. Active sessions were ended.", NamedTextColor.WHITE));
	}

	private void endPartyByOperator(PartyBoatParty party, Player operator) {
		endParty(party, Component.text("Your Party Boat session was ended by a server operator.", NamedTextColor.WHITE));
		message(operator, Component.text("Party Boat session ended.", NamedTextColor.WHITE));
	}

	private void endParty(PartyBoatParty party, Component notice) {
		partiesByPlayer.remove(party.hostUuid());
		partiesByPlayer.remove(party.memberUuid());
		Player host = getServer().getPlayer(party.hostUuid());
		Player member = getServer().getPlayer(party.memberUuid());
		if (host != null) {
			sendCombinedInput(host, -1, PartyBoatInputState.EMPTY);
			message(host, notice);
		}
		if (member != null) {
			message(member, notice);
		}
	}

	private List<PartyBoatParty> currentParties() {
		return new ArrayList<>(new HashSet<>(partiesByPlayer.values()));
	}

	private ItemStack createPartyItem(PartyBoatParty party, int number) {
		Player host = getServer().getPlayer(party.hostUuid());
		Player member = getServer().getPlayer(party.memberUuid());
		Boat boat = host != null && host.getVehicle() instanceof Boat currentBoat && currentBoat.getPassengers().getFirst().equals(host) ? currentBoat : null;
		boolean hostOnBoat = boat != null;
		boolean memberOnBoat = boat != null && member != null && member.getVehicle() == boat;
		String hostName = host == null ? "Offline" : host.getName();
		String memberName = member == null ? "Offline" : member.getName();
		return item(boat == null ? Material.OAK_BOAT : Material.LIME_WOOL,
				Component.text("Party Boat #" + number, boat == null ? NamedTextColor.YELLOW : NamedTextColor.GREEN), List.of(
					Component.text("Host: " + hostName, NamedTextColor.AQUA),
					Component.text("Host on boat: " + (hostOnBoat ? "YES" : "NO"), hostOnBoat ? NamedTextColor.GREEN : NamedTextColor.RED),
					Component.text("Member: " + memberName, NamedTextColor.LIGHT_PURPLE),
					Component.text("Member on boat: " + (memberOnBoat ? "YES" : "NO"), memberOnBoat ? NamedTextColor.GREEN : NamedTextColor.RED),
					Component.text(boat == null ? "Waiting for the host to drive a boat" : "Boat entity: #" + boat.getEntityId(), NamedTextColor.GRAY)));
	}

	private static ItemStack item(Material material, Component name, List<Component> lore) {
		ItemStack stack = new ItemStack(material);
		ItemMeta meta = stack.getItemMeta();
		meta.displayName(name);
		meta.lore(lore);
		stack.setItemMeta(meta);
		return stack;
	}

	private void sendCombinedInput(Player player, int boatEntityId, PartyBoatInputState input) {
		if (!hasPartyBoatMod(player)) {
			return;
		}
		ByteArrayOutputStream output = new ByteArrayOutputStream(9);
		writeVarInt(output, boatEntityId);
		output.write(input.forward() ? 1 : 0);
		output.write(input.back() ? 1 : 0);
		output.write(input.left() ? 1 : 0);
		output.write(input.right() ? 1 : 0);
		// Older drivers consume all four server keys and expect no extra bytes.
		if (clientVersions.get(player.getUniqueId()) >= 2) {
			PartyBoatParty party = partiesByPlayer.get(player.getUniqueId());
			output.write(party != null && party.hostSteers() ? 1 : 0);
		}
		player.sendPluginMessage(this, PartyBoatProtocol.COMBINED_INPUT_CHANNEL, output.toByteArray());
	}

	private static int readVarInt(byte[] input) {
		int value = 0;
		int position = 0;
		for (byte current : input) {
			value |= (current & 0x7F) << position;
			if ((current & 0x80) == 0) {
				return value;
			}
			position += 7;
			if (position >= 32) {
				return -1;
			}
		}
		return -1;
	}

	private static void writeVarInt(ByteArrayOutputStream output, int value) {
		while ((value & ~0x7F) != 0) {
			output.write((value & 0x7F) | 0x80);
			value >>>= 7;
		}
		output.write(value);
	}

	private static void message(Player player, String message) {
		message(player, Component.text(message, NamedTextColor.WHITE));
	}

	private static void message(Player player, Component message) {
		player.sendMessage(Component.text("[Party Boat] ", NamedTextColor.AQUA).append(message));
	}

	private record PendingInvite(UUID hostUuid, long expiresAtMillis) {
	}

	private static final class PartyBoatOperatorInventory implements InventoryHolder {
		private final int page;
		private final Map<Integer, PartyReference> partiesBySlot = new HashMap<>();
		private Inventory inventory;

		private PartyBoatOperatorInventory(int page) {
			this.page = page;
		}

		private int page() {
			return page;
		}

		private void setInventory(Inventory inventory) {
			this.inventory = inventory;
		}

		private void setParty(int slot, PartyReference party) {
			partiesBySlot.put(slot, party);
		}

		private PartyReference partyAt(int slot) {
			return partiesBySlot.get(slot);
		}

		@Override
		public Inventory getInventory() {
			return Objects.requireNonNull(inventory);
		}
	}

	private record PartyReference(UUID hostUuid, UUID memberUuid) {
	}

	private static final class PartyBoatStopConfirmationInventory implements InventoryHolder {
		private final PartyReference party;
		private final int returnPage;
		private Inventory inventory;

		private PartyBoatStopConfirmationInventory(PartyReference party, int returnPage) {
			this.party = party;
			this.returnPage = returnPage;
		}

		private PartyReference party() {
			return party;
		}

		private int returnPage() {
			return returnPage;
		}

		private void setInventory(Inventory inventory) {
			this.inventory = inventory;
		}

		@Override
		public Inventory getInventory() {
			return Objects.requireNonNull(inventory);
		}
	}
}
