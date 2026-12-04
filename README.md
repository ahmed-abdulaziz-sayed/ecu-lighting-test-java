# ECU lighting tests in Java (simulated ECU)

> **Note:** this is a sample framework I wrote to demonstrate a test pattern against a **simulated** ECU. It is not employer work and is not tied to any vehicle programme or customer. All identifiers (DIDs, routine IDs, values) are invented and illustrative. No real signal database, diagnostic description file or bench documentation is used.

JUnit 5 tests that switch lamp loads on and off and exercise diagnostic services on a small simulated lighting control unit. Everything runs on a clean machine, no hardware needed.

## What it covers
- **Lamp loads:** high beam (HB), low beam (LB), daytime running light (DRL), position light (PL), turn indicator (TI), stop/rear position (SRP) and corner light (CL). Parametrised over all lamps: start state, switch on and off, isolation between lamps, release of forced outputs.
- **Diagnostics (UDS style):**
  - `0x22` ReadDataByIdentifier
  - `0x2E` WriteDataByIdentifier (with range checks)
  - `0x2F` InputOutputControlByIdentifier (short term adjustment and return control)
  - `0x31` RoutineControl (start, results, and refusal when conditions are not met)
  - session handling (`0x10`), tester present (`0x3E`) and negative responses (service not supported in session, request out of range, conditions not correct)

## Structure
```
src/main/java/ecu/SimulatedEcu.java   the simulated ECU: answers raw request bytes
src/main/java/ecu/Lamp.java           lamp enum with its (illustrative) identifiers
src/test/java/ecu/EcuSession.java     test-side client, the page-object equivalent
src/test/java/ecu/LampLoadTest.java   lamp switching and checking
src/test/java/ecu/DiagnosticsTest.java  service-level and negative-response tests
.github/workflows/                    CI
```
Tests call methods such as `force(Lamp.HB, true)` and `isOn(Lamp.HB)`. The raw bytes live in one place (`EcuSession.send`). To run the same tests against a real bench, swap that transport.

## Run it
Needs JDK 11+ and Maven 3.8+.
```bash
mvn test
mvn test -Dgroups=smoke     # smoke subset
```

## Notes
- All identifiers are invented and illustrative: lamp status DIDs `0x2001`-`0x2007`, IO control DIDs `0x3001`-`0x3007`, DRL level `0x2200`, software version `0x2100`, routine `0xFF00`.
- The simulator implements only what the tests need. It is not a full UDS stack.
