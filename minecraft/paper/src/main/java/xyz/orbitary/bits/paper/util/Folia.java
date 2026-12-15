/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.paper.util;


/**
 * Detects whether the server is running Folia.
 */
public final class Folia {
    private static final boolean FOLIA = detect();

    private Folia() {}


    /**
     * @return true if the server is Folia, false if it is Paper or another Bukkit server
     */
    public static boolean isFolia() {
        return FOLIA;
    }

    private static boolean detect() {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer", false, Folia.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError ignored) {
            return false;
        }
    }

}
