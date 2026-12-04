package ecu;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/**
 * Small in-process UDS style simulator for a lighting control unit.
 * Services: 0x10, 0x22, 0x2E, 0x2F, 0x31, 0x3E. All identifiers are illustrative.
 */
public class SimulatedEcu {

    public static final int DID_SW_VERSION = 0x2100;
    public static final int DID_DRL_LEVEL = 0x2200;
    public static final int RID_LAMP_SELF_TEST = 0xFF00;

    public static final int NRC_SERVICE_NOT_SUPPORTED = 0x11;
    public static final int NRC_SUBFUNCTION_NOT_SUPPORTED = 0x12;
    public static final int NRC_INCORRECT_LENGTH = 0x13;
    public static final int NRC_CONDITIONS_NOT_CORRECT = 0x22;
    public static final int NRC_REQUEST_OUT_OF_RANGE = 0x31;
    public static final int NRC_SERVICE_NOT_SUPPORTED_IN_SESSION = 0x7F;

    private int session = 0x01;
    private final Map<Lamp, Integer> ecuState = new EnumMap<>(Lamp.class);
    private final Map<Lamp, Integer> forced = new EnumMap<>(Lamp.class);
    private int drlLevel = 50;
    private Integer selfTestResult = null;

    public SimulatedEcu() {
        for (Lamp lamp : Lamp.values()) {
            ecuState.put(lamp, 0);
        }
    }

    public byte[] handle(byte[] request) {
        if (request.length == 0) {
            return negative(0x00, NRC_INCORRECT_LENGTH);
        }
        int service = request[0] & 0xFF;
        switch (service) {
            case 0x10: return sessionControl(request);
            case 0x22: return readDid(request);
            case 0x2E: return writeDid(request);
            case 0x2F: return ioControl(request);
            case 0x31: return routineControl(request);
            case 0x3E: return testerPresent(request);
            default: return negative(service, NRC_SERVICE_NOT_SUPPORTED);
        }
    }

    private static byte[] negative(int service, int nrc) {
        return new byte[] {(byte) 0x7F, (byte) service, (byte) nrc};
    }

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    private static int u(byte b) {
        return b & 0xFF;
    }

    private int effective(Lamp lamp) {
        return forced.getOrDefault(lamp, ecuState.get(lamp));
    }

    private boolean extended() {
        return session == 0x03;
    }

    private byte[] sessionControl(byte[] r) {
        if (r.length != 2) return negative(0x10, NRC_INCORRECT_LENGTH);
        if (u(r[1]) != 0x01 && u(r[1]) != 0x03) return negative(0x10, NRC_SUBFUNCTION_NOT_SUPPORTED);
        session = u(r[1]);
        if (session == 0x01) forced.clear();
        return bytes(0x50, session, 0x00, 0x32, 0x01, 0xF4);
    }

    private byte[] testerPresent(byte[] r) {
        if (r.length != 2 || r[1] != 0x00) return negative(0x3E, NRC_SUBFUNCTION_NOT_SUPPORTED);
        return bytes(0x7E, 0x00);
    }

    private byte[] readDid(byte[] r) {
        if (r.length != 3) return negative(0x22, NRC_INCORRECT_LENGTH);
        int did = (u(r[1]) << 8) | u(r[2]);
        byte[] data;
        Lamp lamp = lampForStatusDid(did);
        if (lamp != null) {
            data = bytes(effective(lamp));
        } else if (did == DID_SW_VERSION) {
            data = "SIM-1.0.0".getBytes(StandardCharsets.US_ASCII);
        } else if (did == DID_DRL_LEVEL) {
            data = bytes(drlLevel);
        } else {
            return negative(0x22, NRC_REQUEST_OUT_OF_RANGE);
        }
        byte[] out = new byte[3 + data.length];
        out[0] = 0x62;
        out[1] = r[1];
        out[2] = r[2];
        System.arraycopy(data, 0, out, 3, data.length);
        return out;
    }

    private byte[] writeDid(byte[] r) {
        if (!extended()) return negative(0x2E, NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
        if (r.length < 4) return negative(0x2E, NRC_INCORRECT_LENGTH);
        int did = (u(r[1]) << 8) | u(r[2]);
        if (did != DID_DRL_LEVEL) return negative(0x2E, NRC_REQUEST_OUT_OF_RANGE);
        if (r.length != 4) return negative(0x2E, NRC_INCORRECT_LENGTH);
        if (u(r[3]) > 100) return negative(0x2E, NRC_REQUEST_OUT_OF_RANGE);
        drlLevel = u(r[3]);
        return bytes(0x6E, r[1], r[2]);
    }

    private byte[] ioControl(byte[] r) {
        if (!extended()) return negative(0x2F, NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
        if (r.length < 4) return negative(0x2F, NRC_INCORRECT_LENGTH);
        int did = (u(r[1]) << 8) | u(r[2]);
        Lamp lamp = lampForIoDid(did);
        if (lamp == null) return negative(0x2F, NRC_REQUEST_OUT_OF_RANGE);
        int option = u(r[3]);
        if (option == 0x00) {
            forced.remove(lamp);
            return bytes(0x6F, r[1], r[2], 0x00);
        }
        if (option == 0x03) {
            if (r.length != 5) return negative(0x2F, NRC_INCORRECT_LENGTH);
            if (u(r[4]) > 1) return negative(0x2F, NRC_REQUEST_OUT_OF_RANGE);
            forced.put(lamp, u(r[4]));
            return bytes(0x6F, r[1], r[2], 0x03, r[4]);
        }
        return negative(0x2F, NRC_REQUEST_OUT_OF_RANGE);
    }

    private byte[] routineControl(byte[] r) {
        if (!extended()) return negative(0x31, NRC_SERVICE_NOT_SUPPORTED_IN_SESSION);
        if (r.length < 4) return negative(0x31, NRC_INCORRECT_LENGTH);
        int sub = u(r[1]);
        int rid = (u(r[2]) << 8) | u(r[3]);
        if (sub < 1 || sub > 3) return negative(0x31, NRC_SUBFUNCTION_NOT_SUPPORTED);
        if (rid != RID_LAMP_SELF_TEST) return negative(0x31, NRC_REQUEST_OUT_OF_RANGE);
        switch (sub) {
            case 0x01:
                if (!forced.isEmpty()) return negative(0x31, NRC_CONDITIONS_NOT_CORRECT);
                selfTestResult = 0x00;
                return bytes(0x71, 0x01, r[2], r[3], selfTestResult);
            case 0x02:
                return bytes(0x71, 0x02, r[2], r[3]);
            default:
                if (selfTestResult == null) return negative(0x31, NRC_CONDITIONS_NOT_CORRECT);
                return bytes(0x71, 0x03, r[2], r[3], selfTestResult);
        }
    }

    private static Lamp lampForStatusDid(int did) {
        for (Lamp l : Lamp.values()) if (l.statusDid() == did) return l;
        return null;
    }

    private static Lamp lampForIoDid(int did) {
        for (Lamp l : Lamp.values()) if (l.ioControlDid() == did) return l;
        return null;
    }
}
