package net.mwtw.hippoChatFilter;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public final class ChatFilterCommand implements CommandExecutor, TabCompleter {
    private final Core plugin;
    private final FilterManager filterManager;

    public ChatFilterCommand(Core plugin, FilterManager filterManager) {
        this.plugin = plugin;
        this.filterManager = filterManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                filterManager.reloadAll();
                sender.sendMessage(ChatColor.GREEN + "HippoChatFilter reloaded.");
                return true;
            }
            case "add" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " add <word>");
                    return true;
                }
                boolean added = filterManager.addCustomWord(args[1]);
                sender.sendMessage(added
                        ? ChatColor.GREEN + "Added word: " + args[1]
                        : ChatColor.YELLOW + "Word already exists or is invalid.");
                return true;
            }
            case "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " remove <word>");
                    return true;
                }
                boolean removed = filterManager.removeCustomWord(args[1]);
                sender.sendMessage(removed
                        ? ChatColor.GREEN + "Removed word: " + args[1]
                        : ChatColor.YELLOW + "Word not found.");
                return true;
            }
            case "list" -> {
                List<String> words = filterManager.getCustomWords();
                if (words.isEmpty()) {
                    sender.sendMessage(ChatColor.YELLOW + "No custom words in list.");
                    return true;
                }
                sender.sendMessage(ChatColor.AQUA + "Custom words (" + words.size() + "):");
                sender.sendMessage(ChatColor.WHITE + String.join(", ", words));
                return true;
            }
            case "status" -> {
                sender.sendMessage(ChatColor.AQUA + "HippoChatFilter status:");
                sender.sendMessage(ChatColor.WHITE + "Loaded words: " + filterManager.getWordCount());
                return true;
            }
            case "test" -> {
                if (args.length < 2) {
                    sender.sendMessage(ChatColor.RED + "Usage: /" + label + " test <text>");
                    return true;
                }
                String input = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                sender.sendMessage(ChatColor.GRAY + "Input: " + ChatColor.WHITE + input);
                sender.sendMessage(ChatColor.GRAY + "Output: " + ChatColor.WHITE + filterManager.filterText(input));
                return true;
            }
            default -> {
                sendHelp(sender);
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("reload", "add", "remove", "list", "status", "test").stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .toList();
        }
        if (args.length == 2 && "remove".equalsIgnoreCase(args[0])) {
            return filterManager.getCustomWords().stream()
                    .filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase()))
                    .toList();
        }
        return new ArrayList<>();
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.AQUA + "HippoChatFilter commands:");
        sender.sendMessage(ChatColor.WHITE + "/hchat reload");
        sender.sendMessage(ChatColor.WHITE + "/hchat add <word>");
        sender.sendMessage(ChatColor.WHITE + "/hchat remove <word>");
        sender.sendMessage(ChatColor.WHITE + "/hchat list");
        sender.sendMessage(ChatColor.WHITE + "/hchat status");
        sender.sendMessage(ChatColor.WHITE + "/hchat test <text>");
    }
}
