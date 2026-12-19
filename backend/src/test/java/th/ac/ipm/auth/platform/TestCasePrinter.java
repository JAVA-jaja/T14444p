package th.ac.ipm.auth.platform;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/** Prints one PASS / FAIL line per test case (like "go test -v"), grouped by use case. Used by the files in "unit test". */
public class TestCasePrinter implements TestWatcher, BeforeAllCallback {
    @Override public void beforeAll(ExtensionContext c) { System.out.println("=== " + c.getDisplayName()); }
    @Override public void testSuccessful(ExtensionContext c) { System.out.println("--- PASS: " + c.getDisplayName()); }
    @Override public void testFailed(ExtensionContext c, Throwable e) { System.out.println("--- FAIL: " + c.getDisplayName() + " : " + e.getMessage()); }
}
