import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.tasks.TaskAction;

import org.jacoco.core.analysis.Analyzer;
import org.jacoco.core.analysis.IClassCoverage;
import org.jacoco.core.analysis.CoverageBuilder;
import org.jacoco.core.analysis.ICounter;
import org.jacoco.core.tools.ExecFileLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Coverage gate: per-module LINE floor + aggregate floor.
 *
 * For every module entry: loads build/jacoco/test.exec, analyzes
 * build/classes/java/main, sums the LINE counter across all classes and
 * compares against the module floor. Missing exec data hard-fails the gate
 * (tests ran but the agent did not write data — a broken wiring, not a
 * coverage result). A module with 0/0 lines (nothing instrumented) is
 * skipped. The aggregate LINE % over all measured modules must meet the
 * aggregate floor.
 */
public class JacocoCoverageGateTask extends DefaultTask {

    /** One measured module: name, exec file, classes dir, LINE floor (0.0-1.0). */
    public static class ModuleEntry {
        public final String name;
        public final File execFile;
        public final File classesDir;
        public final double floor;

        public ModuleEntry(String name, File execFile, File classesDir, double floor) {
            this.name = name;
            this.execFile = execFile;
            this.classesDir = classesDir;
            this.floor = floor;
        }
    }

    private List<ModuleEntry> modules = new ArrayList<>();
    private double aggregateFloor = 0.80;

    public void setModules(List<ModuleEntry> m) { this.modules = m; }
    public void setAggregateFloor(double v) { this.aggregateFloor = v; }

    public JacocoCoverageGateTask() {
        setDescription("Gate per-module LINE coverage floors + aggregate floor");
        setGroup("verification");
    }

    @TaskAction
    public void run() {
        List<String> violations = new ArrayList<>();
        long aggCovered = 0;
        long aggTotal = 0;
        int measured = 0;

        getLogger().lifecycle("coverage-gate:");
        for (ModuleEntry e : modules) {
            if (!e.execFile.exists()) {
                throw new GradleException(
                    "coverage-gate: MISSING exec data for " + e.name
                    + " (" + e.execFile + ") — tests ran without the JaCoCo agent");
            }
            double[] counts = measure(e);
            if (counts == null) {
                getLogger().lifecycle(String.format("  %-28s SKIPPED — no instrumented lines (0/0)", e.name));
                continue;
            }
            long total = (long) counts[0];
            long covered = (long) counts[1];
            double pct = total == 0 ? 0.0 : covered * 100.0 / total;
            measured++;
            aggCovered += covered;
            aggTotal += total;

            boolean ok = pct + 1e-9 >= e.floor * 100.0;
            getLogger().lifecycle(String.format(
                "  %-28s %6.2f %%   floor %3.0f %%   %s",
                e.name, pct, e.floor * 100.0, ok ? "ok" : "VIOLATION"));
            if (!ok) {
                violations.add(String.format("%s: %.2f %% < floor %.0f %%", e.name, pct, e.floor * 100.0));
            }
        }

        double aggPct = aggTotal == 0 ? 0.0 : aggCovered * 100.0 / aggTotal;
        boolean aggOk = aggPct + 1e-9 >= aggregateFloor * 100.0;
        getLogger().lifecycle(String.format(
            "  %-28s %6.2f %%   floor %3.0f %%   %s",
            "AGGREGATE (" + measured + " of " + modules.size() + " modules)",
            aggPct, aggregateFloor * 100.0, aggOk ? "ok" : "VIOLATION"));
        if (!aggOk) {
            violations.add(String.format("aggregate: %.2f %% < floor %.0f %%", aggPct, aggregateFloor * 100.0));
        }

        if (!violations.isEmpty()) {
            throw new GradleException("coverage-gate: FAILED\n  " + String.join("\n  ", violations));
        }
        getLogger().lifecycle("coverage-gate: PASS");
    }

    /** @return {total, covered} LINE counts, or null when the module has no instrumented lines. */
    private double[] measure(ModuleEntry e) {
        ExecFileLoader loader = new ExecFileLoader();
        try {
            loader.load(e.execFile);
        } catch (Exception ex) {
            throw new GradleException(
                "coverage-gate: cannot read exec data for " + e.name + ": " + ex.getMessage());
        }
        if (loader.getSessionInfoStore().getInfos().isEmpty()) {
            // exec file exists but no session data — treat as missing data
            throw new GradleException(
                "coverage-gate: empty exec data for " + e.name + " — tests ran without the JaCoCo agent");
        }
        if (!e.classesDir.exists()) {
            return null;
        }
        CoverageBuilder builder = new CoverageBuilder();
        Analyzer analyzer = new Analyzer(loader.getExecutionDataStore(), builder);
        walk(e.classesDir, analyzer);
        long total = 0;
        long covered = 0;
        for (IClassCoverage cc : builder.getClasses()) {
            ICounter line = cc.getLineCounter();
            total += line.getTotalCount();
            covered += line.getCoveredCount();
        }
        return total == 0 ? null : new double[]{total, covered};
    }

    private void walk(File dir, Analyzer analyzer) {
        File[] entries = dir.listFiles();
        if (entries == null) return;
        for (File f : entries) {
            if (f.getName().endsWith(".class")) {
                try (InputStream is = new FileInputStream(f)) {
                    analyzer.analyzeAll(is, f.getName());
                } catch (Exception ignored) {
                    // unreadable class file — skip
                }
            } else if (f.isDirectory()) {
                walk(f, analyzer);
            }
        }
    }
}
