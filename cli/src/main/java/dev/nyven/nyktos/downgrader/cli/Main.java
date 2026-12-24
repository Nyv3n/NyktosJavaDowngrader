package dev.nyven.nyktos.downgrader.cli;

import dev.nyven.nyktos.downgrader.DowngradeResult;
import dev.nyven.nyktos.downgrader.Downgrader;
import dev.nyven.nyktos.downgrader.JavaTarget;
import dev.nyven.nyktos.downgrader.Problem;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Iterator;

/** The command line of the downgrader. */
public final class Main {

    private static final String USAGE = """
            Usage: downgrader --target <version> --input <path> --output <path> [options]
                   downgrader --list-support <version>

              --target               Java version the result runs on: 8, 11, 16 or 17
              --input                jar or folder with classes
              --output               jar or folder to write

            Options:
              --class-path           jars and folders the input uses, separated by '%s'
              --package              package for the replacements of missing JDK classes and methods,
                                     for example com.example.mod.jdk
              --shared-replacements  converted jar whose replacement types are used
              --virtual-threads      run virtual threads as ordinary threads instead of refusing them

              --list-support         lists what is missing on a Java version, and whether it is replaced

            Exit code: 0 written, 1 the input cannot be converted, 2 wrong arguments or file error
            """.formatted(File.pathSeparator);

    private Main() {
    }

    /**
     * Runs the program and ends the process.
     *
     * @param args the arguments
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }

    /**
     * Runs the program.
     *
     * @param args the arguments
     * @param out  receives the help text
     * @param err  receives problems and errors
     * @return the exit code
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (Arrays.asList(args).contains("--help")) {
            out.print(USAGE);
            return 0;
        }
        try {
            if (args.length == 2 && args[0].equals("--list-support")) {
                Downgrader.supportTable(parseTarget(args[1])).forEach(out::println);
                return 0;
            }
            DowngradeResult result = parse(args).run();
            for (Problem problem : result.problems()) {
                err.println(problem);
            }
            if (!result.successful()) {
                err.println("Problems: " + result.problems().size() + ". Nothing was written.");
                return 1;
            }
            return 0;
        } catch (IllegalArgumentException e) {
            err.println(e.getMessage());
            err.print(USAGE);
            return 2;
        } catch (IOException e) {
            err.println(e);
            return 2;
        }
    }

    private static Downgrader parse(String[] args) {
        Path input = null;
        Path output = null;
        JavaTarget target = null;
        Downgrader.Builder builder = Downgrader.builder();
        Iterator<String> rest = Arrays.asList(args).iterator();
        while (rest.hasNext()) {
            String option = rest.next();
            if (option.equals("--virtual-threads")) {
                builder.virtualThreadsAsPlatformThreads(true);
                continue;
            }
            if (!rest.hasNext()) {
                throw new IllegalArgumentException("Value missing for " + option);
            }
            String value = rest.next();
            switch (option) {
                case "--input" -> input = Path.of(value);
                case "--output" -> output = Path.of(value);
                case "--target" -> target = parseTarget(value);
                case "--class-path" -> builder.classPath(
                        Arrays.stream(value.split(File.pathSeparator))
                                .filter(path -> !path.isEmpty()).map(Path::of).toList());
                case "--package" -> builder.replacementPackage(value);
                case "--shared-replacements" -> builder.sharedReplacements(Path.of(value));
                default -> throw new IllegalArgumentException("Unknown option " + option);
            }
        }
        if (input == null || output == null || target == null) {
            throw new IllegalArgumentException("--target, --input and --output are required");
        }
        return builder.input(input).output(output).target(target).build();
    }

    private static JavaTarget parseTarget(String value) {
        try {
            return JavaTarget.of(Integer.parseInt(value));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Not a Java version: " + value, e);
        }
    }
}
