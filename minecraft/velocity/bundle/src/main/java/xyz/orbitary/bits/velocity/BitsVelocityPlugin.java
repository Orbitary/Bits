/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.velocity;

import com.google.inject.Inject;
import com.google.inject.Injector;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import org.jetbrains.annotations.Nullable;

import xyz.orbitary.bits.BitsVelocity;

public class BitsVelocityPlugin {
    private final Injector injector;
    private @Nullable BitsVelocity bits;

    @Inject
    public BitsVelocityPlugin(Injector injector) {
        this.injector = injector;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        bits = BitsVelocity.generic(this, injector);
        bits.startup();
        bits.initialise();
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        if (bits != null) {
            bits.cleanup();
            bits.shutdown();
            bits = null;
        }
    }
}
