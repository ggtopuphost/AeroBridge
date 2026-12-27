package com.aerobridge;

import static org.junit.jupiter.api.Assertions.*;

import com.aerobridge.core.*;
import com.aerobridge.core.Activation.Key;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoreTest {
    static final Key A = new Key("a", BridgeMode.STRAIGHT, false);
    static final Key HOLD = new Key("h", BridgeMode.STRAIGHT, true);
    static final Key B = new Key("b", BridgeMode.ZIGZAG, false);

    @Test void toggle() {
        var s = new Activation();
        s.update(A, true, false, ActivationMode.TOGGLE);
        assertEquals(BridgeMode.STRAIGHT, s.active());
        s.update(A, true, false, ActivationMode.TOGGLE);
        assertNull(s.active());
    }

    @Test void holdAndDedicatedHoldKey() {
        var s = new Activation();
        s.update(HOLD, true, true, ActivationMode.TOGGLE);
        s.update(HOLD, false, true, ActivationMode.TOGGLE);
        assertEquals(BridgeMode.STRAIGHT, s.active());
        s.update(HOLD, false, false, ActivationMode.TOGGLE);
        assertNull(s.active());
    }

    @Test void combined() {
        var s = new Activation();
        s.update(A, true, true, ActivationMode.COMBINED);
        s.update(A, false, false, ActivationMode.COMBINED);
        assertNotNull(s.active(), "short tap latches");
        s.update(A, true, false, ActivationMode.COMBINED);
        assertNull(s.active());
        s.update(A, true, true, ActivationMode.COMBINED);
        for (int i = 0; i < 10; i++) s.update(A, false, true, ActivationMode.COMBINED);
        s.update(A, false, false, ActivationMode.COMBINED);
        assertNull(s.active(), "long press behaves as hold");
    }

    @Test void onlyOneModeAndEveryModeTransitions() {
        var s = new Activation();
        for (BridgeMode m : BridgeMode.values()) {
            s.update(new Key(m.name(), m, false), true, false, ActivationMode.TOGGLE);
            assertEquals(m, s.active());
        }
        s.stop();
        assertNull(s.active());
    }

    @Test void releasingAnOldKeyDoesNotStopNewMode() {
        var s = new Activation();
        s.update(HOLD, true, true, ActivationMode.HOLD);
        s.update(B, true, false, ActivationMode.TOGGLE);
        s.update(HOLD, false, false, ActivationMode.HOLD);
        assertEquals(BridgeMode.ZIGZAG, s.active());
    }

    @Test void everyFlatAndRisingPathIsFaceConnected() {
        var settings = new Settings();
        for (BridgeMode m : BridgeMode.values()) {
            if (m == BridgeMode.DOWN) continue;
            for (float yaw : new float[] {0, 90, 180, -90}) {
                var p = new PathPlanner(new Cell(0, 64, 0), yaw, m.pattern(settings.mode(m)));
                for (int i = 1; i <= 40; i++) assertTrue(p.cell(i).faceAdjacent(p.cell(i - 1)), m + " " + i);
            }
        }
    }

    @Test void geometry() {
        var o = new Cell(0, 64, 0);
        assertEquals(new Cell(0, 64, 3), new PathPlanner(o, 0, "F").cell(3));
        assertEquals(new Cell(-1, 64, 0), new PathPlanner(o, 0, "R").cell(1));
        assertEquals(new Cell(1, 64, 0), new PathPlanner(o, 0, "L").cell(1));
        assertEquals(new Cell(0, 66, 2), new PathPlanner(o, 0, "FU").cell(4));
        assertTrue(new PathPlanner(o, 0, "FU").covered(1));
        assertEquals(new Cell(0, 62, 2), new PathPlanner(o, 0, "V").cell(2));
        assertFalse(PathPlanner.valid("UU"));
        assertFalse(PathPlanner.valid("XYZ"));
    }

    @Test void speed() {
        var m = new Settings.Mode();
        m.speed = Speed.ULTRA;
        assertEquals(2, Speed.delayTicks(m));
        m.delayMs = 501;
        assertEquals(11, Speed.delayTicks(m));
        m.delayMs = 0;
        m.speed = Speed.CUSTOM;
        m.customTicks = 0;
        assertEquals(Speed.MIN_TICKS, Speed.delayTicks(m));
    }

    @Test void configRoundTripAndProfiles(@TempDir Path dir) throws Exception {
        var a = new ConfigManager(dir.resolve("c.json"));
        a.load();
        assertTrue(Files.exists(dir.resolve("c.json")));
        a.get().mode(BridgeMode.UP).segment = 5;
        a.saveProfile("one");
        a.get().mode(BridgeMode.UP).segment = 3;
        a.save();
        var b = new ConfigManager(dir.resolve("c.json"));
        b.load();
        assertEquals(3, b.get().mode(BridgeMode.UP).segment);
        assertTrue(b.loadProfile("one"));
        assertEquals(5, b.get().mode(BridgeMode.UP).segment);
        assertFalse(b.loadProfile("missing"));
        b.reset();
        assertEquals(2, b.get().mode(BridgeMode.UP).segment);
    }

    @Test void corruptAndOutOfRangeConfig(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("c.json");
        Files.writeString(f, "{ not json");
        var c = new ConfigManager(f);
        c.load();
        assertTrue(Files.exists(dir.resolve("c.json.bak")));
        Files.writeString(f, "{\"maxLength\":99999,\"modes\":{\"UP\":{\"segment\":-4,\"speed\":\"WARP\"}}}");
        c.load();
        assertEquals(256, c.get().maxLength);
        assertEquals(1, c.get().mode(BridgeMode.UP).segment);
        assertEquals(Speed.MEDIUM, c.get().mode(BridgeMode.UP).speed);
        assertEquals(BridgeMode.values().length, c.get().modes.size());
    }
}
