package name.modid;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private List<String> hiddenNicks = new ArrayList<>();
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("compass.json");
    public Set<String> claimedSponsorItems = new HashSet<>();
    public Set<String> claimedEnderPouches = new HashSet<>();

    // Використовуємо маленькі літери за замовчуванням для надійності
    public String nameColor = "dark_purple";
    public String xColor = "red";
    public String yColor = "green";
    public String zColor = "blue";
    public String coordValueColor = "white";
    
    // Карта ролей гравців (UUID -> роль)
    public Map<String, String> playerRoles = new HashMap<>();

    public static ModConfig load() {
        File file = CONFIG_PATH.toFile();
        if (file.exists()) {
            try (FileReader reader = new FileReader(file)) {
                ModConfig config = GSON.fromJson(reader, ModConfig.class);
                return (config != null) ? config : new ModConfig();
            } catch (Exception e) {
                // Якщо файл пошкоджений, виводимо помилку і вантажимо дефолт
                System.err.println("[CompassMod] Помилка читання конфігу: " + e.getMessage());
            }
        }
        ModConfig config = new ModConfig();
        config.save();
        return config;
    }

    public static void reload() {
        LastHope.CONFIG = load();
        System.out.println("[CompassMod] Конфіг успішно перезавантажено.");
    }

    public void save() {
        try (FileWriter writer = new FileWriter(CONFIG_PATH.toFile())) {
            GSON.toJson(this, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Покращений геттер
    private ChatFormatting getSafeColor(String colorName, ChatFormatting fallback) {
        if (colorName == null || colorName.isEmpty()) return fallback;

        // Перетворюємо на нижній регістр і прибираємо пробіли (наприклад, " RED " -> "red")
        String cleanedName = colorName.trim().toLowerCase(Locale.ROOT);
        ChatFormatting format = ChatFormatting.getByName(cleanedName);

        return (format != null) ? format : fallback;
    }

    public List<String> getHiddenNicks() {
        if (hiddenNicks == null) {
            hiddenNicks = new ArrayList<>();
        }
        return hiddenNicks;
    }



    public boolean hasClaimed(String playerName) {
        if (claimedSponsorItems == null) claimedSponsorItems = new HashSet<>();
        return claimedSponsorItems.contains(playerName);
    }

    public void setClaimed(String playerName) {
        if (claimedSponsorItems == null) claimedSponsorItems = new HashSet<>();
        claimedSponsorItems.add(playerName);
        this.save(); // Автоматично зберігаємо в compass.json
    }

    public boolean hasClaimedPouch(String playerName) {
        if (claimedEnderPouches == null) claimedEnderPouches = new HashSet<>();
        return claimedEnderPouches.contains(playerName);
    }

    public void setClaimedPouch(String playerName) {
        if (claimedEnderPouches == null) claimedEnderPouches = new HashSet<>();
        claimedEnderPouches.add(playerName);
        this.save();
    }


    public ChatFormatting getNameFormatting() { return getSafeColor(nameColor, ChatFormatting.DARK_PURPLE); }
    public ChatFormatting getXFormatting() { return getSafeColor(xColor, ChatFormatting.RED); }
    public ChatFormatting getYFormatting() { return getSafeColor(yColor, ChatFormatting.GREEN); }
    public ChatFormatting getZFormatting() { return getSafeColor(zColor, ChatFormatting.BLUE); }
    public ChatFormatting getValueFormatting() { return getSafeColor(coordValueColor, ChatFormatting.WHITE); }
}