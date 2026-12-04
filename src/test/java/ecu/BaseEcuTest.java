package ecu;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

/** Base class: a fresh ECU session for every test method, and the failure-dump listener. */
@Listeners(FailureDumpListener.class)
public abstract class BaseEcuTest {

    protected EcuSession ecu;

    @BeforeMethod(alwaysRun = true)
    public void newSession() {
        ecu = new EcuSession();
    }

    public EcuSession session() {
        return ecu;
    }
}
