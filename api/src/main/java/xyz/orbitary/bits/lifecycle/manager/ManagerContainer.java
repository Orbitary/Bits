/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.lifecycle.manager;

import xyz.orbitary.bits.Bits;
import xyz.orbitary.bits.util.Safety;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;


/**
 * A container that orchestrates the lifecycle of multiple {@link CoreManager} instances.
 * <p>
 * This class allows for bulk registration of managers and ensures that lifecycle
 * events (startup, initialise, etc.) are propagated to all registered members
 * in the order they were added.
 * <p>
 * Shared lifecycle behaviour can subscribe through {@link Bits.Events#MANAGER}.
 *
 * @since 0.0.10
 */
public abstract class ManagerContainer<M extends CoreManager> implements CoreManager {
    public static abstract class Default extends ManagerContainer<CoreManager> {}


    private final Set<M> managers = new LinkedHashSet<>();

    /**
     * Registers a new manager to be handled by this container.
     *
     * @param <T>     the specific type of manager
     * @param manager the manager instance to register
     *
     * @return the registered manager instance
     *
     * @since 0.0.10
     */
    protected final <T extends M> T registerManager(T manager) {
        managers.add(manager);
        return manager;
    }

    protected final void registerManagers(Iterable<? extends M> managers) {
        managers.forEach(this::registerManager);
    }


    /**
     * Returns a read-only list of all currently registered managers.
     *
     * @return the list of managers
     *
     * @since 0.0.10
     */
    public final List<M> getAllManagers() {
        return List.copyOf(managers);
    }

    /**
     * Retrieves a manager of the specified type, if present.
     *
     * @param <T>          the specific type of manager
     * @param managerClass the class object representing the manager type
     *
     * @return an optional containing the manager if found, or empty if not found
     *
     * @since 0.0.14
     */
    public final <T extends M> Optional<T> getManager(Class<T> managerClass) {
        return getAllManagers().stream()
          .filter(managerClass::isInstance)
          .map(managerClass::cast)
          .findFirst();
    }

    /**
     * Retrieves a manager of the specified type, throws if not present.
     *
     * @param <T>          the specific type of manager
     * @param managerClass the class object representing the manager type
     *
     * @return the manager
     *
     * @since 0.0.14
     */
    public final <T extends M> T requireManager(Class<T> managerClass) {
        return getManager(managerClass).orElseThrow();
    }


    @Override
    public void startup() {
        getAllManagers().forEach(this::startupManager);
    }

    protected void startupManager(M manager) {
        ManagerEvents.INSTANCE.dispatchPreStartup(manager);
        Safety.safeExecute(
          manager.getClass().getSimpleName() + " startup",
          manager::startup
        );
        ManagerEvents.INSTANCE.dispatchPostStartup(manager);
    }

    @Override
    public void initialise() {
        getAllManagers().forEach(this::initialiseManager);
    }

    protected void initialiseManager(M manager) {
        ManagerEvents.INSTANCE.dispatchPreInitialise(manager);
        Safety.safeExecute(
          manager.getClass().getSimpleName() + " initialise",
          manager::initialise
        );
        ManagerEvents.INSTANCE.dispatchPostInitialise(manager);
    }

    @Override
    public void cleanup() {
        getAllManagers().reversed().forEach(this::cleanupManager);
    }

    protected void cleanupManager(M manager) {
        ManagerEvents.INSTANCE.dispatchPreCleanup(manager);
        Safety.safeExecute(
          manager.getClass().getSimpleName() + " cleanup",
          manager::cleanup
        );
        ManagerEvents.INSTANCE.dispatchPostCleanup(manager);
    }

    @Override
    public void shutdown() {
        getAllManagers().reversed().forEach(this::shutdownManager);
    }

    protected void shutdownManager(M manager) {
        ManagerEvents.INSTANCE.dispatchPreShutdown(manager);
        Safety.safeExecute(
          manager.getClass().getSimpleName() + " shutdown",
          manager::shutdown
        );
        ManagerEvents.INSTANCE.dispatchPostShutdown(manager);
    }

}
