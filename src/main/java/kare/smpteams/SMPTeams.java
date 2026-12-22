package kare.smpteams;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

public final class SMPTeams extends JavaPlugin implements Listener, CommandExecutor {
    ArrayList<Teams> teamsList;
    List<UUID> inTeamChat = new ArrayList<>();
    private static SMPTeams instance;
    private final Command commandInstance = new Command(this);
    private TeamStore teamStore;

    public static SMPTeams getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        var store = new TeamStore(getDataFolder().toPath(), getLogger());
        try {
            teamsList = store.load();
            teamStore = store;
        } catch (IOException | ClassNotFoundException failure) {
            getLogger().log(Level.SEVERE, "Could not load team data. SMPTeams will stop to protect the saved teams.", failure);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        instance = this;
        Objects.requireNonNull(getCommand("smpteams")).setExecutor(commandInstance);
        Objects.requireNonNull(getCommand("smpteams")).setTabCompleter(new TabComplete());
        Objects.requireNonNull(getCommand("teamchat")).setExecutor(commandInstance);
        getServer().getPluginManager().registerEvents(this, this);
    }

    @Override
    public void onDisable() {
        if (teamStore != null) {
            saveTeams();
            teamStore = null;
        }
    }

    void saveTeams(CommandSender actor) {
        if (!saveTeams()) {
            actor.sendMessage(Component.text("The team change is active, but it could not be saved. Tell a server admin.",
                    NamedTextColor.RED));
        }
    }

    private boolean saveTeams() {
        try {
            teamStore.save(teamsList);
            return true;
        } catch (IOException failure) {
            getLogger().log(Level.SEVERE, "Could not save team data.", failure);
            return false;
        }
    }

    public Teams getPlayerTeam(UUID p) {
        for (Teams t : teamsList) {
            if (t.containsPlayer(p))
                return t;
        }
        return null;
    }

    public List<Teams> getTeamsList() {
        return teamsList;
    }

    /** Whether the player's chat messages go to their team only. */
    public boolean isInTeamChat(UUID player) {
        return inTeamChat.contains(player) && getPlayerTeam(player) != null;
    }

    public List<UUID> getToggledTeamChat() {
        return inTeamChat;
    }

    public Component createTeamMessage(Teams t, Player p, Component message) {
        var team = "[Team] ";
        String sender = team + p.getName();

        return Component.text(sender)
                .color(TextColor.color(t != null ? (int) t.color : 0xFFFFFF))
                .append(Component.text(" » ", NamedTextColor.WHITE))
                .append(message.color(NamedTextColor.BLUE))
                .clickEvent(message.clickEvent());
    }

    public Component createPublicMessage(Teams t, Player p, Component message) {
        var team = "";
        if (t != null)
            team = "[" + t.name + "] ";

        String sender = team + p.getName();

        return Component.text(sender)
                .color(TextColor.color(t != null ? (int) t.color : 0xFFFFFF))
                .append(Component.text(" » ", NamedTextColor.WHITE))
                .append(message.color(NamedTextColor.WHITE))
                .clickEvent(message.clickEvent());
    }

    void sendPublicChat(Teams team, Player sender, Component message, Collection<? extends Audience> viewers) {
        Audience.audience(viewers).sendMessage(createPublicMessage(team, sender, message));
        if (PublicChatEvent.getHandlerList().getRegisteredListeners().length == 0) {
            return;
        }

        var event = new PublicChatEvent(sender.getUniqueId(), sender.getName(), team == null ? null : team.name, message);
        var recipients = Set.copyOf(viewers);
        Runnable publish = () -> {
            // A filtered audience can omit players even when the message uses the public format.
            if (recipients.containsAll(getServer().getOnlinePlayers())) {
                getServer().getPluginManager().callEvent(event);
            }
        };
        if (Bukkit.isPrimaryThread()) {
            publish.run();
        } else {
            getServer().getScheduler().runTask(this, publish);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onAsyncChatEvent(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        UUID playerId = sender.getUniqueId();
        Teams team = getPlayerTeam(playerId);
        event.setCancelled(true);
        if (inTeamChat.contains(playerId) && team != null) {
            Audience.audience(team.getAudience(), getServer().getConsoleSender())
                    .sendMessage(createTeamMessage(team, sender, event.message()));
        } else {
            sendPublicChat(team, sender, event.message(), event.viewers());
        }
    }

    public void refreshPlayerListName(Player player) {
        Teams team = getPlayerTeam(player.getUniqueId());
        String prefix = team == null ? "" : "[" + team.name + "] ";
        TextColor color = team == null ? NamedTextColor.WHITE : TextColor.color((int) team.color);
        var event = new TeamTabListNameEvent(player, Component.text(prefix + player.getName(), color));
        getServer().getPluginManager().callEvent(event);
        player.playerListName(event.name());
    }

    void refreshTeamListNames(Teams team) {
        for (Player player : getServer().getOnlinePlayers()) {
            if (team.containsPlayer(player.getUniqueId())) {
                refreshPlayerListName(player);
            }
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        refreshPlayerListName(player);
        for (Teams pending : teamsList) {
            if (pending.invitedPlayer(player.getUniqueId())) {
                player.sendMessage(Command.inviteMessage(pending));
            }
        }
    }
}
