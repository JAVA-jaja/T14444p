package th.ac.ipm.auth;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Prints an ASCII summary table (TC | Test Case | Result) after each test class finishes.
 */
public class TestSummaryExtension implements TestWatcher, AfterAllCallback {

    private static final Pattern TC_PATTERN = Pattern.compile("^(TC-\\d+)\\b");
    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RESET = "\u001B[0m";

    private record Row(String tc, String name, String status) {}

    private final List<Row> rows = new ArrayList<>();

    @Override
    public void testSuccessful(ExtensionContext context) {
        addRow(context, "PASS");
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        addRow(context, "FAIL");
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        addRow(context, "SKIP");
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        addRow(context, "SKIP");
    }

    private void addRow(ExtensionContext context, String status) {
        String displayName = context.getDisplayName();
        Matcher m = TC_PATTERN.matcher(displayName);
        String tc = m.find() ? m.group(1) : String.format("TC-%02d", rows.size() + 1);
        String methodName = context.getTestMethod().map(java.lang.reflect.Method::getName).orElse(displayName);
        rows.add(new Row(tc, methodName, status));
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (rows.isEmpty()) {
            return;
        }
        String className = context.getRequiredTestClass().getSimpleName();
        int tcWidth = Math.max(4, rows.stream().mapToInt(r -> r.tc().length()).max().orElse(5));
        int nameWidth = Math.max(9, rows.stream().mapToInt(r -> r.name().length()).max().orElse(9));
        int resWidth = 6;

        String border = "+" + "-".repeat(tcWidth + 2) + "+" + "-".repeat(nameWidth + 2) + "+" + "-".repeat(resWidth + 2) + "+";
        StringBuilder sb = new StringBuilder();
        sb.append("\n====== ").append(className).append(" ======\n");
        sb.append(border).append('\n');
        sb.append(String.format("| %-" + tcWidth + "s | %-" + nameWidth + "s | %-" + resWidth + "s |\n", "TC", "Test Case", "Result"));
        sb.append(border).append('\n');

        long pass = 0;
        long fail = 0;
        for (Row r : rows) {
            String colored;
            if ("PASS".equals(r.status())) {
                pass++;
                colored = GREEN + String.format("%-" + resWidth + "s", "PASS") + RESET;
            } else if ("FAIL".equals(r.status())) {
                fail++;
                colored = RED + String.format("%-" + resWidth + "s", "FAIL") + RESET;
            } else {
                colored = YELLOW + String.format("%-" + resWidth + "s", "SKIP") + RESET;
            }
            sb.append(String.format("| %-" + tcWidth + "s | %-" + nameWidth + "s | %s |\n", r.tc(), r.name(), colored));
        }

        sb.append(border).append('\n');
        String summary = String.format("PASS %d / FAIL %d / TOTAL %d", pass, fail, rows.size());
        int innerWidth = tcWidth + nameWidth + resWidth + 8;
        sb.append(String.format("| %-" + innerWidth + "s |\n", summary));
        sb.append(border).append('\n');
        System.out.println(sb);
    }
}
