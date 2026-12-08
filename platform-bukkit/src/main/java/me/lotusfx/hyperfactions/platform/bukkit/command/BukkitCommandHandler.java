package me.lotusfx.hyperfactions.platform.bukkit.command;

import me.lotusfx.hyperfactions.api.command.*;
import me.lotusfx.hyperfactions.api.platform.Platform;
import me.lotusfx.hyperfactions.api.service.*;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.lang.reflect.Field;
import java.util.*;
import java.util.logging.Level;

/**
 * Bukkit-specific command handler that registers all HyperFactions commands
 * with Bukkit's command map.
 * 
 * @author lotusfx-lab
 * @version 1.0.0
 */
public class BukkitCommandHandler {

    private final HyperFactionsPlugin plugin;
    private final CommandHandler apiCommandHandler;
    private final Map<String, org.bukkit.command.Command> registeredCommands = new HashMap<>();
    
    public BukkitCommandHandler(HyperFactionsPlugin plugin, CommandHandler apiCommandHandler) {
        this.plugin = plugin;
        this.apiCommandHandler = apiCommandHandler;
    }
    
    /**
     * Register all commands with Bukkit's command map.
     * Must be called after the plugin is enabled.
     * 
     * @param commandMap Bukkit's CommandMap
     * @throws Exception If registration fails
     */
    public void registerCommands(CommandMap commandMap) throws Exception {
        // Get the API-level command definitions
        // Iterate over all command definitions and register them
        // This is a simplified approach - in a full implementation,
        // we'd have the commands predefined and registered here
        
        plugin.getLogger().info("Command registration - " + apiCommandHandler.getCommandNames().size() + " commands defined");
        
        // For now, register the basic 'f' command as an example
        registerFCommand(commandMap);
    }
    
    /**
     * Register the /f command and its subcommands.
     * 
     * @param commandMap Bukkit's CommandMap
     * @throws Exception If registration fails
     */
    private void registerFCommand(CommandMap commandMap) throws Exception {
        // Create the base /f command
        CommandBase fCommand = apiCommandHandler.getCommand("f");
        if (fCommand != null) {
            BukkitCommand bukkitCmd = new BukkitCommand(this, fCommand);
            commandMap.register(this.plugin.getName(), bukkitCmd);
            registeredCommands.put("f", bukkitCmd);
            plugin.getLogger().info("Registered command: /f");
        }
        
        // Register subcommands as aliases
        // In a full implementation, each subcommand would be registered individually
        // with its own executor
        String[] subcommands = {"create", "claim", "home", "power", "top", "warps", "bank", "upgrades", "quests", "chat"};
        for (String subcmd : subcommands) {
            String fullName = "f " + subcmd;
            CommandBase subCmd = apiCommandHandler.getCommand(fullName);
            if (subCmd != null) {
                BukkitCommand subBukkitCmd = new BukkitCommand(this, subCmd);
                // Alias registration - the /f command handler will dispatch to these
                registeredCommands.put(fullName, subBukkitCmd);
                plugin.getLogger().info("Registered alias: /" + fullName);
            }
        }
    }
    
    /**
     * Unregister all commands.
     * 
     * @throws Exception If unregistration fails
     */
    public void unregisterCommands() throws Exception {
        try {
            CommandMap commandMap = getCommandMap();
            if (commandMap != null) {
                for (Map.Entry<String, org.bukkit.command.Command> entry : registeredCommands.entrySet()) {
                    try {
                        commandMap.unregister(entry.getKey());
                        plugin.getLogger().info("Unregistered command: /" + entry.getKey());
                    } catch (Exception e) {
                        plugin.getLogger().log(Level.WARNING, "Failed to unregister command: " + entry.getKey(), e);
                    }
                }
            }
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to unregister commands", e);
        }
    }
    
    /**
     * Get the Bukkit command map via reflection.
     * 
     * @return CommandMap
     * @throws Exception If reflection fails
     */
    private CommandMap getCommandMap() throws Exception {
        Field f = Bukkit.getPluginManager().getClass().getDeclaredField("commandMap");
        f.setAccessible(true);
        return (CommandMap) f.get(Bukkit.getPluginManager());
    }
    
    /**
     * Bukkit-specific command implementation.
     */
    public static class BukkitCommand implements Command {
        private final BukkitCommandHandler handler;
        private final CommandBase commandBase;
        
        public BukkitCommand(BukkitCommandHandler handler, CommandBase commandBase) {
            this.handler = handler;
            this.commandBase = commandBase;
        }
        
        @Override
        public boolean execute(CommandSender sender, String label, String[] args) {
            // Delegate to the command's executable
            if (commandBase != null && commandBase.execute != null) {
                return commandBase.execute.execute(sender, label, args);
            }
            plugin.getLogger().warning("No executable defined for command: " + label);
            return false;
        }
        
        @Override
        public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
            // Basic tab completion
            List<String> completions = new ArrayList<>();
            
            if (args.length == 1) {
                // Complete subcommands
                String partial = args[0].toLowerCase();
                for (String cmdName : handler.apiCommandHandler.getCommandNames()) {
                    if (cmdName.toLowerCase().startsWith(partial)) {
                        completions.add(cmdName);
                    }
                }
            }
            
            return completions;
        }
    }
}
