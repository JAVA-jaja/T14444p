package th.ac.ipm.auth.platform;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.ExtensionContext.Namespace;
import org.junit.jupiter.api.extension.TestWatcher;

/**
 * Prints a clean summary table (TC | Test Case | Result) with PASS/FAIL totals
 * once all tests (including @Nested classes) in a test class finish.
 */
public class UseCaseTablePrinter implements BeforeAllCallback, AfterAllCallback, TestWatcher {

    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String BOLD = "\u001B[1m";
    private static final String RESET = "\u001B[0m";

    private record TestRow(String label, boolean passed) {}

    private static Class<?> rootTestClass(ExtensionContext context) {
        Class<?> current = context.getRequiredTestClass();
        while (current.isMemberClass() && current.getEnclosingClass() != null) {
            current = current.getEnclosingClass();
        }
        return current;
    }

    private static boolean isRootContainer(ExtensionContext context) {
        return context.getTestClass().map(c -> !c.isMemberClass()).orElse(false);
    }

    @SuppressWarnings("unchecked")
    private static List<TestRow> rowsForRoot(ExtensionContext context) {
        Class<?> rootClass = rootTestClass(context);
        ExtensionContext.Store store = context.getRoot().getStore(Namespace.create(UseCaseTablePrinter.class, rootClass));
        return (List<TestRow>) store.getOrComputeIfAbsent("rows", k -> new ArrayList<TestRow>(), List.class);
    }

    private static String buildLabel(ExtensionContext context) {
        String display = context.getDisplayName().replaceFirst("^TC-\\d+\\s+", "");
        Class<?> testClass = context.getRequiredTestClass();
        if (testClass.isMemberClass()) {
            return "[" + testClass.getSimpleName() + "] " + display;
        }
        return display;
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        if (isRootContainer(context)) {
            rowsForRoot(context).clear();
        }
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        rowsForRoot(context).add(new TestRow(buildLabel(context), true));
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        rowsForRoot(context).add(new TestRow(buildLabel(context), false));
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (!isRootContainer(context)) {
            return;
        }
        List<TestRow> rows = rowsForRoot(context);
        if (rows.isEmpty()) {
            return;
        }

        int tcWidth = Math.max(5, String.format("TC-%02d", rows.size()).length());
        int nameWidth = Math.max("Test Case".length(), rows.stream().mapToInt(r -> r.label().length()).max().orElse(20));
        int resWidth = 6; // "Result"

        String border = "+" + "-".repeat(tcWidth + 2) + "+" + "-".repeat(nameWidth + 2) + "+" + "-".repeat(resWidth + 2) + "+";
        String title = context.getRequiredTestClass().getSimpleName();

        long passCount = rows.stream().filter(TestRow::passed).count();
        long failCount = rows.size() - passCount;

        StringBuilder out = new StringBuilder();
        out.append('\n');
        out.append("===== ").append(title).append(" =====\n");
        out.append(border).append('\n');
        out.append(String.format("| %-" + tcWidth + "s | %-" + nameWidth + "s | %-" + resWidth + "s |%n",
                "TC", "Test Case", "Result"));
        out.append(border).append('\n');

        for (int i = 0; i < rows.size(); i++) {
            TestRow row = rows.get(i);
            String tcCode = String.format("TC-%02d", i + 1);
            String plainStatus = row.passed() ? "PASS" : "FAIL";
            String coloredStatus = (row.passed() ? GREEN : RED) + plainStatus + RESET + " ".repeat(resWidth - plainStatus.length());
            out.append(String.format("| %-" + tcWidth + "s | %-" + nameWidth + "s | %s |%n",
                    tcCode, row.label(), coloredStatus));
        }

        out.append(border).append('\n');

        String summaryPlain = String.format("PASS %d / FAIL %d / TOTAL %d", passCount, failCount, rows.size());
        String summaryColored = String.format("%sPASS %d%s / %sFAIL %d%s / %sTOTAL %d%s",
                GREEN, passCount, RESET,
                RED, failCount, RESET,
                BOLD, rows.size(), RESET);
        int innerWidth = tcWidth + nameWidth + resWidth + 6;
        int trailingSpaces = Math.max(0, innerWidth - summaryPlain.length());
        out.append("| ").append(summaryColored).append(" ".repeat(trailingSpaces)).append(" |\n");
        out.append(border).append('\n');

        System.out.print(out);
    }
}
