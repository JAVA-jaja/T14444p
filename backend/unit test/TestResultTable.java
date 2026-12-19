package th.ac.ipm.testsupport;

import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/** Prints the outcomes reported by JUnit after the tests have finished. */
public final class TestResultTable implements TestWatcher, AfterAllCallback {
    private final Map<String, String[]> results = new TreeMap<>();

    private void record(ExtensionContext context, String result) {
        String id = context.getDisplayName().split(" ", 2)[0];
        String method = context.getRequiredTestMethod().getName();
        results.put(id, new String[] {method, result});
    }

    @Override public void testSuccessful(ExtensionContext context) { record(context, "PASS"); }
    @Override public void testFailed(ExtensionContext context, Throwable cause) { record(context, "FAIL"); }
    @Override public void testAborted(ExtensionContext context, Throwable cause) { record(context, "SKIP"); }
    @Override public void testDisabled(ExtensionContext context, java.util.Optional<String> reason) { record(context, "SKIP"); }

    @Override public void afterAll(ExtensionContext context) {
        String name = context.getRequiredTestClass().getSimpleName();
        int pass = 0, fail = 0, skip = 0;
        String line = "+-------+------------------------------------------------+--------+";
        System.out.println("\n===== " + name + " =====");
        System.out.println(line);
        System.out.printf("| %-5s | %-46s | %-6s |%n", "TC", "Test Case", "Result");
        System.out.println(line);
        for (var entry : results.entrySet()) {
            String[] row = entry.getValue();
            System.out.printf("| %-5s | %-46s | %-6s |%n", entry.getKey(), row[0], row[1]);
            if ("PASS".equals(row[1])) pass++;
            else if ("FAIL".equals(row[1])) fail++;
            else skip++;
        }
        System.out.println(line);
        System.out.printf("PASS %d / FAIL %d / SKIP %d / TOTAL %d%n", pass, fail, skip, results.size());
    }
}

