package net.mwtw.hippoChatFilter;

import com.github.houbb.opencc4j.util.ZhConverterUtil;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class FilterManager {
    private static final int REGEX_FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;

    private final Core plugin;
    private File customFile;
    private FileConfiguration customConfig;

    private volatile List<String> words = List.of();
    private volatile List<Pattern> wordPatterns = List.of();
    private volatile boolean blockWebUrls;
    private volatile String webUrlBypassPermission = "hippochatfilter.bypass.weburls";

    public FilterManager(Core plugin) {
        this.plugin = plugin;
    }

    public synchronized void reloadAll() {
        plugin.reloadConfig();
        blockWebUrls = plugin.getConfig().getBoolean("block-web-urls.enabled", false);
        webUrlBypassPermission = plugin.getConfig().getString(
                "block-web-urls.bypass-permission",
                "hippochatfilter.bypass.weburls"
        );
        loadCustomConfig();
        refreshWords();
    }

    public synchronized void refreshWords() {
        Set<String> merged = new LinkedHashSet<>();
        for (String source : plugin.getConfig().getStringList("wordlist")) {
            merged.addAll(loadWordsFromSource(source));
        }
        for (String custom : customConfig.getStringList("list")) {
            addWordVariants(merged, custom);
        }

        List<String> sorted = merged.stream()
                .filter(s -> !s.isBlank())
                .sorted(Comparator.comparingInt(String::length).reversed())
                .toList();

        List<Pattern> compiledPatterns = sorted.stream()
                .map(this::buildPatternForWord)
                .toList();

        words = sorted;
        wordPatterns = compiledPatterns;
        plugin.getLogger().info("Loaded " + words.size() + " filter words.");
    }

    public synchronized boolean addCustomWord(String word) {
        String trimmed = word.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        List<String> list = new ArrayList<>(customConfig.getStringList("list"));
        if (list.contains(trimmed)) {
            return false;
        }
        list.add(trimmed);
        customConfig.set("list", list);
        saveCustomConfig();
        refreshWords();
        return true;
    }

    public synchronized boolean removeCustomWord(String word) {
        String trimmed = word.trim();
        List<String> list = new ArrayList<>(customConfig.getStringList("list"));
        boolean removed = list.removeIf(v -> v.equals(trimmed));
        if (!removed) {
            return false;
        }
        customConfig.set("list", list);
        saveCustomConfig();
        refreshWords();
        return true;
    }

    public synchronized List<String> getCustomWords() {
        return new ArrayList<>(customConfig.getStringList("list"));
    }

    public String filterText(String input) {
        String output = input;
        for (Pattern pattern : wordPatterns) {
            Matcher matcher = pattern.matcher(output);
            output = matcher.replaceAll(match -> "*".repeat(Math.max(match.group().length(), 1)));
        }
        return output;
    }

    public int getWordCount() {
        return words.size();
    }

    public boolean isWebUrlBlockEnabled() {
        return blockWebUrls;
    }

    public String getWebUrlBypassPermission() {
        return webUrlBypassPermission;
    }

    private void loadCustomConfig() {
        customFile = new File(plugin.getDataFolder(), "custom.yml");
        customConfig = YamlConfiguration.loadConfiguration(customFile);
    }

    private void saveCustomConfig() {
        try {
            customConfig.save(customFile);
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to save custom.yml: " + e.getMessage());
        }
    }

    private List<String> loadWordsFromSource(String source) {
        String trimmed = source == null ? "" : source.trim();
        if (trimmed.isEmpty()) {
            return List.of();
        }
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return loadRemoteWords(trimmed);
        }
        File local = new File(trimmed);
        if (!local.isAbsolute()) {
            local = new File(plugin.getDataFolder(), trimmed);
        }
        if (local.isFile()) {
            return loadLocalWords(local);
        }

        Set<String> single = new LinkedHashSet<>();
        addWordVariants(single, trimmed);
        return new ArrayList<>(single);
    }

    private List<String> loadRemoteWords(String source) {
        if (!source.startsWith("http://") && !source.startsWith("https://")) {
            return List.of();
        }
        Set<String> lines = new LinkedHashSet<>();
        HttpURLConnection connection = null;
        try {
            URL url = new URL(source);
            connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent", "HippoChatFilter/1.0");

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    addWordVariants(lines, line);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load word source: " + source + " (" + e.getMessage() + ")");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return new ArrayList<>(lines);
    }

    private List<String> loadLocalWords(File file) {
        Set<String> lines = new LinkedHashSet<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                addWordVariants(lines, line);
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to load local word file: " + file.getPath() + " (" + e.getMessage() + ")");
        }
        return new ArrayList<>(lines);
    }

    private void addWordVariants(Set<String> out, String raw) {
        if (raw == null) {
            return;
        }
        String word = raw.trim();
        if (word.isEmpty() || word.startsWith("#")) {
            return;
        }
        out.add(word);
        out.add(ZhConverterUtil.toSimple(word));
        out.add(ZhConverterUtil.toTraditional(word));
        out.add(word.toLowerCase(Locale.ROOT));
    }

    private Pattern buildPatternForWord(String word) {
        String escaped = Pattern.quote(word);
        String regex = isBoundarySensitiveWord(word)
                ? "(?<![\\p{L}\\p{N}])" + escaped + "(?![\\p{L}\\p{N}])"
                : escaped;
        return Pattern.compile(regex, REGEX_FLAGS);
    }

    private boolean isBoundarySensitiveWord(String word) {
        for (int i = 0; i < word.length();) {
            int codePoint = word.codePointAt(i);
            if (!(Character.isLetter(codePoint) || Character.isDigit(codePoint))) {
                return false;
            }
            i += Character.charCount(codePoint);
        }
        return true;
    }
}
