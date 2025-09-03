package com.mjwitz.alltheplugins.party;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class PartyListener implements Listener {

    private PartyManager partyManager;

    public PartyListener(PartyManager partyManager) {
        this.partyManager = partyManager;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        Party party = partyManager.getParty(player);

        if (party != null) {
            if (party.isOwner(player)) {
                // Disband party if owner leaves
                partyManager.disbandParty(party);
                for (UUID memberId : party.getMembers()) {
                    Player member = player.getServer().getPlayer(memberId);
                    if (member != null) {
                        member.setScoreboard(Bukkit.getScoreboardManager().getNewScoreboard());
                    }
                }
            } else {
                // Remove member if they leave
                party.removeMember(player);
                partyManager.updateScoreboard(party);
            }
        }
    }
}
