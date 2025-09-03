package com.mjwitz.alltheplugins.party;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

public class PartyManager {

    private List<Party> parties;

    public PartyManager() {
        this.parties = new ArrayList<>();
    }

    public void createParty(Player owner) {
        parties.add(new Party(owner));
    }

    public void disbandParty(Party party) {
        parties.remove(party);
    }

    public Party getParty(Player player) {
        for (Party party : parties) {
            if (party.isMember(player)) {
                return party;
            }
        }
        return null;
    }

    public List<Party> getParties() {
        return parties;
    }

    public void updateScoreboard(Party party) {
        for (UUID memberId : party.getMembers()) {
            Player member = Bukkit.getPlayer(memberId);
            if (member != null) {
                Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
                Objective objective = scoreboard.registerNewObjective("party", "dummy", ChatColor.GOLD + "Party");
                objective.setDisplaySlot(DisplaySlot.SIDEBAR);

                int score = party.getMembers().size();
                for (UUID partyMemberId : party.getMembers()) {
                    Player partyMember = Bukkit.getPlayer(partyMemberId);
                    if (partyMember != null) {
                        objective.getScore(partyMember.getName()).setScore(score--);
                    }
                }

                member.setScoreboard(scoreboard);
            }
        }
    }
}
