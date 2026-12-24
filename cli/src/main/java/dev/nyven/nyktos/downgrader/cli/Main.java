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

/** The command line of the downgrader. */
public final class Main {

    private static final String USAGE = """
            Usage: downgrader --target <version> --input <path> --output <path> [--class-path <paths>]

              --target      Java version the result runs on: 11, 16 or 17
              --input       jar or folder with classes
              --output      jar or folder to write
              --class-path  jars and folders the input uses, separated by '%s'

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
        for (int i = 0; i < args.length; i += 2) {
            if (i + 1 == args.length) {
                throw new IllegalArgumentException("Value missing for " + args[i]);
            }
            String value = args[i + 1];
            switch (args[i]) {
                case "--input" -> input = Path.of(value);
                case "--output" -> output = Path.of(value);
                case "--target" -> target = parseTarget(value);
                case "--class-path" -> builder.classPath(
                        Arrays.stream(value.split(File.pathSeparator))
                                .filter(path -> !path.isEmpty()).map(Path::of).toList());
                default -> throw new IllegalArgumentException("Unknown option " + args[i]);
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
