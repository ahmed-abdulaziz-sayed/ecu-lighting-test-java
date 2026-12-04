# ECU lighting tests, Java + TestNG (sample project)

A sample test framework for a **simulated** lighting ECU that speaks UDS-style diagnostic requests. It is a portfolio project: the ECU is a small Java class in `src/main`, the identifiers are invented, and nothing here comes from an employer, a customer or a real vehicle.

## What it covers

| Service | What the tests check |
|---|---|
| 0x22 Read data by identifier | software version, unknown identifier rejected |
| 0x2E Write data by identifier | DRL level write and read back, out-of-range values rejected |
| 0x2F Input/output control | force and release each lamp load, response format, invalid state rejected |
| 0x31 Routine control | lamp self test, results without a run rejected, self test refused while a lamp is forced |
| 0x3E Tester present | acknowledged |

Lamp loads: HB, LB, DRL, PL, TI, SRP, CL. Services 0x2E, 0x2F and 0x31 are refused in the default session (negative response 0x7F).

Suites: **78 tests in the regression suite, 12 in the smoke suite**. Malformed requests are covered too: wrong request length, unknown identifiers, unsupported control options and subfunctions, an empty request, and a rejected request leaving the ECU usable.

## Framework

- Java 11+, Maven, **TestNG 7**.
- Test classes: `LampLoadTest` (lamp loads), `DiagnosticsTest` (0x22 / 0x2E / 0x2F / 0x31 / 0x3E and their negative responses), `SessionTest` (session handling and what a session change releases).
- `BaseEcuTest` gives every test method a fresh ECU session.
- `@DataProvider` drives the per-lamp tests and the out-of-range and wrong-session negative cases.
- Groups: `smoke` and `regression`. Suites: `src/test/resources/testng-smoke.xml` and `testng-regression.xml`.
- Parallel execution: the suites run test classes on 2 threads (`parallel="classes"`).
- `FailureDumpListener` (a TestNG `ITestListener`) writes the full request and response transcript of a failed test to `target/failure-dumps/`.
- Reports: TestNG and Surefire reports in `target/surefire-reports/`.

## Run

```bash
mvn test                                                    # regression suite
mvn test -DsuiteXmlFile=src/test/resources/testng-smoke.xml # smoke suite
```

## CI

GitHub Actions runs the smoke suite first, then the regression suite, and uploads the reports and any failure dumps as an artifact.

## Scope

Sample project. It tests a simulator only. It does not claim to represent any production ECU, tester tool or diagnostic database.
