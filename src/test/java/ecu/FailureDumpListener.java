package ecu;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.testng.ITestListener;
import org.testng.ITestResult;

/** On failure, writes the request/response transcript of the ECU session to target/failure-dumps. */
public class FailureDumpListener implements ITestListener {

    @Override
    public void onTestFailure(ITestResult result) {
        Object instance = result.getInstance();
        if (!(instance instanceof BaseEcuTest)) {
            return;
        }
        EcuSession session = ((BaseEcuTest) instance).session();
        StringBuilder sb = new StringBuilder();
        sb.append("Test: ").append(result.getTestClass().getName()).append('.').append(result.getName()).append('\n');
        sb.append("Failure: ").append(result.getThrowable()).append("\n\nTranscript:\n");
        if (session != null) {
            session.transcript().forEach(line -> sb.append(line).append('\n'));
        }
        try {
            Path dir = Paths.get("target", "failure-dumps");
            Files.createDirectories(dir);
            String name = result.getTestClass().getRealClass().getSimpleName() + "." + result.getName() + ".txt";
            Files.write(dir.resolve(name.replaceAll("[^A-Za-z0-9._-]", "_")), sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.err.println("Could not write failure dump: " + e);
        }
    }
}
