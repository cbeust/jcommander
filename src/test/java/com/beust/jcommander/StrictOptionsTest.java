package com.beust.jcommander;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Tests {@link JCommander#setStrictOptions(boolean)}, see https://github.com/cbeust/jcommander/issues/365
 */
@Test
public class StrictOptionsTest {

    private static class Args {
        @Parameter(names = {"-groups", "--groups"})
        private String groups;

        @Parameter(names = "-count")
        private int count;

        @Parameter(names = "-pair", arity = 2)
        private List<String> pair;

        @Parameter(names = "-list", variableArity = true)
        private List<String> list;

        @Parameter(names = "-debug")
        private boolean debug;

        @Parameter(names = "-flag", arity = 1)
        private boolean flag;

        @Parameter(names = "verbose")
        private boolean verbose;

        @DynamicParameter(names = "-D")
        private Map<String, String> properties = new HashMap<>();

        @Parameter
        private List<String> files = new ArrayList<>();
    }

    @Parameters(separators = "=")
    private static class EqualArgs {
        @Parameter(names = "--name")
        private String name;

        @Parameter
        private List<String> files = new ArrayList<>();
    }

    private static class NoMainParameter {
        @Parameter(names = "-groups")
        private String groups;
    }

    private static Args parse(String... argv) {
        Args args = new Args();
        strict(args).parse(argv);
        return args;
    }

    private static JCommander strict(Object args) {
        return JCommander.newBuilder().addObject(args).strictOptions(true).build();
    }

    private static void assertUnknownOption(JCommander jc, String option, String... argv) {
        assertThatThrownBy(() -> jc.parse(argv))
                .isInstanceOf(ParameterException.class)
                .hasMessage("Unknown option: " + option);
    }

    public void unknownOptionIsAMainParameterByDefault() {
        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("-goups", "fast", "--typo", "a.xml");
        assertThat(args.files).containsExactly("-goups", "fast", "--typo", "a.xml");
    }

    public void falseRestoresTheDefault() {
        Args args = new Args();
        JCommander jc = strict(args);
        jc.setStrictOptions(false);
        jc.parse("-goups");
        assertThat(args.files).containsExactly("-goups");
    }

    @DataProvider
    public Object[][] unknownOptions() {
        return new Object[][] {
                {"-goups", new String[] {"-goups", "fast", "a.xml"}},
                {"--goups", new String[] {"--goups", "fast"}},
                {"-goups", new String[] {"a.xml", "-goups"}},
                {"-goups", new String[] {"-groups", "fast", "-goups"}},
                {"-goups", new String[] {"-debug", "-goups"}},
                {"-goups", new String[] {"-flag", "true", "-goups"}},
                {"-goups", new String[] {"-pair", "-1", "-2", "-goups"}},
                {"-goups", new String[] {"-goups", "--", "a.xml"}},
                {"-goups=fast", new String[] {"-goups=fast"}},
                {"-group", new String[] {"-group", "fast"}},
                {"-GROUPS", new String[] {"-GROUPS", "fast"}},
                {"-Dkey", new String[] {"-Dkey"}},
                {"-1", new String[] {"-1"}},
        };
    }

    @Test(dataProvider = "unknownOptions")
    public void unknownOptionIsRejected(String option, String[] argv) {
        assertUnknownOption(strict(new Args()), option, argv);
    }

    public void unknownOptionIsRejectedWithoutValidation() {
        assertThatThrownBy(() -> strict(new Args()).parseWithoutValidation("-goups"))
                .isInstanceOf(ParameterException.class)
                .hasMessage("Unknown option: -goups");
    }

    public void unknownOptionIsRejectedWithoutAMainParameter() {
        assertUnknownOption(strict(new NoMainParameter()), "-goups", "-goups", "fast");
    }

    public void knownOptionsAndMainParameters() {
        Args args = parse("a.xml", "-groups", "fast", "verbose", "-debug", "b.xml");
        assertThat(args.groups).isEqualTo("fast");
        assertThat(args.verbose).isTrue();
        assertThat(args.debug).isTrue();
        assertThat(args.files).containsExactly("a.xml", "b.xml");
    }

    public void everyArgumentAfterTheDelimiterIsAMainParameter() {
        Args args = parse("-groups", "fast", "a.xml", "--", "-goups", "-groups", "--", "-1", "-Da=b");
        assertThat(args.groups).isEqualTo("fast");
        assertThat(args.files).containsExactly("a.xml", "-goups", "-groups", "--", "-1", "-Da=b");
        assertThat(args.properties).isEmpty();
    }

    public void optionValuesCanStartWithADash() {
        Args args = parse("-count", "-1", "-groups", "-goups", "-pair", "-2", "--x", "a.xml");
        assertThat(args.count).isEqualTo(-1);
        assertThat(args.groups).isEqualTo("-goups");
        assertThat(args.pair).containsExactly("-2", "--x");
        assertThat(args.files).containsExactly("a.xml");
    }

    public void variableArityStillEndsAtAKnownOption() {
        Args args = parse("-list", "a", "-1", "-goups", "-debug", "a.xml");
        assertThat(args.list).containsExactly("a", "-1", "-goups");
        assertThat(args.debug).isTrue();
        assertThat(args.files).containsExactly("a.xml");
    }

    public void aSingleDashIsAMainParameter() {
        assertThat(parse("-").files).containsExactly("-");
    }

    public void dynamicParameter() {
        Args args = parse("-Da=b", "-Dc=-d", "a.xml");
        assertThat(args.properties).isEqualTo(Map.of("a", "b", "c", "-d"));
        assertThat(args.files).containsExactly("a.xml");
    }

    public void separator() {
        EqualArgs args = new EqualArgs();
        strict(args).parse("--name=-x", "a.xml");
        assertThat(args.name).isEqualTo("-x");
        assertThat(args.files).containsExactly("a.xml");

        assertUnknownOption(strict(new EqualArgs()), "--nam=x", "--nam=x");
    }

    public void caseInsensitiveOption() {
        Args args = new Args();
        JCommander jc = strict(args);
        jc.setCaseSensitiveOptions(false);
        jc.parse("-GROUPS", "fast");
        assertThat(args.groups).isEqualTo("fast");
        assertUnknownOption(jc, "-GOUPS", "-GOUPS");
    }

    public void abbreviatedOption() {
        Args args = new Args();
        JCommander jc = strict(args);
        jc.setAllowAbbreviatedOptions(true);
        jc.parse("-gr", "fast");
        assertThat(args.groups).isEqualTo("fast");
        assertUnknownOption(jc, "-goups", "-goups");
        assertThatThrownBy(() -> jc.parse("-d", "-"))
                .isInstanceOf(ParameterException.class)
                .hasMessageStartingWith("Ambiguous option: -");
    }

    public void acceptUnknownOptionsWins() {
        Args args = new Args();
        JCommander jc = JCommander.newBuilder().addObject(args)
                .strictOptions(true).acceptUnknownOptions(true).build();
        jc.parse("-goups", "fast", "-groups", "slow", "--", "-x");
        assertThat(jc.getUnknownOptions()).containsExactly("-goups", "fast");
        assertThat(args.groups).isEqualTo("slow");
        assertThat(args.files).containsExactly("-x");
    }

    public void unknownOptionBeforeTheCommandIsRejected() {
        JCommander jc = strict(new NoMainParameter());
        jc.addCommand("run", new Args());
        assertUnknownOption(jc, "-goups", "-goups", "run");
        assertThatThrownBy(() -> jc.parse("rnu")).isInstanceOf(MissingCommandException.class);
    }

    public void commandNameCanStartWithADash() {
        Args run = new Args();
        JCommander jc = strict(new NoMainParameter());
        jc.addCommand("--run", run);
        jc.parse("--run", "a.xml");
        assertThat(jc.getParsedCommand()).isEqualTo("--run");
        assertThat(run.files).containsExactly("a.xml");
    }

    public void commandsInheritTheSetting() {
        Args run = new Args();
        Args nested = new Args();
        JCommander jc = new JCommander(new NoMainParameter());
        jc.addCommand("run", run);
        JCommander runCommand = jc.getCommands().get("run");
        runCommand.addCommand("nested", nested);
        jc.addCommand("other", new Args());
        // The options are shared, so the order does not matter
        jc.setStrictOptions(true);

        assertUnknownOption(jc, "-goups", "other", "-goups");
        assertUnknownOption(jc, "-goups", "run", "-goups");
        assertUnknownOption(jc, "-goups", "run", "nested", "-goups");

        jc.parse("run", "-groups", "fast", "nested", "-count", "-1", "--", "-goups");
        assertThat(run.groups).isEqualTo("fast");
        assertThat(nested.count).isEqualTo(-1);
        assertThat(nested.files).containsExactly("-goups");
    }

    public void delimiterBeforeACommandDoesNotApplyToTheCommand() {
        JCommander jc = strict(new NoMainParameter());
        jc.addCommand("run", new Args());
        assertUnknownOption(jc, "-goups", "--", "run", "-goups");
    }

    public void argumentFile() throws IOException {
        Path file = Files.createTempFile("args", ".txt");
        try {
            Files.write(file, List.of("-groups fast", "-goups"));
            assertUnknownOption(strict(new Args()), "-goups", "@" + file);

            Files.write(file, List.of("-groups fast", "--", "-goups"));
            assertThat(parse("@" + file, "-x").files).containsExactly("-goups", "-x");
        } finally {
            Files.delete(file);
        }
    }
}
