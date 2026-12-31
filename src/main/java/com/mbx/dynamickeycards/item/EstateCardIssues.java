package com.mbx.dynamickeycards.item;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One number per player: the issue their estate cards have to carry to be worth anything. A card
 * is stamped with it when it is bound, and resetting a player's cards at a card duplicator raises
 * it, which voids every card stamped before - wherever those cards are, loaded or not.
 *
 * <p>Kept with the overworld so that there is one per server, not one per dimension. A player who
 * never reset anything is at 0, which is also what a card from before this existed counts as.
 */
final class EstateCardIssues extends SavedData {

    private static final String DATA_NAME = "dynamickeycards_estate_issues";

    private final Map<UUID, Integer> issues = new HashMap<>();

    static EstateCardIssues get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(EstateCardIssues::new, EstateCardIssues::load, null), DATA_NAME);
    }

    int current(UUID player) {
        return issues.getOrDefault(player, 0);
    }

    void voidAll(UUID player) {
        issues.merge(player, 1, Integer::sum);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag players = new ListTag();
        issues.forEach((player, issue) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Player", player);
            entry.putInt("Issue", issue);
            players.add(entry);
        });
        tag.put("Players", players);
        return tag;
    }

    private static EstateCardIssues load(CompoundTag tag, HolderLookup.Provider registries) {
        EstateCardIssues data = new EstateCardIssues();
        for (Tag entry : tag.getList("Players", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag player && player.hasUUID("Player")) {
                data.issues.put(player.getUUID("Player"), player.getInt("Issue"));
            }
        }
        return data;
    }
}
