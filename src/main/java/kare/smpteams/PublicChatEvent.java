package kare.smpteams;

import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.jetbrains.annotations.NotNull;

/** A player message that SMPTeams delivered to public Minecraft chat. */
public final class PublicChatEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final String username;
    private final String teamName;
    private final Component message;

    PublicChatEvent(UUID playerId, String username, String teamName, Component message) {
        this.playerId = playerId;
        this.username = username;
        this.teamName = teamName;
        this.message = message;
    }

    public UUID playerId() {
        return playerId;
    }

    public String username() {
        return username;
    }

    /** The name of the sender's team, or null when they are in none. */
    public String teamName() {
        return teamName;
    }

    public Component message() {
        return message;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
