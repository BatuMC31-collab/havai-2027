package com.viora.havai2027;

import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Random;

public class Havai2027Plugin extends JavaPlugin {

    private TextDisplay hologram;
    private Location lobbyLoc;
    private boolean partyTriggered = false;
    private final Random random = new Random();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadLobbyLocation();
        startCountdownTask();
        getLogger().info("2027 Havai fisek eklentisi aktif.");
    }

    @Override
    public void onDisable() {
        if (hologram != null && !hologram.isDead()) {
            hologram.remove();
        }
    }

    private void loadLobbyLocation() {
        FileConfiguration cfg = getConfig();
        if (!cfg.contains("lobby.world")) return;
        World w = getServer().getWorld(cfg.getString("lobby.world", "world"));
        if (w == null) return;
        lobbyLoc = new Location(
                w,
                cfg.getDouble("lobby.x"),
                cfg.getDouble("lobby.y"),
                cfg.getDouble("lobby.z")
        );
        spawnOrUpdateHologram("2027 Yukleniyor...");
    }

    private void saveLobbyLocation(Location loc) {
        this.lobbyLoc = loc.clone();
        FileConfiguration cfg = getConfig();
        cfg.set("lobby.world", loc.getWorld().getName());
        cfg.set("lobby.x", loc.getX());
        cfg.set("lobby.y", loc.getY() + 2.5);
        cfg.set("lobby.z", loc.getZ());
        saveConfig();
        this.lobbyLoc.add(0, 2.5, 0);
        if (hologram != null && !hologram.isDead()) {
            hologram.remove();
        }
        hologram = null;
    }

    private void spawnOrUpdateHologram(String text) {
        if (lobbyLoc == null || lobbyLoc.getWorld() == null) return;
        if (hologram == null || hologram.isDead()) {
            hologram = (TextDisplay) lobbyLoc.getWorld().spawnEntity(lobbyLoc, EntityType.TEXT_DISPLAY);
            hologram.setBillboard(Display.Billboard.CENTER);
            hologram.setSeeThrough(false);
            hologram.setShadowed(true);
        }
        hologram.setText(text);
    }

    private void startCountdownTask() {
        ZonedDateTime target = ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, ZoneId.of("Europe/Istanbul"));

        new BukkitRunnable() {
            @Override
            public void run() {
                ZonedDateTime now = ZonedDateTime.now(ZoneId.of("Europe/Istanbul"));
                if (now.isAfter(target) || now.isEqual(target)) {
                    spawnOrUpdateHologram("MUTLU YILLAR 2027!");
                    if (!partyTriggered) {
                        partyTriggered = true;
                        startParty(30);
                    }
                    return;
                }

                Duration diff = Duration.between(now, target);
                long days = diff.toDays();
                long hours = diff.toHoursPart();
                long minutes = diff.toMinutesPart();
                long seconds = diff.toSecondsPart();

                String line = "2027 GERI SAYIM\n" +
                        days + "g " + hours + "s " + minutes + "d " + seconds + "sn";
                spawnOrUpdateHologram(line);
            }
        }.runTaskTimer(this, 20L, 20L);
    }

    private void startParty(int secondsDuration) {
        if (lobbyLoc == null || lobbyLoc.getWorld() == null) return;
        World world = lobbyLoc.getWorld();

        new BukkitRunnable() {
            int ticks = 0;

            @Override
            public void run() {
                if (ticks >= secondsDuration * 20) {
                    cancel();
                    return;
                }

                if (ticks % 10 == 0) {
                    Location launchLoc = lobbyLoc.clone().add(
                            random.nextInt(17) - 8,
                            -1.5,
                            random.nextInt(17) - 8
                    );
                    Firework fw = (Firework) world.spawnEntity(launchLoc, EntityType.FIREWORK_ROCKET);
                    FireworkMeta meta = fw.getFireworkMeta();
                    meta.addEffect(FireworkEffect.builder()
                            .with(FireworkEffect.Type.BALL_LARGE)
                            .withColor(Color.AQUA, Color.FUCHSIA, Color.YELLOW)
                            .withFade(Color.WHITE)
                            .flicker(true)
                            .trail(true)
                            .build());
                    meta.setPower(1);
                    fw.setFireworkMeta(meta);
                }

                world.spawnParticle(
                        Particle.FIREWORK_SPARK,
                        lobbyLoc.clone().add(0, 1, 0),
                        25,
                        4.0, 2.5, 4.0,
                        0.05
                );
                ticks += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("havai2027")) return false;
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Bu komut sadece oyuncular icindir.");
            return true;
        }
        if (args.length == 0) {
            player.sendMessage("Kullanim: /havai2027 setlobby | /havai2027 party");
            return true;
        }
        if (args[0].equalsIgnoreCase("setlobby")) {
            saveLobbyLocation(player.getLocation());
            player.sendMessage("2027 lobi hologram konumu kaydedildi.");
            return true;
        }
        if (args[0].equalsIgnoreCase("party")) {
            if (lobbyLoc == null) {
                lobbyLoc = player.getLocation().clone().add(0, 2.5, 0);
            }
            startParty(15);
            player.sendMessage("2027 parti efekti baslatildi!");
            return true;
        }
        return false;
    }
}
