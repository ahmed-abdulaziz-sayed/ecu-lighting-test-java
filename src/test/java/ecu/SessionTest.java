package ecu;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/** Session handling: default vs extended session, tester present, and what a session change releases. */
public class SessionTest extends BaseEcuTest {

    private void assertNegative(int expectedNrc) {
        assertTrue(ecu.isNegative(), "expected a negative response, got " + EcuSession.hex(ecu.lastResponse()));
        assertEquals(ecu.nrc(), expectedNrc);
    }

    @DataProvider(name = "invalidSessionSubfunctions")
    public Object[][] invalidSessionSubfunctions() {
        return new Object[][] {{0x00}, {0x05}, {0x7F}};
    }

    @DataProvider(name = "badSessionLengths")
    public Object[][] badSessionLengths() {
        return new Object[][] {{new int[] {0x10}}, {new int[] {0x10, 0x03, 0x00}}};
    }

    @Test(groups = {"smoke", "regression"}, description = "entering the extended session is confirmed")
    public void extendedSessionConfirmed() {
        ecu.send(0x10, 0x03);
        assertEquals(ecu.lastResponse(), new byte[] {0x50, 0x03, 0x00, 0x32, 0x01, (byte) 0xF4});
    }

    @Test(groups = {"smoke", "regression"}, description = "returning to the default session is confirmed")
    public void defaultSessionConfirmed() {
        ecu.send(0x10, 0x01);
        assertEquals(ecu.lastResponse(), new byte[] {0x50, 0x01, 0x00, 0x32, 0x01, (byte) 0xF4});
    }

    @Test(dataProvider = "invalidSessionSubfunctions", groups = {"regression"},
            description = "unknown session subfunction is rejected")
    public void invalidSessionSubfunction(int subfunction) {
        ecu.send(0x10, subfunction);
        assertNegative(SimulatedEcu.NRC_SUBFUNCTION_NOT_SUPPORTED);
    }

    @Test(dataProvider = "badSessionLengths", groups = {"regression"},
            description = "session control with the wrong length is rejected")
    public void sessionControlWrongLength(int[] request) {
        ecu.send(request);
        assertNegative(SimulatedEcu.NRC_INCORRECT_LENGTH);
    }

    @Test(groups = {"regression"}, description = "tester present is accepted in the default session")
    public void testerPresentInDefaultSession() {
        ecu.send(0x3E, 0x00);
        assertEquals(ecu.lastResponse(), new byte[] {0x7E, 0x00});
    }

    @Test(groups = {"regression"}, description = "tester present with an unknown subfunction is rejected")
    public void testerPresentWrongSubfunction() {
        ecu.send(0x3E, 0x01);
        assertNegative(SimulatedEcu.NRC_SUBFUNCTION_NOT_SUPPORTED);
    }

    @Test(groups = {"regression"}, description = "an empty request is rejected as a length error")
    public void emptyRequestRejected() {
        ecu.send();
        assertEquals(ecu.lastResponse(), new byte[] {0x7F, 0x00, (byte) SimulatedEcu.NRC_INCORRECT_LENGTH});
    }

    @Test(groups = {"regression"}, description = "reads work in the default and the extended session")
    public void readingWorksInBothSessions() {
        assertEquals(ecu.softwareVersion(), "SIM-1.0.0");
        ecu.extendedSession();
        assertEquals(ecu.softwareVersion(), "SIM-1.0.0");
    }

    @Test(groups = {"regression"}, description = "the DRL level survives a session change")
    public void drlLevelSurvivesSessionChange() {
        ecu.extendedSession();
        ecu.writeDrlLevel(70);
        ecu.defaultSession();
        assertEquals(ecu.drlLevel(), 70);
    }

    @Test(groups = {"regression"}, description = "switching to the default session releases every forced lamp")
    public void switchingSessionReleasesEveryLamp() {
        ecu.extendedSession();
        for (Lamp lamp : Lamp.values()) {
            ecu.force(lamp, true);
        }
        ecu.defaultSession();
        for (Lamp lamp : Lamp.values()) {
            assertFalse(ecu.isOn(lamp), "lamp " + lamp + " should be released");
        }
    }

    @Test(groups = {"regression"}, description = "a rejected request leaves the ECU in a working state")
    public void rejectedRequestDoesNotBreakTheSession() {
        ecu.extendedSession();
        ecu.send(0x2E, 0x21, 0x00, 0x05); // write to a read-only identifier
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
        ecu.writeDrlLevel(40);
        assertEquals(ecu.drlLevel(), 40);
    }
}
