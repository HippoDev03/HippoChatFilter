package net.mwtw.hippoChatFilter;

import org.bukkit.plugin.java.JavaPlugin;

public final class Core extends JavaPlugin {
    private FilterManager filterManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("custom.yml", false);

        filterManager = new FilterManager(this);
        filterManager.reloadAll();

        ChatListener chatListener = new ChatListener(filterManager);
        getServer().getPluginManager().registerEvents(chatListener, this);

        ChatFilterCommand command = new ChatFilterCommand(this, filterManager);
        if (getCommand("hchat") != null) {
            getCommand("hchat").setExecutor(command);
            getCommand("hchat").setTabCompleter(command);
        }
        if (getCommand("hippochatfilter") != null) {
            getCommand("hippochatfilter").setExecutor(command);
            getCommand("hippochatfilter").setTabCompleter(command);
        }
    }

    @Override
    public void onDisable() {
        // noop
    }

    public FilterManager getFilterManager() {
        return filterManager;
    }
}
