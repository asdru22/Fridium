package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.net.Protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The state messages that tell a client about changed parts of its player's {@link HeroSheet}: one per part, built
 * from the sheet as it is now.
 */
final class SheetMessages {
    private SheetMessages() {
    }

    /**
     * One message per part of {@code changed}, skills first, then inventory, then progress.
     */
    static List<Object> of(HeroSheet sheet, Set<HeroSheet.Part> changed) {
        var messages = new ArrayList<>();
        if (changed.contains(HeroSheet.Part.SKILLS)) messages.add(skills(sheet));
        if (changed.contains(HeroSheet.Part.INVENTORY)) messages.add(inventory(sheet));
        if (changed.contains(HeroSheet.Part.PROGRESS)) messages.add(progress(sheet));
        return messages;
    }

    /**
     * Skill points and unlocked skills, for the client's skill tree screen.
     */
    private static Protocol.SkillState skills(HeroSheet sheet) {
        var state = new Protocol.SkillState();
        state.points = sheet.skills().points();
        state.unlocked = sheet.skills().unlockedIds();
        return state;
    }

    /**
     * What is in every cell of the inventory.
     */
    private static Protocol.InventoryState inventory(HeroSheet sheet) {
        var state = new Protocol.InventoryState();
        state.cells = sheet.inventory().data();
        return state;
    }

    /**
     * Level, XP and coins, for the client's HUD.
     */
    private static Protocol.ProgressState progress(HeroSheet sheet) {
        var state = new Protocol.ProgressState();
        var progress = sheet.progress();
        state.level = progress.level();
        state.xp = progress.xp();
        state.xpToNext = progress.xpToNext();
        state.coins = progress.coins();
        return state;
    }
}
