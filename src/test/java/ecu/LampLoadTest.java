package ecu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("Lamp loads")
class LampLoadTest {

    private EcuSession ecu;

    @BeforeEach
    void setUp() {
        ecu = new EcuSession();
        ecu.extendedSession();
    }

    @ParameterizedTest
    @EnumSource(Lamp.class)
    @DisplayName("every lamp starts off")
    void lampsStartOff(Lamp lamp) {
        assertFalse(ecu.isOn(lamp));
    }

    @Tag("smoke")
    @ParameterizedTest
    @EnumSource(Lamp.class)
    @DisplayName("every lamp can be switched on and off")
    void lampSwitchesOnAndOff(Lamp lamp) {
        ecu.force(lamp, true);
        assertTrue(ecu.isOn(lamp));
        ecu.force(lamp, false);
        assertFalse(ecu.isOn(lamp));
    }

    @Test
    @DisplayName("forcing one lamp does not affect the others")
    void forcingOneLampIsIsolated() {
        ecu.force(Lamp.HB, true);
        for (Lamp lamp : Lamp.values()) {
            assertEquals(lamp == Lamp.HB, ecu.isOn(lamp), "lamp " + lamp);
        }
    }

    @Test
    @DisplayName("returning control releases the lamp")
    void returnControlReleasesLamp() {
        ecu.force(Lamp.DRL, true);
        ecu.release(Lamp.DRL);
        assertFalse(ecu.isOn(Lamp.DRL));
    }

    @Test
    @DisplayName("leaving the extended session releases forced lamps")
    void leavingSessionReleasesLamps() {
        ecu.force(Lamp.TI, true);
        ecu.defaultSession();
        assertFalse(ecu.isOn(Lamp.TI));
    }

    @Test
    @DisplayName("all lamps on together, then released")
    void allLampsTogether() {
        for (Lamp lamp : Lamp.values()) ecu.force(lamp, true);
        for (Lamp lamp : Lamp.values()) {
            assertTrue(ecu.isOn(lamp));
            ecu.release(lamp);
        }
        for (Lamp lamp : Lamp.values()) assertFalse(ecu.isOn(lamp));
    }
}
