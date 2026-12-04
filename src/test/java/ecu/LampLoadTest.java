package ecu;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class LampLoadTest extends BaseEcuTest {

    @DataProvider(name = "lamps")
    public Object[][] lamps() {
        Lamp[] all = Lamp.values();
        Object[][] data = new Object[all.length][1];
        for (int i = 0; i < all.length; i++) data[i][0] = all[i];
        return data;
    }

    @BeforeMethod(dependsOnMethods = "newSession", alwaysRun = true)
    public void enterExtendedSession() {
        ecu.extendedSession();
    }

    @Test(dataProvider = "lamps", groups = {"regression"}, description = "every lamp starts off")
    public void lampsStartOff(Lamp lamp) {
        assertFalse(ecu.isOn(lamp));
    }

    @Test(dataProvider = "lamps", groups = {"smoke", "regression"}, description = "every lamp can be switched on and off")
    public void lampSwitchesOnAndOff(Lamp lamp) {
        ecu.force(lamp, true);
        assertTrue(ecu.isOn(lamp));
        ecu.force(lamp, false);
        assertFalse(ecu.isOn(lamp));
    }

    @Test(groups = {"regression"}, description = "forcing one lamp does not affect the others")
    public void forcingOneLampIsIsolated() {
        ecu.force(Lamp.HB, true);
        for (Lamp lamp : Lamp.values()) {
            assertEquals(ecu.isOn(lamp), lamp == Lamp.HB, "lamp " + lamp);
        }
    }

    @Test(groups = {"regression"}, description = "returning control releases the lamp")
    public void returnControlReleasesLamp() {
        ecu.force(Lamp.DRL, true);
        ecu.release(Lamp.DRL);
        assertFalse(ecu.isOn(Lamp.DRL));
    }

    @Test(groups = {"regression"}, description = "leaving the extended session releases forced lamps")
    public void leavingSessionReleasesLamps() {
        ecu.force(Lamp.TI, true);
        ecu.defaultSession();
        assertFalse(ecu.isOn(Lamp.TI));
    }

    @Test(dataProvider = "lamps", groups = {"regression"}, description = "forcing one lamp leaves every other lamp off")
    public void oneLampForcedLeavesTheOthersOff(Lamp lamp) {
        ecu.force(lamp, true);
        for (Lamp other : Lamp.values()) {
            assertEquals(ecu.isOn(other), other == lamp, "lamp " + other);
        }
    }

    @Test(groups = {"regression"}, description = "forcing a lamp off overrides a forced on")
    public void forcingOffOverridesForcedOn() {
        ecu.force(Lamp.HB, true);
        assertTrue(ecu.isOn(Lamp.HB));
        ecu.force(Lamp.HB, false);
        assertFalse(ecu.isOn(Lamp.HB));
    }

    @Test(groups = {"regression"}, description = "forcing the same state twice keeps the lamp stable")
    public void forcingSameStateTwice() {
        ecu.force(Lamp.SRP, true);
        ecu.force(Lamp.SRP, true);
        assertTrue(ecu.isOn(Lamp.SRP));
    }

    @Test(groups = {"regression"}, description = "releasing a lamp that was never forced leaves it off")
    public void releaseWithoutForce() {
        ecu.release(Lamp.CL);
        assertFalse(ecu.isOn(Lamp.CL));
    }

    @Test(groups = {"regression"}, description = "a lamp keeps its forced state while another lamp changes")
    public void forcedStateSurvivesAnotherLampChange() {
        ecu.force(Lamp.PL, true);
        ecu.force(Lamp.TI, true);
        assertTrue(ecu.isOn(Lamp.PL));
        ecu.release(Lamp.TI);
        assertTrue(ecu.isOn(Lamp.PL));
        assertFalse(ecu.isOn(Lamp.TI));
    }

    @Test(groups = {"regression"}, description = "all lamps on together, then released")
    public void allLampsTogether() {
        for (Lamp lamp : Lamp.values()) ecu.force(lamp, true);
        for (Lamp lamp : Lamp.values()) {
            assertTrue(ecu.isOn(lamp));
            ecu.release(lamp);
        }
        for (Lamp lamp : Lamp.values()) assertFalse(ecu.isOn(lamp));
    }
}
