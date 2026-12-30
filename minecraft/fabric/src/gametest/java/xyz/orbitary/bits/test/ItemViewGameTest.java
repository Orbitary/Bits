/*
 * This file is part of a Bit libraries package.
 * Licensed under the GNU Lesser General Public License v3.0.
 *
 * Copyright (c) 2023-2026 ImBit
 */

package xyz.orbitary.bits.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import xyz.orbitary.bits.mc.module.item.ViewChecks;
import xyz.orbitary.bits.mc.sendable.FabricComponents;

import java.util.function.Consumer;

public final class ItemViewGameTest {
    @GameTest
    public void rendersWithoutChangingTheStoredStack(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::rendersWithoutChangingTheStoredStack);
    }

    @GameTest
    public void clicksStayPredicted(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::clicksStayPredicted);
    }

    @GameTest
    public void wrongPredictionsAreCorrected(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::wrongPredictionsAreCorrected);
    }

    @GameTest
    public void twoLanguagesShareOneChest(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::twoLanguagesShareOneChest);
    }

    @GameTest
    public void languageChangeRefreshes(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::languageChangeRefreshes);
    }

    @GameTest
    public void creativeRoundTripStaysClean(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::creativeRoundTripStaysClean);
    }

    @GameTest
    public void anvilRenameSurvives(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::anvilRenameSurvives);
    }

    @GameTest
    public void craftingResultIsRendered(GameTestHelper helper) {
        run(helper, new ViewChecks(FabricComponents::asVanilla)::craftingResultIsRendered);
    }

    private static void run(GameTestHelper helper, Consumer<ServerLevel> scenario) {
        try {
            scenario.accept(helper.getLevel());
        } catch (AssertionError error) {
            helper.fail(Component.literal(String.valueOf(error.getMessage())));
        }
        helper.succeed();
    }
}
