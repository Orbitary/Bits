/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits;

import net.kyori.adventure.audience.Audience;
import org.bstats.bukkit.Metrics;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import xyz.orbitary.bits.mc.permission.Permission;
import xyz.orbitary.bits.paper.format.CommonPaperFormatters;
import xyz.orbitary.bits.paper.util.Folia;
import xyz.orbitary.bits.paper.util.listener.Listeners;
import xyz.orbitary.bits.paper.util.listener.PermanentListener;
import xyz.orbitary.bits.paper.util.runnable.Runnables;
import xyz.orbitary.bits.util.reflection.ReflectionException;
import xyz.orbitary.bits.util.reflection.ReflectionUtils;

import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;


public class BitsPaper extends BitsMinecraft {
    private static final int BSTATS_ID = 31210;

    private final JavaPlugin plugin;


    protected BitsPaper(JavaPlugin plugin) {
        ReflectionUtils.setClassloader(paperClassLoaders(plugin.getClass().getClassLoader()));
        super(); // Before all super()

        this.plugin = Objects.requireNonNull(plugin, "Plugin instance cannot be null!");

        Events.MANAGER.preStartup(manager -> {
            if (manager instanceof Listener listener) Listeners.register(listener);
        });
        Events.MANAGER.preInitialise(manager -> {
            if (manager instanceof Listener listener && !(manager instanceof PermanentListener)) Listeners.register(listener);
        });
        Events.MANAGER.postCleanup(manager -> {
            if (manager instanceof Listener listener && !(manager instanceof PermanentListener)) Listeners.unregister(listener);
        });
        Events.MANAGER.postShutdown(manager -> {
            if (manager instanceof Listener listener) Listeners.unregister(listener);
        });
    }


    public static ClassLoader[] paperClassLoaders(ClassLoader pluginClassLoader) {
        List<ClassLoader> loaders = new ArrayList<>();
        loaders.add(pluginClassLoader);

        try {
            // PaperPluginClassLoader
            loaders.add(ReflectionUtils.Value.get(pluginClassLoader, "libraryLoader", URLClassLoader.class));
        } catch (ReflectionException ignored) {}

        return loaders.toArray(new ClassLoader[0]);
    }


    public static BitsPaper get() {
        return (BitsPaper)Bits.get();
    }

    public static BitsPaper generic(JavaPlugin plugin) {
        return new BitsPaper(plugin);
    }


    @Override
    public void startup() {
        super.startup();
        new Metrics(plugin, BSTATS_ID);
        CommonPaperFormatters.init();
    }


    public final JavaPlugin plugin() {
        return plugin;
    }

    @Override
    public boolean hasPermission(Audience audience, Permission permission) {
        if (audience instanceof CommandSender commandSender) {
            return commandSender.hasPermission(permission.toString());
        } else {
            return false;
        }
    }

    @Override
    public void registerPermission(Permission permission) {
        Bukkit.getPluginManager().addPermission(new org.bukkit.permissions.Permission(permission.toString()));
    }

    @Override
    public Locale getLocale(Audience audience) {
        if (audience instanceof Player player) return player.locale();
        return Locale.getDefault();
    }

    @Override
    public final Audience getAll() {
        return Audience.audience(Bukkit.getOnlinePlayers());
    }

    @Override
    public void runLater(Runnable runnable, long delayMs) {
        if (Folia.isFolia()) {
            Bukkit.getGlobalRegionScheduler().runDelayed(plugin, task -> runnable.run(), Math.max(1, delayMs / 50)); // Convert ms to ticks
        } else {
            Runnables.later(runnable, delayMs / 50); // Convert ms to ticks
        }
    }

    @Override
    public void runLaterAsync(Runnable runnable, long delayMs) {
        if (Folia.isFolia()) {
            Bukkit.getAsyncScheduler().runDelayed(plugin, task -> runnable.run(), Math.max(0, delayMs), TimeUnit.MILLISECONDS);
        } else {
            Runnables.buildLater(runnable, delayMs / 50).async().run(); // Convert ms to ticks
        }
    }

}
