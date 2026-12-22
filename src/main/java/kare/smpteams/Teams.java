package kare.smpteams;

import net.kyori.adventure.audience.Audience;
import org.bukkit.Bukkit;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Teams implements Serializable{
    private static final long serialVersionUID = 6729106857305317379L;

    String owner;
    String name;
    long color;
    ArrayList<String> players = new ArrayList<>();
    ArrayList<String> canInvite = new ArrayList<>();
    ArrayList<String> canKick = new ArrayList<>();
    private ArrayList<String> invited;

    Teams(UUID owner, String name, long color){
        this.owner = owner.toString();
        this.name = name;
        this.color = color;
        this.invited = new ArrayList<>();
    }

    public synchronized void addPlayer(UUID p) {
        if (declineInvite(p)) {
            players.add(p.toString());
        }
    }


    public synchronized List<String> getPlayers() {
        return List.copyOf(players);
    }

    public void setCanInvite(UUID p) {
        canInvite.add(p.toString());
    }

    public void removeCanInvite(UUID p) {
        canInvite.remove(p.toString());
    }

    public void setCanKick(UUID p) {
        canKick.add(p.toString());
    }

    public void removeCanKick(UUID p) {
        canKick.remove(p.toString());
    }

    public void invitePlayer(UUID p) {
        if (invited == null)
            invited = new ArrayList<>();
        if (!invitedPlayer(p)) {
            invited.add(p.toString());
        }
    }

    public synchronized boolean containsPlayer(UUID p) {
        var pstring = p.toString();
        return pstring.equals(owner) || players.contains(pstring);
    }

    public boolean playerCanInvite(UUID p) {
        var pstring = p.toString();
        return canInvite.contains(pstring);
    }
    public boolean playerCanKick(UUID p) {
        var pstring = p.toString();
        return canKick.contains(pstring);
    }


    public boolean invitedPlayer(UUID p) {
        return invited != null && invited.contains(p.toString());
    }

    boolean declineInvite(UUID p) {
        return invited != null && invited.remove(p.toString());
    }

    public synchronized void removePlayer(UUID p) {
        players.remove(p.toString());
    }

    synchronized void transferOwnership(UUID successor) {
        int position = players.indexOf(successor.toString());
        if (position < 0) {
            throw new IllegalArgumentException("The new owner must be a team member");
        }
        players.set(position, owner);
        owner = successor.toString();
    }

    public synchronized boolean disband() {
        return players.isEmpty();
    }

    public synchronized Audience getAudience() {
        List<Audience> audiences = new ArrayList<>();

        var own = Bukkit.getPlayer(UUID.fromString(owner));
        if (own != null && own.isOnline())
            audiences.add(own);

        players.forEach(p -> {
            var player = Bukkit.getPlayer(UUID.fromString(p));
            if (player != null && player.isOnline())
                audiences.add(player);
        });

        return Audience.audience(audiences);
    }
}
