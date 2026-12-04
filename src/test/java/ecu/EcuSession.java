package ecu;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Test-side client for the ECU: the page-object equivalent. Tests use these methods only.
 * To run against a real bench, swap the transport in {@link #send(int...)}.
 */
public class EcuSession {

    private final SimulatedEcu ecu = new SimulatedEcu();
    private byte[] lastResponse = new byte[0];
    private final List<String> transcript = new ArrayList<>();

    public byte[] send(int... request) {
        byte[] req = new byte[request.length];
        for (int i = 0; i < request.length; i++) req[i] = (byte) request[i];
        lastResponse = ecu.handle(req);
        transcript.add("-> " + hex(req) + "   <- " + hex(lastResponse));
        return lastResponse;
    }

    /** Every request and response of this session, dumped by the failure listener. */
    public List<String> transcript() {
        return transcript;
    }

    public byte[] lastResponse() {
        return lastResponse;
    }

    public boolean isNegative() {
        return lastResponse.length == 3 && (lastResponse[0] & 0xFF) == 0x7F;
    }

    public int nrc() {
        if (!isNegative()) throw new AssertionError("Not a negative response: " + hex(lastResponse));
        return lastResponse[2] & 0xFF;
    }

    private byte[] positive(int... request) {
        byte[] response = send(request);
        if (isNegative()) {
            throw new AssertionError("Expected positive response, got " + hex(response));
        }
        return response;
    }

    // session
    public void extendedSession() { positive(0x10, 0x03); }
    public void defaultSession() { positive(0x10, 0x01); }
    public void testerPresent() { positive(0x3E, 0x00); }

    // lamps
    public void force(Lamp lamp, boolean on) {
        int did = lamp.ioControlDid();
        positive(0x2F, did >> 8, did & 0xFF, 0x03, on ? 1 : 0);
    }

    public void release(Lamp lamp) {
        int did = lamp.ioControlDid();
        positive(0x2F, did >> 8, did & 0xFF, 0x00);
    }

    public boolean isOn(Lamp lamp) {
        return readDid(lamp.statusDid())[0] == 1;
    }

    // diagnostics
    public byte[] readDid(int did) {
        byte[] r = positive(0x22, did >> 8, did & 0xFF);
        return Arrays.copyOfRange(r, 3, r.length);
    }

    public String softwareVersion() {
        return new String(readDid(SimulatedEcu.DID_SW_VERSION), StandardCharsets.US_ASCII);
    }

    public void writeDrlLevel(int level) {
        positive(0x2E, SimulatedEcu.DID_DRL_LEVEL >> 8, SimulatedEcu.DID_DRL_LEVEL & 0xFF, level);
    }

    public int drlLevel() {
        return readDid(SimulatedEcu.DID_DRL_LEVEL)[0] & 0xFF;
    }

    public int startLampSelfTest() {
        return positive(0x31, 0x01, 0xFF, 0x00)[4] & 0xFF;
    }

    public int lampSelfTestResult() {
        return positive(0x31, 0x03, 0xFF, 0x00)[4] & 0xFF;
    }

    public static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) sb.append(String.format("%02X ", b & 0xFF));
        return sb.toString().trim();
    }
}
