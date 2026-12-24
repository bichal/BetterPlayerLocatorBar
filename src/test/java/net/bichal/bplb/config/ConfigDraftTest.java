package net.bichal.bplb.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConfigDraftTest {
    @Test
    void editingOrCancellingADraftDoesNotSaveOrMutateLiveSettings() {
        Config live = new Config();
        var original = new Config.PlayerAppearance();
        original.color = 123;
        original.textureHeadOverride = "Alex";
        live.getPlayerConfigs().put("Sam", original);
        Config draft = new Config() {
            @Override public void save() { fail("A draft must never write to disk"); }
        };
        Config.copy(live, draft);
        draft.setNameplateScale(1.25f);
        draft.setPlayerExpanded("Sam", true);
        draft.getPlayerConfig("Sam").color = 456;
        assertEquals(123, live.getPlayerConfig("Sam").color);
        assertEquals(1f, live.getNameplateScale());
        assertFalse(live.isPlayerExpanded("Sam"));

        Config.copy(draft, live);
        draft.getPlayerConfig("Sam").color = 789;
        assertEquals(456, live.getPlayerConfig("Sam").color);
        assertEquals("Alex", live.getPlayerConfig("Sam").textureHeadOverride);
        assertEquals(1.25f, live.getNameplateScale());
        assertTrue(live.isPlayerExpanded("Sam"));
    }
}
