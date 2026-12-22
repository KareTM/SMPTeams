package kare.smpteams;

import java.util.Objects;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;

/** Allows a plugin to decorate the player list name that SMPTeams is about to set. */
public final class TeamTabListNameEvent extends PlayerEvent {
    private static final HandlerList HANDLERS = new HandlerList();
    private Component name;

    TeamTabListNameEvent(Player player, Component name) {
        super(player);
        this.name = name;
    }

    public Component name() {
        return name;
    }

    public void name(Component name) {
        this.name = Objects.requireNonNull(name);
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
