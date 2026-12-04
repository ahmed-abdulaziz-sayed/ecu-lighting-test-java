package ecu;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

public class DiagnosticsTest extends BaseEcuTest {

    private void assertNegative(int expectedNrc) {
        assertTrue(ecu.isNegative(), "expected a negative response, got " + EcuSession.hex(ecu.lastResponse()));
        assertEquals(ecu.nrc(), expectedNrc);
    }

    @DataProvider(name = "badDrlValues")
    public Object[][] badDrlValues() {
        return new Object[][] {{101}, {200}, {255}};
    }

    @DataProvider(name = "extendedOnlyRequests")
    public Object[][] extendedOnlyRequests() {
        return new Object[][] {
            {"0x2E write", new int[] {0x2E, 0x22, 0x00, 10}},
            {"0x2F IO control", new int[] {0x2F, 0x30, 0x01, 0x03, 0x01}},
            {"0x31 routine", new int[] {0x31, 0x01, 0xFF, 0x00}},
        };
    }

    @DataProvider(name = "lamps")
    public Object[][] lamps() {
        Lamp[] all = Lamp.values();
        Object[][] data = new Object[all.length][1];
        for (int i = 0; i < all.length; i++) data[i][0] = all[i];
        return data;
    }

    @DataProvider(name = "badReadRequests")
    public Object[][] badReadRequests() {
        return new Object[][] {{new int[] {0x22, 0x00}}, {new int[] {0x22, 0x21, 0x00, 0x00}}};
    }

    @DataProvider(name = "badWriteRequests")
    public Object[][] badWriteRequests() {
        return new Object[][] {
            {"no value", new int[] {0x2E, 0x22, 0x00}},
            {"trailing byte", new int[] {0x2E, 0x22, 0x00, 0x10, 0x00}},
        };
    }

    @DataProvider(name = "badIoControlRequests")
    public Object[][] badIoControlRequests() {
        return new Object[][] {
            {"no control option", new int[] {0x2F, 0x30, 0x01}},
            {"short term without state", new int[] {0x2F, 0x30, 0x01, 0x03}},
        };
    }

    @Test(groups = {"smoke", "regression"}, description = "0x22 read software version")
    public void readSoftwareVersion() {
        assertEquals(ecu.softwareVersion(), "SIM-1.0.0");
    }

    @Test(groups = {"regression"}, description = "0x22 unknown identifier is rejected")
    public void readUnknownDid() {
        ecu.send(0x22, 0x99, 0x99);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(dataProvider = "badReadRequests", groups = {"regression"}, description = "0x22 with a malformed request")
    public void readDidWrongLength(int[] request) {
        ecu.send(request);
        assertNegative(SimulatedEcu.NRC_INCORRECT_LENGTH);
    }

    @Test(groups = {"regression"}, description = "0x22 default DRL level is 50")
    public void readDefaultDrlLevel() {
        assertEquals(ecu.drlLevel(), 50);
    }

    @Test(dataProvider = "lamps", groups = {"regression"}, description = "every lamp status identifier reads 0 at rest")
    public void readEveryLampStatusDid(Lamp lamp) {
        assertEquals(ecu.readDid(lamp.statusDid())[0], 0, "lamp " + lamp);
    }

    @Test(groups = {"smoke", "regression"}, description = "0x2E write DRL level and read it back")
    public void writeAndReadBack() {
        ecu.extendedSession();
        ecu.writeDrlLevel(80);
        assertEquals(ecu.drlLevel(), 80);
    }

    @Test(dataProvider = "badDrlValues", groups = {"regression"}, description = "0x2E value out of range")
    public void writeOutOfRange(int value) {
        ecu.extendedSession();
        ecu.send(0x2E, 0x22, 0x00, value);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(dataProvider = "badWriteRequests", groups = {"regression"}, description = "0x2E with a malformed request")
    public void writeWrongLength(String label, int[] request) {
        ecu.extendedSession();
        ecu.send(request);
        assertNegative(SimulatedEcu.NRC_INCORRECT_LENGTH);
    }

    @Test(groups = {"regression"}, description = "0x2E on a read-only identifier is rejected")
    public void writeToReadOnlyDid() {
        ecu.extendedSession();
        ecu.send(0x2E, 0x21, 0x00, 0x05);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(dataProvider = "extendedOnlyRequests", groups = {"regression"}, description = "service refused in the default session")
    public void refusedInDefaultSession(String label, int[] request) {
        ecu.send(request);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
    }

    @Test(groups = {"regression"}, description = "0x2F positive response format")
    public void ioControlResponseFormat() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x30, 0x01, 0x03, 0x01);
        assertEquals(ecu.lastResponse(), new byte[] {0x6F, 0x30, 0x01, 0x03, 0x01});
    }

    @Test(groups = {"regression"}, description = "0x2F invalid state value is rejected")
    public void ioControlInvalidState() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x30, 0x01, 0x03, 0x05);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(groups = {"regression"}, description = "0x2F on an unknown identifier is rejected")
    public void ioControlUnknownDid() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x40, 0x00, 0x03, 0x01);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(groups = {"regression"}, description = "0x2F with an unsupported control option is rejected")
    public void ioControlUnsupportedOption() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x30, 0x01, 0x01);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(dataProvider = "badIoControlRequests", groups = {"regression"}, description = "0x2F with a malformed request")
    public void ioControlWrongLength(String label, int[] request) {
        ecu.extendedSession();
        ecu.send(request);
        assertNegative(SimulatedEcu.NRC_INCORRECT_LENGTH);
    }

    @Test(groups = {"smoke", "regression"}, description = "0x31 lamp self test passes and result can be read")
    public void selfTestPasses() {
        ecu.extendedSession();
        assertEquals(ecu.startLampSelfTest(), 0);
        assertEquals(ecu.lampSelfTestResult(), 0);
    }

    @Test(groups = {"regression"}, description = "0x31 results without a run are rejected")
    public void selfTestResultWithoutRun() {
        ecu.extendedSession();
        ecu.send(0x31, 0x03, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_CONDITIONS_NOT_CORRECT);
    }

    @Test(groups = {"regression"}, description = "0x31 self test is refused while a lamp is forced")
    public void selfTestRefusedWhileForced() {
        ecu.extendedSession();
        ecu.force(Lamp.LB, true);
        ecu.send(0x31, 0x01, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_CONDITIONS_NOT_CORRECT);
    }

    @Test(groups = {"regression"}, description = "0x31 with an unknown subfunction is rejected")
    public void routineUnknownSubfunction() {
        ecu.extendedSession();
        ecu.send(0x31, 0x04, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_SUBFUNCTION_NOT_SUPPORTED);
    }

    @Test(groups = {"regression"}, description = "0x31 with an unknown routine identifier is rejected")
    public void routineUnknownIdentifier() {
        ecu.extendedSession();
        ecu.send(0x31, 0x01, 0x12, 0x34);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test(groups = {"regression"}, description = "unknown service is rejected")
    public void unknownService() {
        ecu.send(0x85, 0x01);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED);
    }

    @Test(groups = {"regression"}, description = "0x3E tester present is acknowledged")
    public void testerPresent() {
        ecu.testerPresent();
        assertEquals(ecu.lastResponse(), new byte[] {0x7E, 0x00});
    }
}
