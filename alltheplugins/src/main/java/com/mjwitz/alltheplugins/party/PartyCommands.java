package com.mjwitz.alltheplugins.party;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class PartyCommands implements CommandExecutor {

    private PartyManager partyManager;

    public PartyCommands(PartyManager partyManager) {
        this.partyManager = partyManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this command.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length == 0) {
            // TODO: Send help message
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "create":
                if (partyManager.getParty(player) != null) {
                    player.sendMessage("You are already in a party.");
                } else {
                    partyManager.createParty(player);
                    partyManager.updateScoreboard(partyManager.getParty(player));
                    player.sendMessage("You have created a party.");
                }
                break;
            case "invite":
                if (partyManager.getParty(player) == null || !partyManager.getParty(player).isOwner(player)) {
                    player.sendMessage("You are not the owner of a party.");
                    return true;
                }

                if (args.length < 2) {
                    player.sendMessage("Usage: /party invite <player>");
                    return true;
                }

                Player target = player.getServer().getPlayer(args[1]);
                if (target == null || !target.isOnline()) {
                    player.sendMessage("Player not found or is not online.");
                    return true;
                }

                Party party = partyManager.getParty(player);
                if (party.isMember(target)) {
                    player.sendMessage("That player is already in your party.");
                    return true;
                }

                if (party.isInvited(target)) {
                    player.sendMessage("You have already invited that player.");
                    return true;
                }

                party.addInvited(target);
                player.sendMessage("You have invited " + target.getName() + " to your party.");
                target.sendMessage("You have been invited to " + player.getName() + "'s party. Type /party accept to join.");
                break;
            case "accept":
                Party invitedParty = null;
                for (Party p : partyManager.getParties()) {
                    if (p.isInvited(player)) {
                        invitedParty = p;
                        break;
                    }
                }

                if (invitedParty == null) {
                    player.sendMessage("You have not been invited to a party.");
                    return true;
                }

                if (partyManager.getParty(player) != null) {
                    player.sendMessage("You are already in a party.");
                    return true;
                }

                invitedParty.removeInvited(player);
                invitedParty.addMember(player);
                partyManager.updateScoreboard(invitedParty);
                player.sendMessage("You have joined the party.");
                break;
            case "kick":
                Party partyToKickFrom = partyManager.getParty(player);
                if (partyToKickFrom == null || !partyToKickFrom.isOwner(player)) {
                    player.sendMessage("You are not the owner of a party.");
                    return true;
                }

                if (args.length < 2) {
                    player.sendMessage("Usage: /party kick <player>");
                    return true;
                }

                Player playerToKick = player.getServer().getPlayer(args[1]);
                if (playerToKick == null || !playerToKick.isOnline() || !partyToKickFrom.isMember(playerToKick)) {
                    player.sendMessage("That player is not in your party.");
                    return true;
                }

                if (playerToKick.equals(player)) {
                    player.sendMessage("You cannot kick yourself.");
                    return true;
                }

                partyToKickFrom.removeMember(playerToKick);
                partyManager.updateScoreboard(partyToKickFrom);
                player.sendMessage("You have kicked " + playerToKick.getName() + " from the party.");
                playerToKick.sendMessage("You have been kicked from the party.");
                break;
            case "leave":
                Party partyToLeave = partyManager.getParty(player);
                if (partyToLeave == null) {
                    player.sendMessage("You are not in a party.");
                    return true;
                }

                if (partyToLeave.isOwner(player)) {
                    for (UUID memberId : partyToLeave.getMembers()) {
                        Player member = player.getServer().getPlayer(memberId);
                        if (member != null) {
                            member.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
                            member.sendMessage("The party has been disbanded.");
                        }
                    }
                    partyManager.disbandParty(partyToLeave);
                } else {
                    partyToLeave.removeMember(player);
                    partyManager.updateScoreboard(partyToLeave);
                    player.sendMessage("You have left the party.");
                }
                break;
            case "tp":
                Party partyToTeleportIn = partyManager.getParty(player);
                if (partyToTeleportIn == null) {
                    player.sendMessage("You are not in a party.");
                    return true;
                }

                if (args.length < 2) {
                    player.sendMessage("Usage: /party tp <player>");
                    return true;
                }

                Player targetToTeleportTo = player.getServer().getPlayer(args[1]);
                if (targetToTeleportTo == null || !targetToTeleportTo.isOnline() || !partyToTeleportIn.isMember(targetToTeleportTo)) {
                    player.sendMessage("That player is not in your party.");
                    return true;
                }

                if (targetToTeleportTo.equals(player)) {
                    player.sendMessage("You cannot teleport to yourself.");
                    return true;
                }

                player.teleport(targetToTeleportTo.getLocation());
                player.sendMessage("You have been teleported to " + targetToTeleportTo.getName() + ".");
                break;
            default:
                // TODO: Send help message
                break;
        }

        return true;
    }
}
