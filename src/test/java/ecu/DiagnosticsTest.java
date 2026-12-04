package ecu;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Diagnostic services")
class DiagnosticsTest {

    private EcuSession ecu;

    @BeforeEach
    void setUp() {
        ecu = new EcuSession();
    }

    private void assertNegative(int expectedNrc) {
        assertTrue(ecu.isNegative(), "expected a negative response, got " + EcuSession.hex(ecu.lastResponse()));
        assertEquals(expectedNrc, ecu.nrc());
    }

    @Tag("smoke")
    @Test
    @DisplayName("0x22 read software version")
    void readSoftwareVersion() {
        assertEquals("SIM-1.0.0", ecu.softwareVersion());
    }

    @Test
    @DisplayName("0x22 unknown identifier is rejected")
    void readUnknownDid() {
        ecu.send(0x22, 0x99, 0x99);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Tag("smoke")
    @Test
    @DisplayName("0x2E write DRL level and read it back")
    void writeAndReadBack() {
        ecu.extendedSession();
        ecu.writeDrlLevel(80);
        assertEquals(80, ecu.drlLevel());
    }

    @ParameterizedTest(name = "0x2E value {0} is out of range")
    @CsvSource({"101", "200", "255"})
    void writeOutOfRange(int value) {
        ecu.extendedSession();
        ecu.send(0x2E, 0x22, 0x00, value);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Test
    @DisplayName("0x2E and 0x2F and 0x31 are refused in the default session")
    void refusedInDefaultSession() {
        ecu.send(0x2E, 0x22, 0x00, 10);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
        ecu.send(0x2F, 0x30, 0x01, 0x03, 0x01);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
        ecu.send(0x31, 0x01, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
    }

    @Test
    @DisplayName("0x2F positive response format")
    void ioControlResponseFormat() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x30, 0x01, 0x03, 0x01);
        assertArrayEquals(new byte[] {0x6F, 0x30, 0x01, 0x03, 0x01}, ecu.lastResponse());
    }

    @Test
    @DisplayName("0x2F invalid state value is rejected")
    void ioControlInvalidState() {
        ecu.extendedSession();
        ecu.send(0x2F, 0x30, 0x01, 0x03, 0x05);
        assertNegative(SimulatedEcu.NRC_REQUEST_OUT_OF_RANGE);
    }

    @Tag("smoke")
    @Test
    @DisplayName("0x31 lamp self test passes and result can be read")
    void selfTestPasses() {
        ecu.extendedSession();
        assertEquals(0, ecu.startLampSelfTest());
        assertEquals(0, ecu.lampSelfTestResult());
    }

    @Test
    @DisplayName("0x31 results without a run are rejected")
    void selfTestResultWithoutRun() {
        ecu.extendedSession();
        ecu.send(0x31, 0x03, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_CONDITIONS_NOT_CORRECT);
    }

    @Test
    @DisplayName("0x31 self test is refused while a lamp is forced")
    void selfTestRefusedWhileForced() {
        ecu.extendedSession();
        ecu.force(Lamp.LB, true);
        ecu.send(0x31, 0x01, 0xFF, 0x00);
        assertNegative(SimulatedEcu.NRC_CONDITIONS_NOT_CORRECT);
    }

    @Test
    @DisplayName("unknown service is rejected")
    void unknownService() {
        ecu.send(0x85, 0x01);
        assertNegative(SimulatedEcu.NRC_SERVICE_NOT_SUPPORTED);
    }

    @Test
    @DisplayName("0x3E tester present is acknowledged")
    void testerPresent() {
        ecu.testerPresent();
        assertArrayEquals(new byte[] {0x7E, 0x00}, ecu.lastResponse());
    }
}
