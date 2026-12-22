package pl.deathmc.strefa;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public final class StrefaPlugin extends JavaPlugin implements Listener {
    private final Map<String, Zone> zones = new LinkedHashMap<>();
    private final Map<UUID, Selection> selections = new HashMap<>();
    private NamespacedKey wandKey;
    private NamespacedKey guiKey;
    private static final String PREFIX = "§8[§cDeathMC§8] §7";

    @Override public void onEnable() {
        wandKey = new NamespacedKey(this, "selection_wand");
        guiKey = new NamespacedKey(this, "effect_gui");
        loadZones();
        Bukkit.getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::applyEffects, 20L, 20L);
        getLogger().info("Strefa wlaczona. Zaladowano " + zones.size() + " stref.");
    }

    @Override public void onDisable() { saveZones(); }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Ta komenda jest tylko dla gracza."); return true; }
        if (!p.hasPermission("strefa.admin")) { p.sendMessage(PREFIX + "Nie masz uprawnien."); return true; }
        if (args.length == 0) { help(p); return true; }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "gui" -> { p.getInventory().addItem(makeWand()); p.sendMessage(PREFIX + "Otrzymales narzedzie zaznaczania. Lewy klik = punkt 1, prawy klik = punkt 2."); }
            case "create" -> {
                if (args.length < 2) { p.sendMessage(PREFIX + "Uzycie: /strefa create <nazwa>"); return true; }
                Selection s = selections.get(p.getUniqueId());
                if (s == null || s.pos1 == null || s.pos2 == null || s.world == null) { p.sendMessage(PREFIX + "Najpierw zaznacz dwa punkty narzedziem z /strefa gui."); return true; }
                String name = args[1].toLowerCase(Locale.ROOT);
                if (zones.containsKey(name)) { p.sendMessage(PREFIX + "Strefa o takiej nazwie juz istnieje."); return true; }
                zones.put(name, new Zone(name, s.world, s.pos1, s.pos2)); saveZones();
                p.sendMessage(PREFIX + "Utworzono strefe §c" + name + "§7.");
            }
            case "effect" -> {
                if (args.length < 2) { p.sendMessage(PREFIX + "Uzycie: /strefa effect <nazwa>"); return true; }
                Zone z = zones.get(args[1].toLowerCase(Locale.ROOT));
                if (z == null) { p.sendMessage(PREFIX + "Nie znaleziono takiej strefy."); return true; }
                openEffectGui(p, z);
            }
            case "delete" -> {
                if (args.length < 2) { p.sendMessage(PREFIX + "Uzycie: /strefa delete <nazwa>"); return true; }
                Zone removed = zones.remove(args[1].toLowerCase(Locale.ROOT));
                if (removed == null) p.sendMessage(PREFIX + "Nie znaleziono takiej strefy."); else { saveZones(); p.sendMessage(PREFIX + "Usunieto strefe §c" + args[1] + "§7."); }
            }
            case "list" -> { p.sendMessage("§8§m--------§r §cStrefy DeathMC §8§m--------"); if (zones.isEmpty()) p.sendMessage("§7Brak stref."); else zones.values().forEach(z -> p.sendMessage("§8- §c" + z.name + " §8(§7" + z.effects.size() + " efektow§8)")); }
            default -> help(p);
        }
        return true;
    }

    private void help(Player p) {
        p.sendMessage("§c§lDEATHMC §8» §7Komendy stref:");
        p.sendMessage("§c/strefa gui §8- §7narzedzie zaznaczania");
        p.sendMessage("§c/strefa create <nazwa> §8- §7tworzy strefe");
        p.sendMessage("§c/strefa effect <nazwa> §8- §7ustawia efekty");
        p.sendMessage("§c/strefa delete <nazwa> §8- §7usuwa strefe");
        p.sendMessage("§c/strefa list §8- §7lista stref");
    }

    private ItemStack makeWand() {
        ItemStack item = new ItemStack(Material.BLAZE_ROD);
        ItemMeta meta = item.getItemMeta(); meta.setDisplayName("§c§lZaznaczanie stref DeathMC");
        meta.setLore(List.of("§7Lewy klik: §cPunkt 1", "§7Prawy klik: §cPunkt 2", "§8Uzyj /strefa create <nazwa>"));
        meta.getPersistentDataContainer().set(wandKey, PersistentDataType.BYTE, (byte)1); item.setItemMeta(meta); return item;
    }

    @EventHandler public void onInteract(PlayerInteractEvent e) {
        ItemStack item = e.getItem(); if (item == null || !item.hasItemMeta()) return;
        if (!item.getItemMeta().getPersistentDataContainer().has(wandKey, PersistentDataType.BYTE)) return;
        Action a = e.getAction(); if (a != Action.LEFT_CLICK_BLOCK && a != Action.RIGHT_CLICK_BLOCK) return;
        e.setCancelled(true); Player p = e.getPlayer(); Location l = e.getClickedBlock().getLocation();
        Selection s = selections.computeIfAbsent(p.getUniqueId(), k -> new Selection()); s.world = l.getWorld();
        if (a == Action.LEFT_CLICK_BLOCK) { s.pos1 = l; p.sendMessage(PREFIX + "Ustawiono punkt 1: §c" + coords(l)); }
        else { s.pos2 = l; p.sendMessage(PREFIX + "Ustawiono punkt 2: §c" + coords(l)); }
    }
    private String coords(Location l) { return l.getBlockX()+", "+l.getBlockY()+", "+l.getBlockZ(); }

    private void openEffectGui(Player p, Zone z) {
        Inventory inv = Bukkit.createInventory(null, 54, "§8Efekty strefy: §c" + z.name);
        List<PotionEffectType> types = new ArrayList<>();
        Registry.POTION_EFFECT_TYPE.forEach(types::add);
        types.sort(Comparator.comparing(t -> t.getKey().getKey()));
        int slot = 0;
        for (PotionEffectType type : types) {
            if (slot >= 45) break;
            int level = z.effects.getOrDefault(type.getKey().getKey(), 0);
            Material mat = level > 0 ? Material.LIME_DYE : Material.GRAY_DYE;
            ItemStack it = new ItemStack(mat); ItemMeta m = it.getItemMeta();
            m.setDisplayName((level > 0 ? "§a" : "§c") + pretty(type.getKey().getKey()));
            m.setLore(level > 0 ? List.of("§7Poziom: §a"+(level+1), "§eKliknij: zwieksz poziom", "§cShift + klik: usun efekt") : List.of("§7Efekt wylaczony", "§eKliknij: dodaj efekt"));
            m.getPersistentDataContainer().set(guiKey, PersistentDataType.STRING, type.getKey().getKey()); it.setItemMeta(m); inv.setItem(slot++, it);
        }
        ItemStack info = new ItemStack(Material.BOOK); ItemMeta im = info.getItemMeta(); im.setDisplayName("§c§lInstrukcja"); im.setLore(List.of("§7Kliknij efekt, aby go wlaczyc", "§7Kolejne klikniecia zwiekszaja poziom", "§7Shift + klik usuwa efekt", "§8Zmiany zapisuja sie automatycznie")); info.setItemMeta(im); inv.setItem(49, info);
        p.openInventory(inv);
    }

    @EventHandler public void onGuiClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p) || e.getView().getTitle() == null || !ChatColor.stripColor(e.getView().getTitle()).startsWith("Efekty strefy: ")) return;
        e.setCancelled(true); ItemStack clicked = e.getCurrentItem(); if (clicked == null || !clicked.hasItemMeta()) return;
        String title = ChatColor.stripColor(e.getView().getTitle()); String name = title.substring("Efekty strefy: ".length()).toLowerCase(Locale.ROOT);
        Zone z = zones.get(name); if (z == null) { p.closeInventory(); return; }
        String key = clicked.getItemMeta().getPersistentDataContainer().get(guiKey, PersistentDataType.STRING); if (key == null) return;
        if (e.isShiftClick()) { z.effects.remove(key); p.sendMessage(PREFIX + "Usunieto efekt §c" + pretty(key) + "§7."); }
        else { int current = z.effects.getOrDefault(key, -1); z.effects.put(key, Math.min(current + 1, 254)); p.sendMessage(PREFIX + "Ustawiono §c" + pretty(key) + " §7na poziom §c" + (z.effects.get(key)+1) + "§7."); }
        saveZones(); openEffectGui(p, z);
    }

    private String pretty(String s) { String[] parts = s.split("_"); StringJoiner j = new StringJoiner(" "); for (String part : parts) j.add(part.substring(0,1).toUpperCase(Locale.ROOT)+part.substring(1).toLowerCase(Locale.ROOT)); return j.toString(); }

    private void applyEffects() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            Location l = p.getLocation();
            for (Zone z : zones.values()) if (z.contains(l)) {
                for (Map.Entry<String,Integer> entry : z.effects.entrySet()) {
                    PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(entry.getKey().toLowerCase(Locale.ROOT)));
                    if (type != null) p.addPotionEffect(new PotionEffect(type, 50, entry.getValue(), true, false, true));
                }
            }
        }
    }

    private void loadZones() {
        saveDefaultConfig();
        org.bukkit.configuration.ConfigurationSection root = getConfig().getConfigurationSection("zones");
        if (root == null) return;
        for (String name : root.getKeys(false)) {
            String base = "zones." + name; World w = Bukkit.getWorld(getConfig().getString(base+".world", "")); if (w == null) continue;
            Location a = new Location(w, getConfig().getInt(base+".x1"), getConfig().getInt(base+".y1"), getConfig().getInt(base+".z1"));
            Location b = new Location(w, getConfig().getInt(base+".x2"), getConfig().getInt(base+".y2"), getConfig().getInt(base+".z2"));
            Zone z = new Zone(name, w, a, b); if (getConfig().isConfigurationSection(base+".effects")) for (String effect : getConfig().getConfigurationSection(base+".effects").getKeys(false)) z.effects.put(effect, getConfig().getInt(base+".effects."+effect)); zones.put(name.toLowerCase(Locale.ROOT), z);
        }
    }
    private void saveZones() {
        getConfig().set("zones", null);
        for (Zone z : zones.values()) {
            String b = "zones."+z.name; getConfig().set(b+".world", z.world.getName());
            getConfig().set(b+".x1", z.x1); getConfig().set(b+".y1", z.y1); getConfig().set(b+".z1", z.z1);
            getConfig().set(b+".x2", z.x2); getConfig().set(b+".y2", z.y2); getConfig().set(b+".z2", z.z2);
            z.effects.forEach((k,v) -> getConfig().set(b+".effects."+k, v));
        }
        saveConfig();
    }

    private static final class Selection { Location pos1, pos2; World world; }
    private static final class Zone {
        final String name; final World world; final int x1,y1,z1,x2,y2,z2; final Map<String,Integer> effects = new LinkedHashMap<>();
        Zone(String name, World world, Location a, Location b) { this.name=name; this.world=world; x1=a.getBlockX(); y1=a.getBlockY(); z1=a.getBlockZ(); x2=b.getBlockX(); y2=b.getBlockY(); z2=b.getBlockZ(); }
        boolean contains(Location l) { return l.getWorld().equals(world) && l.getBlockX()>=Math.min(x1,x2) && l.getBlockX()<=Math.max(x1,x2) && l.getBlockY()>=Math.min(y1,y2) && l.getBlockY()<=Math.max(y1,y2) && l.getBlockZ()>=Math.min(z1,z2) && l.getBlockZ()<=Math.max(z1,z2); }
    }
}
