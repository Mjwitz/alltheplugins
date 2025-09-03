package com.mjwitz.alltheplugins.party;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.entity.Player;

public class Party {

    private UUID owner;
    private List<UUID> members;
    private List<UUID> invited;

    public Party(Player owner) {
        this.owner = owner.getUniqueId();
        this.members = new ArrayList<>();
        this.invited = new ArrayList<>();
        this.members.add(owner.getUniqueId());
    }

    public UUID getOwner() {
        return owner;
    }

    public List<UUID> getMembers() {
        return members;
    }

    public void addMember(Player player) {
        members.add(player.getUniqueId());
    }

    public void removeMember(Player player) {
        members.remove(player.getUniqueId());
    }

    public boolean isMember(Player player) {
        return members.contains(player.getUniqueId());
    }

    public boolean isOwner(Player player) {
        return owner.equals(player.getUniqueId());
    }
    
    public List<UUID> getInvited() {
        return invited;
    }

    public void addInvited(Player player) {
        invited.add(player.getUniqueId());
    }

    public void removeInvited(Player player) {
        invited.remove(player.getUniqueId());
    }

    public boolean isInvited(Player player) {
        return invited.contains(player.getUniqueId());
    }
}
