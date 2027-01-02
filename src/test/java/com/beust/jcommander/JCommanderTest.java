/**
 * Copyright (C) 2010 the original author or authors.
 * See the notice.md file distributed with this work for additional
 * information regarding copyright ownership.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.beust.jcommander;

import com.beust.jcommander.args.*;
import com.beust.jcommander.args.ArgsEnum.ChoiceType;
import com.beust.jcommander.command.CommandAdd;
import com.beust.jcommander.command.CommandCommit;
import com.beust.jcommander.command.CommandMain;
import com.beust.jcommander.converters.EnumConverter;
import com.beust.jcommander.converters.FileConverter;
import com.beust.jcommander.converters.PathConverter;
import com.beust.jcommander.internal.Lists;
import com.beust.jcommander.internal.Maps;

import static org.assertj.core.api.Assertions.*;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.*;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.nio.ByteOrder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.OffsetTime;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.ResourceBundle;

@Test
public class JCommanderTest {

    public void simpleArgs() throws ParseException {
        Args1 args = new Args1();
        String[] argv = {"-debug", "-log", "2", "-float", "1.2", "-double", "1.3", "-bigdecimal", "1.4",
                "-date", "2011-10-26", "-groups", "unit", "a", "b", "c"};
        JCommander.newBuilder().addObject(args).build().parse(argv);

        assertThat(args.debug).isTrue();
        assertThat(args.verbose.intValue()).isEqualTo(2);
        assertThat(args.groups).isEqualTo("unit");
        assertThat(args.parameters).isEqualTo(List.of("a", "b", "c"));
        assertThat(args.floa).isCloseTo(1.2f, offset(0.1f));
        assertThat(args.doub).isCloseTo(1.3, offset(0.1));
        assertThat(args.bigd).isEqualTo(new BigDecimal("1.4"));
        assertThat(args.date).isEqualTo(new SimpleDateFormat("yyyy-MM-dd").parse("2011-10-26"));
    }

    @DataProvider
    public Object[][] alternateNamesListArgs() {
        return new Object[][]{
                new String[][]{new String[]{"--servers", "1", "-s", "2", "--servers", "3"}},
                new String[][]{new String[]{"-s", "1", "-s", "2", "--servers", "3"}},
                new String[][]{new String[]{"--servers", "1", "--servers", "2", "-s", "3"}},
                new String[][]{new String[]{"-s", "1", "--servers", "2", "-s", "3"}},
                new String[][]{new String[]{"-s", "1", "-s", "2", "--servers", "3"}},
        };
    }

    /**
     * Confirm that List<?> parameters with alternate names return the correct
     * List regardless of how the arguments are specified
     */

    @Test(dataProvider = "alternateNamesListArgs")
    public void testAlternateNamesForListParameters(String[] argv) {
        AlternateNamesForListArgs args = new AlternateNamesForListArgs();

        JCommander.newBuilder().addObject(args).build().parse(argv);

        assertThat(args.serverNames).containsExactly(argv[1], argv[3], argv[5]);
    }


    /**
     * Make sure that if there are args with multiple names (e.g. "-log" and "-verbose"),
     * the usage will only display it once.
     */
    public void repeatedArgs() {
        Args1 args = new Args1();
        String[] argv = {"-log", "2"};
        JCommander jc = JCommander.newBuilder().addObject(args).build();
        jc.parse(argv);
        assertThat(jc.getParameters()).hasSize(8);
    }

    /**
     * Not specifying a required option should throw an exception.
     */
    @Test(expectedExceptions = ParameterException.class)
    public void requiredFields1Fail() {
        Args1 args = new Args1();
        String[] argv = {"-debug"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    /**
     * Required options with multiple names should work with all names.
     */
    private void multipleNames(String option) {
        Args1 args = new Args1();
        String[] argv = {option, "2"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.verbose.intValue()).isEqualTo(2);
    }

    public void multipleNames1() {
        multipleNames("-log");
    }

    public void multipleNames2() {
        multipleNames("-verbose");
    }

    private void i18n1(String bundleName, Locale locale, String expectedString) {
        ResourceBundle bundle = locale != null ? ResourceBundle.getBundle(bundleName, locale)
                : null;

        ArgsI18N1 i18n = new ArgsI18N1();
        String[] argv = {"-host", "localhost"};
        JCommander jc = new JCommander(i18n, bundle, argv);

        ParameterDescription pd = jc.getParameters().getFirst();
        assertThat(pd.getDescription()).isEqualTo(expectedString);
    }

    public void i18nNoLocale() {
        i18n1("MessageBundle", null, "Host");
    }

    public void i18nUsLocale() {
        i18n1("MessageBundle", Locale.of("en", "US"), "Host");
    }

    public void i18nFrLocale() {
        i18n1("MessageBundle", Locale.of("fr", "FR"), "Hôte");
    }

    private void i18n2(Object args) {
        String[] argv = {"-host", "localhost"};
        LocaleTestHelper.withDefaultLocale(Locale.of("fr", "FR"), () -> {
            JCommander jc = JCommander.newBuilder().addObject(args).build();
            jc.parse(argv);
            ParameterDescription pd = jc.getParameters().getFirst();
            assertThat(pd.getDescription()).isEqualTo("Hôte");
        });
    }

    public void i18nWithResourceAnnotation() {
        i18n2(new ArgsI18N2());
    }

    public void i18nWithResourceAnnotationNew() {
        i18n2(new ArgsI18N2New());
    }

    public void multiObjects() {
        ArgsMaster m = new ArgsMaster();
        ArgsSlave s = new ArgsSlave();
        String[] argv = {"-master", "master", "-slave", "slave"};
        JCommander.newBuilder().addObject(m).addObject(s).build().parse(argv);

        assertThat(m.master).isEqualTo("master");
        assertThat(s.slave).isEqualTo("slave");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void multiObjectsWithDuplicatesFail() {
        ArgsMaster m = new ArgsMaster();
        ArgsSlave s = new ArgsSlaveBogus();
        String[] argv = {"-master", "master", "-slave", "slave"};

        JCommander.newBuilder().addObject(m).addObject(s).build().parse(argv);
    }

    public void arityString() {
        ArgsArityString args = new ArgsArityString();
        String[] argv = {"-pairs", "pair0", "pair1", "rest"};
        JCommander.newBuilder().addObject(args).build().parse(argv);


        assertThat(args.pairs).containsExactly("pair0", "pair1");
        assertThat(args.rest).containsExactly("rest");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void arity2Fail() {
        ArgsArityString args = new ArgsArityString();
        String[] argv = {"-pairs", "pair0"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void multipleUnparsedFail() {
        ArgsMultipleUnparsed args = new ArgsMultipleUnparsed();
        String[] argv = {};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    public void privateArgs() {
        ArgsPrivate args = new ArgsPrivate();
        JCommander.newBuilder().addObject(args).build().parse("-verbose", "3");
        assertThat(args.getVerbose().intValue()).isEqualTo(3);
    }

    @Test(
            expectedExceptions = ParameterException.class,
            expectedExceptionsMessageRegExp = "Cannot use final field .*#_foo as a parameter;"
                    + " compile-time constant inlining may hide new values written to it.")
    public void finalArgs() {
        Object args = new Object() {
            @Parameter(names = "-foo")
            final int _foo = 0;
        };
        new JCommander(args).usage();
    }

    public void converterArgs() {
        ArgsConverter args = new ArgsConverter();
        String fileName = "a";
        JCommander.newBuilder().addObject(args).build().parse(
                "-file", "/tmp/" + fileName,
                "-path", "/tmp/" + fileName,
                "-listStrings", "Tuesday,Thursday",
                "-listInts", "-1,8",
                "-listBigDecimals", "-11.52,100.12",
                "-listBigDecimalsWildcardUpper", "-11.52,100.12",
                "-listBigDecimalsWildcardLower", "-11.52,100.12");
        assertThat(args.file.getName()).isEqualTo(fileName);
        assertThat(args.path.getFileName().toString()).isEqualTo(fileName);
        assertThat(args.listStrings).containsExactly("Tuesday", "Thursday");
        assertThat(args.listInts).containsExactly(-1, 8);
        assertThat(args.listBigDecimals).isEqualTo(List.of(new BigDecimal("-11.52"), new BigDecimal("100.12")));
        assertThat(args.listBigDecimalsWildcardUpper).isEqualTo(List.of(new BigDecimal("-11.52"), new BigDecimal("100.12")));
        assertThat(args.listBigDecimalsWildcardLower).isEqualTo(List.of(new BigDecimal("-11.52"), new BigDecimal("100.12")));
    }

    @Test(expectedExceptions = ParameterException.class)
    public void pathConverterErr() {
        ArgsConverter args = new ArgsConverter();
        // even the most permissive filesystems do not allow file names containing null character
        JCommander.newBuilder().addObject(args).build().parse("-path", "an\u0000invalid_path ");
    }

    public void hiddenConverter() {
        class Args {
            @Parameter(names = "--path", converter = HiddenConverter.class)
            public String path;
        }

        JCommander.newBuilder().addObject(new Args()).build().parse("--path", "/tmp/a");
    }

    public void hiddenArgs() {
        JCommander.newBuilder().addObject(new HiddenArgs()).build().parse("--input", "/tmp/a", "--output", "/tmp/b");
    }

    public void hiddenSplitter() {
        class Args {
            @Parameter(names = "--extensions", splitter = HiddenParameterSplitter.class)
            public List<String> extensions;
        }
        if (HiddenParameterSplitter.class.getConstructors().length == 0) {
            return; // Compiler has optimised away the private constructor
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("--extensions", ".txt;.md");
        assertThat(args.extensions).isEqualTo(List.of(".txt", ".md"));
    }

    @Test
    public void booleanNoDefault() {
        class Args {
            @Parameter(names = {"--f"}, description = "Just a simple flag")
            private Boolean f;
        }
        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .build().parse("--f");
        assertThat(args.f).isTrue();
    }


    @Test
    public void invertedBoolean() {
        class Args {
            @Parameter(names = {"--f"})
            private boolean f = true;
        }
        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"--f"})
                .build();
        assertThat(args.f).isFalse();
    }

    private void argsBoolean1(String[] argv, Boolean expected) {
        ArgsBooleanArity args = new ArgsBooleanArity();
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.debug).isEqualTo(expected);
    }

    private void argsBoolean0(String[] argv, Boolean expected) {
        ArgsBooleanArity0 args = new ArgsBooleanArity0();
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.debug).isEqualTo(expected);
    }

    public void booleanArity1() {
        argsBoolean1(new String[]{}, Boolean.FALSE);
        argsBoolean1(new String[]{"-debug", "true"}, Boolean.TRUE);
    }

    public void booleanArity0() {
        argsBoolean0(new String[]{}, Boolean.FALSE);
        argsBoolean0(new String[]{"-debug"}, Boolean.TRUE);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void badParameterShouldThrowParameter1Exception() {
        Args1 args = new Args1();
        String[] argv = {"-log", "foo"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void badParameterShouldThrowParameter2Exception() {
        Args1 args = new Args1();
        String[] argv = {"-long", "foo"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    public void listParameters() {
        Args2 args = new Args2();
        String[] argv = {"-log", "2", "-groups", "unit", "a", "b", "c", "-host", "host2"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.verbose.intValue()).isEqualTo(2);
        assertThat(args.groups).isEqualTo("unit");
        assertThat(args.hosts).isEqualTo(List.of("host2"));
        assertThat(args.parameters).isEqualTo(List.of("a", "b", "c"));
    }

    public void separatorEqual() {
        SeparatorEqual args = new SeparatorEqual();
        String[] argv = {"-log=3", "--longoption=10"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.log.intValue()).isEqualTo(3);
        assertThat(args.longOption.intValue()).isEqualTo(10);
    }

    public void separatorColon() {
        SeparatorColon args = new SeparatorColon();
        String[] argv = {"-verbose:true"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.verbose).isTrue();
    }

    public void separatorBoth() {
        SeparatorColon s = new SeparatorColon();
        SeparatorEqual s2 = new SeparatorEqual();
        String[] argv = {"-verbose:true", "-log=3"};
        JCommander.newBuilder().addObject(s).addObject(s2).build().parse(argv);
        assertThat(s.verbose).isTrue();
        assertThat(s2.log.intValue()).isEqualTo(3);
    }

    public void separatorMixed1() {
        SeparatorMixed args = new SeparatorMixed();
        String[] argv = {"-long:1", "-level=42"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.l.longValue()).isEqualTo(1l);
        assertThat(args.level.intValue()).isEqualTo(42);
    }

    public void slashParameters() {
        SlashSeparator args = new SlashSeparator();
        String[] argv = {"/verbose", "/file", "/tmp/a"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.verbose).isTrue();
        assertThat(args.file).isEqualTo("/tmp/a");
    }

    public void inheritance() {
        ArgsInherited args = new ArgsInherited();
        String[] argv = {"-log", "3", "-child", "2"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.child.intValue()).isEqualTo(2);
        assertThat(args.log.intValue()).isEqualTo(3);
    }

    public void negativeNumber() {
        Args1 args = new Args1();
        String[] argv = {"-verbose", "-3"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
        assertThat(args.verbose.intValue()).isEqualTo(-3);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void requiredMainParameters() {
        ArgsRequired args = new ArgsRequired();
        String[] argv = {};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    private void verifyCommandOrdering(String[] commandNames, Object[] commands) {
        CommandMain cm = new CommandMain();
        JCommander jc = new JCommander(cm);

        for (int i = 0; i < commands.length; i++) {
            jc.addCommand(commandNames[i], commands[i]);
        }

        assertThat(jc.getCommands().keySet()).containsExactly(commandNames);
    }

    public void commandsShouldBeShownInOrderOfInsertion() {
        verifyCommandOrdering(new String[]{"add", "commit"},
                new Object[]{new CommandAdd(), new CommandCommit()});
        verifyCommandOrdering(new String[]{"commit", "add"},
                new Object[]{new CommandCommit(), new CommandAdd()});
    }

    @DataProvider
    public static Object[][] f() {
        return new Integer[][]{
                new Integer[]{3, 5, 1},
                new Integer[]{3, 8, 1},
                new Integer[]{3, 12, 2},
                new Integer[]{8, 12, 2},
                new Integer[]{9, 10, 1},
        };
    }

    @Test(expectedExceptions = ParameterException.class)
    public void arity1Fail() {
        final Arity1 arguments = new Arity1();
        final JCommander jCommander = new JCommander(arguments);
        final String[] commands = {
                "-inspect"
        };
        jCommander.parse(commands);
    }

    public void arity1Success1() {
        final Arity1 arguments = new Arity1();
        final JCommander jCommander = new JCommander(arguments);
        final String[] commands = {
                "-inspect", "true"
        };
        jCommander.parse(commands);
        assertThat(arguments.inspect).isTrue();
    }

    public void arity1Success2() {
        final Arity1 arguments = new Arity1();
        final JCommander jCommander = new JCommander(arguments);
        final String[] commands = {
                "-inspect", "false"
        };
        jCommander.parse(commands);
        assertThat(arguments.inspect).isFalse();
    }

    @Parameters(commandDescription = "Help for the given commands.")
    public static class Help {
        public static final String NAME = "help";

        @Parameter(description = "List of commands.")
        public List<String> commands = new ArrayList<>();
    }

    @Test(expectedExceptions = ParameterException.class,
            description = "Verify that the main parameter's type is checked to be a List")
    public void wrongMainTypeShouldThrow() {
        JCommander jc = new JCommander(new ArgsRequiredWrongMain());
        jc.parse("f1", "f2");
    }

    @Test
    public void getParametersShouldNotNpe() {
        JCommander jc = new JCommander(new Args1());
        List<ParameterDescription> parameters = jc.getParameters();
    }

    public void validationShouldWork1() {
        ArgsValidate1 a = new ArgsValidate1();
        JCommander jc = new JCommander(a);
        jc.parse("-age", "2");
        assertThat(a.age).isEqualTo(Integer.valueOf(2));
    }

    @Test(expectedExceptions = ParameterException.class)
    public void validationShouldWorkWithDefaultValues() {
        ArgsValidate2 a = new ArgsValidate2();
        new JCommander(a).usage();
    }

    @Test
    public void multipleValidators() {
        for (int i = 1; i < 100; i += 2) {
            ArgsMultiValidate a = new ArgsMultiValidate();
            JCommander jc = new JCommander(a);
            jc.parse("-age", String.valueOf(i));
        }
    }

    @Test(expectedExceptions = ParameterException.class)
    public void multipleValidatorsFails1() {
        ArgsMultiValidate a = new ArgsMultiValidate();
        JCommander jc = new JCommander(a);
        jc.parse("-age", "131");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void multipleValidatorsFails2() {
        ArgsMultiValidate a = new ArgsMultiValidate();
        JCommander jc = new JCommander(a);
        jc.parse("-age", "0");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void validationShouldWork2() {
        ArgsValidate1 a = new ArgsValidate1();
        JCommander jc = new JCommander(a);
        jc.parse("-age", "-2 ");
    }

    @Test
    public void validationShouldReceiveRightParameterName() {
        ArgMultiNameValidator validator = new ArgMultiNameValidator();
        JCommander jc = new JCommander(validator);
        String paramName = "-name2";
        jc.parse(paramName, "param1");
        assertThat(ArgMultiNameValidator.MultiNameValidator.parsedName).isEqualTo(paramName);
    }

    @Test
    public void atFileCanContainNameAndValueInSameLine() throws IOException {
        File f = File.createTempFile("JCommander", null);
        f.deleteOnExit();
        FileWriter fw = new FileWriter(f);
        fw.write("-verbose 2\n");
        fw.write("-groups g\n");
        fw.close();
        Args1 args1 = new Args1();
        JCommander.newBuilder().addObject(args1).build().parse("@" + f.getAbsolutePath());
        assertThat(args1.verbose.intValue()).isEqualTo(2);
        assertThat(args1.groups).isEqualTo("g");
    }

    @Test
    public void atFileCanContainValuesWithBlanks() throws IOException {
        final var f = Files.createTempFile("JCommander", null);
        f.toFile().deleteOnExit();
        Files.write(f, List.of("-groups a group name with blanks", "-verbose 0"));
        final var args1 = new Args1();
        JCommander.newBuilder().addObject(args1).build().parse("@" + f.toAbsolutePath());
        assertThat(args1.groups).isEqualTo("a group name with blanks");
    }

    @Test
    public void atFileIgnoresWhitespaceAroundLines() throws IOException {
        Path file = Files.createTempFile("JCommander", null);
        try {
            Files.write(file, List.of("  -verbose 2", "-debug ", "\t", "-groups g "));
            Args1 args1 = new Args1();
            JCommander.newBuilder().addObject(args1).build().parse("@" + file.toAbsolutePath());
            assertThat(args1.verbose.intValue()).isEqualTo(2);
            assertThat(args1.debug).isTrue();
            assertThat(args1.groups).isEqualTo("g");
            assertThat(args1.parameters).isEmpty();
        } finally {
            Files.deleteIfExists(file);
        }
    }

    @Test
    public void atFileSupportsCompactOptions() throws IOException {
        @Parameters(separators = "=")
        class FileArgs {
            @DynamicParameter(names = "-D")
            Map<String, String> definitions = new HashMap<>();

            @Parameter(names = "--label")
            String label;
        }
        Path file = Files.createTempFile("JCommander", null);
        try {
            Files.write(file, List.of("-Dtheme=dark", "--label=nightly"));
            FileArgs options = new FileArgs();
            JCommander.newBuilder().addObject(options).build().parse("@" + file.toAbsolutePath());
            assertThat(options.definitions).isEqualTo(Map.of("theme", "dark"));
            assertThat(options.label).isEqualTo("nightly");
        } finally {
            Files.deleteIfExists(file);
        }
    }

    public void atFileCanContainEmptyLines() throws IOException {
        File f = File.createTempFile("JCommander", null);
        f.deleteOnExit();
        FileWriter fw = new FileWriter(f);
        fw.write("-log\n");
        fw.write("\n");
        fw.write("2\n");
        fw.close();
        JCommander.newBuilder().addObject(new Args1()).build().parse("@" + f.getAbsolutePath());
    }

    public void atFileWithInNonDefaultCharset() throws IOException {
        final Charset utf32 = Charset.forName("UTF-32");
        final File f = File.createTempFile("JCommander", null);
        f.deleteOnExit();
        try (OutputStreamWriter fw = new OutputStreamWriter(new FileOutputStream(f), utf32)) {
            fw.write("-log\n");
            fw.write("2\n");
            fw.write("-groups\n");
            fw.write("\u9731\n");
        }
        final Args1 args1 = new Args1();
        final JCommander jc = new JCommander(args1);
        try {
            jc.parse("@__this_file_does_not_exists_then_we_should_get_some_exception_telling_us_so");
            throw new IllegalStateException("Expected exception to be thrown");
        } catch (ParameterException expected) {
          if (!expected.getMessage().startsWith("Could not read file")) {
            fail("Invalid exception message", expected);
          }
        }
        jc.setAtFileCharset(utf32);
        jc.parse("@" + f.getAbsolutePath());
        assertThat(args1.groups).isEqualTo("\u9731");
    }

    public void handleEqualSigns() {
        ArgsEquals a = new ArgsEquals();
        JCommander jc = new JCommander(a);
        jc.parse("-args=a=b,b=c");
        assertThat(a.args).isEqualTo("a=b,b=c");
    }

    @SuppressWarnings("serial")
    public void handleSets() {
        ArgsWithSet args = new ArgsWithSet();
        JCommander.newBuilder().addObject(args).build().parse("-s", "3,1,2");
        assertThat(args.set).isEqualTo(Set.of(1, 2, 3));
    }

    public void handleSortedSetWithoutConverter() {
        class Args {
            @Parameter(names = "-s")
            public SortedSet<Integer> set;
        }
        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("-s", "3,1,2");
        assertThat(args.set).isEqualTo(Set.of(1, 2, 3));
    }

    public void handleRepeatedLinkedHashSetOption() {
        class Args {
            @Parameter(names = "-s")
            public LinkedHashSet<Integer> set;
        }
        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("-s", "3", "-s", "1,2");
        assertThat(args.set).containsExactly(3, 1, 2);
    }

    private static final List<String> V = List.of("a", "b", "c", "d");

    @DataProvider
    public Object[][] variable() {
        return new Object[][]{
                //new Object[]{0, V.subList(0, 0), V},
                new Object[]{1, V.subList(0, 1), V.subList(1, 4)},
                new Object[]{2, V.subList(0, 2), V.subList(2, 4)},
                new Object[]{3, V.subList(0, 3), V.subList(3, 4)},
                new Object[]{4, V.subList(0, 4), V.subList(4, 4)},
        };
    }

    @Test(dataProvider = "variable")
    public void variableArity(int count, List<String> var, List<String> main) {
        VariableArity va = new VariableArity(count);
        new JCommander(va).parse("-variable", "a", "b", "c", "d");
        assertThat(va.var).isEqualTo(var);
        assertThat(va.main).isEqualTo(main);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void variableArityZeroNonBoolean() {
        VariableArity va = new VariableArity(0);
        new JCommander(va).parse("-variable", "a", "b", "c", "d");
    }

    enum Color {
        RED, BLUE
    }

    @Test
    public void enumConverter(){


        class ColorEnumConverter extends EnumConverter<Color> {
            /**
             * Constructs a new converter.
             *
             * @param optionName the option name for error reporting
             * @param clazz      the enum class
             */
            public ColorEnumConverter(String optionName, Class<Color> clazz) {
                super(optionName, clazz);
            }

            @Override
            public Color convert(String value) {
                return Color.valueOf(value);
            }
        }

        class Arg {
            @Parameter(names = "-colors", converter = ColorEnumConverter.class)
            List<Color> colors;
        }

        Arg command = new Arg();
        JCommander jc = JCommander.newBuilder().addObject(command).build();
        jc.parse("-colors", "RED");
        assertThat(command.colors).hasSize(1);
    }

    private static final class AliasedColorConverter implements IStringConverter<Color> {
        @Override
        public Color convert(String value) {
            if ("azure".equals(value)) return Color.BLUE;
            if ("reserved".equals(value)) throw new ParameterException("Reserved color");
            return Color.valueOf(value);
        }
    }

    private static final class ColorListArgs {
        @Parameter(names = "--colors", converter = AliasedColorConverter.class)
        List<Color> colors;
    }

    @Test
    public void enumListAcceptsConverterAliases() {
        ColorListArgs args = new ColorListArgs();
        JCommander.newBuilder().addObject(args).build().parse("--colors", "azure,RED");
        assertThat(args.colors).containsExactly(Color.BLUE, Color.RED);
    }

    @Test
    public void enumListReportsTheInvalidItemAndKeepsTheCause() {
        JCommander jc = JCommander.newBuilder().addObject(new ColorListArgs()).build();
        ParameterException error = catchThrowableOfType(ParameterException.class,
                () -> jc.parse("--colors", "azure,unknown"));
        assertThat(error).hasMessageContaining("--colors").hasMessageContaining("unknown")
                .hasMessageNotContaining("azure").hasCauseInstanceOf(IllegalArgumentException.class);
        assertThat(error.getJCommander()).isSameAs(jc);
    }

    @Test
    public void enumListPreservesConverterParameterException() {
        JCommander jc = JCommander.newBuilder().addObject(new ColorListArgs()).build();
        assertThatThrownBy(() -> jc.parse("--colors", "reserved"))
                .isInstanceOf(ParameterException.class).hasMessage("Reserved color").hasNoCause();
    }

    public void enumArgs() {
        ArgsEnum args = new ArgsEnum();
        String[] argv = {"-choice", "ONE", "-choices", "ONE", "Two"};

        JCommander jc = JCommander.newBuilder().addObject(args).build();
        jc.parse(argv);

        assertThat(args.choice).isEqualTo(ArgsEnum.ChoiceType.ONE);

        List<ChoiceType> expected = List.of(ChoiceType.ONE, ChoiceType.Two);
        assertThat(args.choices).isEqualTo(expected);

        for (ParameterDescription param : jc.getParameters()) {
            // order can vary depending on JDK version
            if (param.getLongestName().equals("-choice")) {
                assertThat(param.getDescription()).isEqualTo("Options: " + EnumSet.allOf((Class<? extends Enum>) ArgsEnum.ChoiceType.class));
                return;
            }
        }
        fail("Could not find -choice parameter.");
    }

    public void enumArgs2() {
        // issue #266
        ArgsEnum args = new ArgsEnum();
        JCommander.newBuilder().addObject(args).build().parse("-choices", "ONE,Two");
        assertThat(args.choices).isEqualTo(List.of(ChoiceType.ONE, ChoiceType.Two));
    }

    public void enumArgsCaseInsensitive() {
        ArgsEnum args = new ArgsEnum();
        String[] argv = {"-choice", "one"};
        JCommander.newBuilder().addObject(args).build().parse(argv);

        assertThat(args.choice).isEqualTo(ArgsEnum.ChoiceType.ONE);
    }

    @Test(expectedExceptions = ParameterException.class)
    public void enumArgsFail() {
        ArgsEnum args = new ArgsEnum();
        String[] argv = {"-choice", "A"};
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }

    @Test
    public void testDefaultListConverterForString() {
        ArgsList al = new ArgsList();
        JCommander j = new JCommander(al);
        j.parse("-groups", "a,b");
        assertThat(al.groups).containsExactly("a", "b");
    }

    @Test
    public void testDefaultListConverterForStandardType() {
        ArgsList al = new ArgsList();
        JCommander j = new JCommander(al);
        j.parse("-ints", "41,42");
        assertThat(al.ints).containsExactly(41, 42);
    }

    @Test
    public void testDefaultListConverterWithCustomConverterAndSplitter() {
        ArgsList al = new ArgsList();
        JCommander j = new JCommander(al);
        j.parse("-hp", "localhost:1000;example.com:1001");
        assertThat(al.hostPorts.getFirst().host).isEqualTo("localhost");
        assertThat(al.hostPorts.getFirst().port.intValue()).isEqualTo(1000);
        assertThat(al.hostPorts.get(1).host).isEqualTo("example.com");
        assertThat(al.hostPorts.get(1).port.intValue()).isEqualTo(1001);
    }

    @Test
    public void testDefaultListConverterWithCustomConverterAndDefaultSplitter() {
        ArgsList al = new ArgsList();
        JCommander j = new JCommander(al);
        j.parse("-hp2", "localhost:1000,example.com:1001");
        assertThat(al.hp2.get(1).host).isEqualTo("example.com");
        assertThat(al.hp2.get(1).port.intValue()).isEqualTo(1001);
    }

    @Test
    public void testCustomListConverter() {
        ArgsList al = new ArgsList();
        JCommander j = new JCommander(al);
        j.parse("-uppercase", "ab,cd");
        assertThat(al.uppercase).containsExactly("AB", "CD");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void shouldThrowIfUnknownOption() {
        class A {
            @Parameter(names = "-long")
            public long l;
        }
        A a = new A();
        new JCommander(a).parse("-lon", "32");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void mainParameterShouldBeValidate() {
        class V implements IParameterValidator {

            @Override
            public void validate(String name, String value) throws ParameterException {
                assertThat(value).isEqualTo("a");
            }
        }

        class A {
            @Parameter(validateWith = V.class)
            public List<String> m;
        }

        A a = new A();
        new JCommander(a).parse("b");
    }

    static class PathValidator implements IParameterValidator {
        @Override
        public void validate(String name, String value) throws ParameterException {
            if (value.contains("\0"))
                throw new ParameterException("this message comes from the validator (not from the converter)");
        }
    }

    @Test(expectedExceptions = ParameterException.class, expectedExceptionsMessageRegExp = "this message comes from the validator \\(not from the converter\\)")
    public void mainParameterShouldBeValidatedBEFOREConversion() throws Throwable {
        class A {
            @Parameter(validateWith = PathValidator.class, converter = PathConverter.class)
            public Path path;
        }

        A a = new A();
        new JCommander(a).parse("invalid\0/path");
    }

    @Parameters(commandNames = {"--configure"})
    public static class ConfigureArgs {
    }

    public static class BaseArgs {
        @Parameter(names = {"-h", "--help"}, description = "Show this help screen")
        private boolean help = false;

        @Parameter(names = {"--version", "-version"}, description = "Show the program version")
        private boolean version;
    }

    public void commandsWithSamePrefixAsOptionsShouldWork() {
        BaseArgs a = new BaseArgs();
        ConfigureArgs conf = new ConfigureArgs();
        JCommander jc = new JCommander(a);
        jc.addCommand(conf);
        jc.parse("--configure");
    }

    public void dynamicParameters() {
        class Command {
            @DynamicParameter(names = {"-P"}, description = "Additional command parameters")
            private Map<String, String> params = Maps.newHashMap();
        }
        JCommander commander = new JCommander();
        Command c = new Command();
        commander.addCommand("command", c);
        commander.parse("command", "-Pparam='name=value'");
        assertThat(c.params).containsEntry("param", "'name=value'");
    }

    public void exeParser() {
        class Params {
            @Parameter(names = "-i")
            private String inputFile;
        }

        String argv[] = {"-i", ""};
        Params args = new Params();
        JCommander.newBuilder().addObject(args).build().parse(argv);

    }

    public void multiVariableArityList() {
        class Params {
            @Parameter(names = "-paramA", description = "ParamA", variableArity = true)
            private List<String> paramA = Lists.newArrayList();

            @Parameter(names = "-paramB", description = "ParamB", variableArity = true)
            private List<String> paramB = Lists.newArrayList();
        }

        {
            String argv[] = {"-paramA", "a1", "a2", "-paramB", "b1", "b2", "b3"};
            Params args = new Params();
            JCommander.newBuilder().addObject(args).build().parse(argv);
            assertThat(args.paramA).isEqualTo(List.of("a1", "a2"));
            assertThat(args.paramB).isEqualTo(List.of("b1", "b2", "b3"));
        }

        {
            String argv[] = {"-paramA", "a1", "a2", "-paramB", "b1", "-paramA", "a3"};
            Params args = new Params();
            JCommander.newBuilder().addObject(args).build().parse(argv);
            assertThat(args.paramA).isEqualTo(List.of("a1", "a2", "a3"));
            assertThat(args.paramB).isEqualTo(List.of("b1"));
        }
    }

    @Test(enabled = false,
            description = "Need to double check that the command description is i18n'ed in the usage")
    public void commandKey() {
        @Parameters(resourceBundle = "MessageBundle", commandDescriptionKey = "command")
        class Args {
            @Parameter(names = "-myoption", descriptionKey = "myoption")
            private boolean option;
        }
        JCommander j = new JCommander();
        Args a = new Args();
        j.addCommand("comm", a);
        j.usage();
    }

    @Test(expectedExceptions = ParameterException.class,
            expectedExceptionsMessageRegExp = "Was passed main parameter '' but no main parameter was defined.*")
    public void tmp() {
        class A {
            @Parameter(names = "-b")
            public String b;
        }
        new JCommander(new A()).parse("");
    }

    @Test(expectedExceptions = ParameterException.class, expectedExceptionsMessageRegExp = "\"--b\": couldn't convert \"ThisIsATest\" to an integer")
    public void multipleParameterNames() {
        class MultipleParameterNames {
            @Parameter(names = {"-b", "--b"})
            public Integer b;
        }
        new JCommander(new MultipleParameterNames()).parse("--b", "ThisIsATest");
    }

    public void unknownOptionWithDifferentPrefix() {
        @Parameters
        class SlashSeparator {

            @Parameter(names = "/verbose")
            public boolean verbose = false;

            @Parameter(names = "/file")
            public String file;
        }
        SlashSeparator ss = new SlashSeparator();
        try {
            new JCommander(ss).parse("/notAParam");
        } catch (ParameterException ex) {
            assertThat(ex).hasMessageContaining("in your arg class");
        }
    }

    public void equalSeparator() {
        @Parameters(separators = "=", commandDescription = "My command")
        class MyClass {

            @Parameter(names = {"-p", "--param"}, required = true, description = "param desc...")
            private String param;
        }
        MyClass c = new MyClass();
        String expected = "\"hello\"world";
        new JCommander(c).parse("--param=" + expected);
        assertThat(c.param).isEqualTo(expected);
    }

    public void simpleArgsSetter() throws ParseException {
        Args1Setter args = new Args1Setter();
        String[] argv = {"-debug", "-log", "2", "-float", "1.2", "-double", "1.3", "-bigdecimal", "1.4",
                "-date", "2011-10-26", "-groups", "unit", "a", "b", "c"};
        JCommander.newBuilder().addObject(args).build().parse(argv);

        assertThat(args.debug).isTrue();
        assertThat(args.verbose.intValue()).isEqualTo(2);
        assertThat(args.groups).isEqualTo("unit");
        assertThat(args.parameters).isEqualTo(List.of("a", "b", "c"));
        assertThat(args.floa).isCloseTo(1.2f, offset(0.1f));
        assertThat(args.doub).isCloseTo(1.3, offset(0.1));
        assertThat(args.bigd).isEqualTo(new BigDecimal("1.4"));
        assertThat(args.date).isEqualTo(new SimpleDateFormat("yyyy-MM-dd").parse("2011-10-26"));
    }

    public void verifyHelp() {
        class Arg {
            @Parameter(names = "--help", help = true)
            public boolean help = false;

            @Parameter(names = "file", required = true)
            public String file;
        }
        Arg args = new Arg();
        String[] argv = {"--help"};
        JCommander.newBuilder().addObject(args).build().parse(argv);

        assertThat(args.help).isTrue();
    }

    public void helpTest() {
        class Arg {
            @Parameter(names = {"?", "-help", "--help"}, description = "Shows help", help = true)
            private boolean help = false;
        }
        Arg arg = new Arg();
        JCommander jc = new JCommander(arg);
        jc.parse("-help");
    }

    @Test(enabled = false, description = "Should only be enable once multiple parameters are allowed")
    public void duplicateParameterNames() {
        class ArgBase {
            @Parameter(names = {"-host"})
            protected String host;
        }

        class Arg1 extends ArgBase {
        }
        Arg1 arg1 = new Arg1();

        class Arg2 extends ArgBase {
        }
        Arg2 arg2 = new Arg2();

        JCommander jc = new JCommander(new Object[]{arg1, arg2});
        jc.parse("-host", "foo");
        assertThat(arg1.host).isEqualTo("foo");
        assertThat(arg2.host).isEqualTo("foo");
    }

    @Test(enabled = true, description = "Disable top-level @/ampersand file expansion")
    public void disabledAtSignExpansionTest() {
        class Params {
            @Parameter(names = {"-username"})
            protected String username;
        }

        Params params = new Params();

        JCommander jc = new JCommander(params);
        jc.setExpandAtSign(false);
        jc.parse("-username", "@tzellman");
        assertThat(params.username).isEqualTo("@tzellman");
    }

    @Test
    public void enabledAtSignExpansionTest() throws IOException {
        final var configFile = Files.createTempFile(null, null);
        Files.writeString(configFile, "-fromFile");
        try {
            class Params {
                @Parameter(names = {"-username"})
                protected String username;

                @Parameter(names = "-fromFile")
                protected boolean fromFile;

                @Parameter(names = "-pastAt")
                protected String pastAt;
            }

            Params params = new Params();

            JCommander jc = new JCommander(params);
            jc.parse("-username", "@tzellman", "@" + configFile, "-pastAt", "moreValues");
            assertThat(params.username).isEqualTo("@tzellman");
            assertThat(params.fromFile).isTrue();
            assertThat(params.pastAt).isEqualTo("moreValues");
        } finally {
            Files.deleteIfExists(configFile);
        }
    }

    public void parameterWithOneDoubleQuote() {
        @Parameters(separators = "=")
        class Arg {
            @Parameter(names = {"-p", "--param"})
            private String param;
        }
        JCommander jc = new JCommander(new MyClass());
        jc.parse("-p=\"");
    }

    @Test
    public void emptyStringShouldBeConsideredAsParameter() {
        class Arg {
            @Parameter(description = "parameters")
            List<String> params;
        }

        Arg a = new Arg();
        String[] args = {""};

        new JCommander(a).parse(args);
        assertThat(a.params).hasSize(1);
//    Assert.assertEquals();
    }

    @Test
    public void doubleQuotedStringShouldBeConsideredAsParameter() {
        class Arg {
            @Parameter(description = "parameters")
            List<String> params;
        }

        Arg a = new Arg();
        String[] args = {"\"\""};

        new JCommander(a).parse(args);
        assertThat(a.params).hasSize(1);
//    Assert.assertEquals();
    }

    public void spaces() {
        class Arg {
            @Parameter(names = "-rule", description = "rule")
            private List<String> rules = new ArrayList<>();
        }
        Arg args = new Arg();
        JCommander.newBuilder().addObject(args).build().parse("-rule", "some test");
        assertThat(args.rules).isEqualTo(List.of("some test"));
    }

    static class V2 implements IParameterValidator2 {
        static final List<String> names = Lists.newArrayList();
        static boolean validateCalled = false;

        @Override
        public void validate(String name, String value) throws ParameterException {
            validateCalled = true;
        }

        @Override
        public void validate(String name, String value, ParameterDescription pd)
                throws ParameterException {
            names.addAll(List.of(pd.getParameter().names()));
        }
    }

    public void validator2() {
        class Arg {
            @Parameter(names = {"-h", "--host"}, validateWith = V2.class)
            String host;
        }
        Arg args = new Arg();
        V2.names.clear();
        V2.validateCalled = false;
        JCommander jc = JCommander.newBuilder().addObject(args).build();
        jc.parse("--host", "h");

        jc.setAcceptUnknownOptions(true);
        assertThat(V2.names).isEqualTo(List.of("-h", "--host"));
        assertThat(V2.validateCalled).isTrue();
    }

    public void partialValidation() {
        class Arg {
            @Parameter(names = {"-h", "--host"})
            String host;
        }
        Arg a = new Arg();
        JCommander jc = new JCommander();
        jc.setAcceptUnknownOptions(true);
        jc.addObject(a);
        jc.parse("-a", "foo", "-h", "host");
        assertThat(a.host).isEqualTo("host");
        assertThat(jc.getUnknownOptions()).isEqualTo(Lists.newArrayList("-a", "foo"));
    }

    public void forceNonOverwritableOptionCanBeSpecifiedOnce() {
        class Arg {
            @Parameter(names = "-x", forceNonOverwritable = true)
            String x;
        }
        Arg a = new Arg();
        JCommander.newBuilder().addObject(a).build().parse("-x", "1");
        assertThat(a.x).isEqualTo("1");
    }

    public void forceNonOverwritableOptionCanBeSpecifiedOnceWhenOverwritingIsAllowed() {
        class Arg {
            @Parameter(names = "-x", forceNonOverwritable = true)
            String x;
        }
        Arg a = new Arg();
        JCommander.newBuilder().addObject(a).allowParameterOverwriting(true).build().parse("-x", "1");
        assertThat(a.x).isEqualTo("1");
    }

    @Test(expectedExceptions = ParameterException.class,
            expectedExceptionsMessageRegExp = "Can only specify option -x once\\.")
    public void forceNonOverwritableOptionCannotBeRepeatedWhenOverwritingIsAllowed() {
        class Arg {
            @Parameter(names = "-x", forceNonOverwritable = true)
            String x;
        }
        JCommander.newBuilder().addObject(new Arg()).allowParameterOverwriting(true).build()
                .parse("-x", "1", "-x", "2");
    }

    public void forceNonOverwritableListOptionCollectsRepeatedValues() {
        class Arg {
            @Parameter(names = "-x", forceNonOverwritable = true)
            List<String> x;
        }
        Arg a = new Arg();
        JCommander.newBuilder().addObject(a).allowParameterOverwriting(true).build().parse("-x", "1", "-x", "2");
        assertThat(a.x).isEqualTo(Arrays.asList("1", "2"));
    }

    public void optionCanBeRepeatedWhenOverwritingIsAllowed() {
        class Arg {
            @Parameter(names = "-x")
            String x;
        }
        Arg a = new Arg();
        JCommander.newBuilder().addObject(a).allowParameterOverwriting(true).build().parse("-x", "1", "-x", "2");
        assertThat(a.x).isEqualTo("2");
    }

    @Test(expectedExceptions = ParameterException.class,
            expectedExceptionsMessageRegExp = "Can only specify option -x once\\.")
    public void optionCannotBeRepeatedByDefault() {
        class Arg {
            @Parameter(names = "-x")
            String x;
        }
        JCommander.newBuilder().addObject(new Arg()).build().parse("-x", "1", "-x", "2");
    }

    /**
     * GITHUB-137.
     */
    public void listArgShouldBeCleared() {
        class Args {
            @Parameter(description = "[endpoint]")
            public List<String> endpoint = Lists.newArrayList("prod");
        }
        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("dev");
        assertThat(args.endpoint).isEqualTo(Lists.newArrayList("dev"));
    }

    @Test
    public void dashDashEmpty() {
        class Parameters {
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("--");
        assertThat(args.mainParameters).isEmpty();
    }

    @Test
    public void dashDashDashDash() {
        class Parameters {
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("--", "--");
        assertThat(args.mainParameters).containsExactly("--");
    }

    public void dashDashParameter() {
        class Parameters {
            @Parameter(names = {"-name"})
            public String name;
            @Parameter
            public List<String> mainParameters;
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("-name", "theName", "--", "param1", "param2");
        assertThat(args.name).isEqualTo("theName");
        assertThat(args.mainParameters).containsExactly("param1", "param2");
    }

    public void dashDashParameter2() {
        class Parameters {
            @Parameter(names = {"-name"})
            public String name;
            @Parameter
            public List<String> mainParameters;
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("param1", "param2", "--", "param3", "-name", "theName");
        assertThat(args.name).isNull();
        assertThat(args.mainParameters).containsExactly("param1", "param2", "param3", "-name", "theName");
    }

    @Test
    public void dashDashDynamicParameter() {
        class Parameters {
            @DynamicParameter(names = "-D")
            public Map<String, String> properties = new HashMap<>();
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("-Da=1", "java", "--", "-Db=2", "Main");
        assertThat(args.properties).containsOnly(entry("a", "1"));
        assertThat(args.mainParameters).containsExactly("java", "-Db=2", "Main");
    }

    @Test
    public void dashDashSeparator() {
        @Parameters(separators = "=")
        class Args {
            @Parameter(names = "--name")
            public String name;
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("--name=a", "--", "--name=b");
        assertThat(args.name).isEqualTo("a");
        assertThat(args.mainParameters).containsExactly("--name=b");
    }

    @Test
    public void dashDashBeforeOptionValueAllowsLaterCompactOption() {
        @Parameters(separators = "=")
        class Args {
            @Parameter(names = "--name")
            public String name;
            @Parameter(names = "--other")
            public int other;
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("--name", "--", "value", "--other=3");
        assertThat(args.name).isEqualTo("value");
        assertThat(args.other).isEqualTo(3);
    }

    @Test
    public void dashDashCommandDynamicParameter() {
        class Run {
            @DynamicParameter(names = "-D")
            public Map<String, String> properties = new HashMap<>();
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Run root = new Run();
        Run run = new Run();
        JCommander.newBuilder().addObject(root).addCommand("run", run).build().parse("run", "-Da=1", "--", "-Db=2");
        assertThat(root.properties).isEmpty();
        assertThat(run.properties).containsOnly(entry("a", "1"));
        assertThat(run.mainParameters).containsExactly("-Db=2");
    }

    @Test
    public void dashDashAtFile() throws IOException {
        class Parameters {
            @DynamicParameter(names = "-D")
            public Map<String, String> properties = new HashMap<>();
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Path file = Files.createTempFile("jcommander", null);
        try {
            Files.write(file, List.of("-Db=2"));
            Parameters args = new Parameters();
            JCommander.newBuilder().addObject(args).build().parse("-Da=1", "--", "@" + file);
            assertThat(args.properties).containsOnly(entry("a", "1"));
            assertThat(args.mainParameters).containsExactly("-Db=2");
        } finally {
            Files.delete(file);
        }
    }

    @Test
    public void dashDashInsideAtFileAppliesToFollowingArguments() throws IOException {
        @Parameters(separators = "=")
        class Args {
            @Parameter(names = "--name")
            public String name;
            @DynamicParameter(names = "-D")
            public Map<String, String> properties = new HashMap<>();
            @Parameter
            public List<String> mainParameters = new ArrayList<>();
        }

        Path file = Files.createTempFile("jcommander", null);
        try {
            Files.write(file, List.of("--name=a", "-Da=1", "--", "--name=b"));
            Args args = new Args();
            JCommander.newBuilder().addObject(args).build().parse("@" + file, "-Db=2");
            assertThat(args.name).isEqualTo("a");
            assertThat(args.properties).containsOnly(entry("a", "1"));
            assertThat(args.mainParameters).containsExactly("--name=b", "-Db=2");
        } finally {
            Files.delete(file);
        }
    }

    public void dashDashEscapesOptionValue() {
        class Parameters {
            @Parameter(names = "--value")
            String value;
            @Parameter(names = "--flag")
            boolean flag;
            @Parameter
            List<String> mainParameters = new ArrayList<>();
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("--value", "--", "--flag", "tail");
        Assert.assertEquals(args.value, "--flag");
        Assert.assertFalse(args.flag);
        Assert.assertEquals(args.mainParameters, List.of("tail"));
    }

    public void dashDashFixedArityValues() {
        class Parameters {
            @Parameter(names = "--pair", arity = 2)
            List<String> pair;
            @Parameter
            List<String> mainParameters = new ArrayList<>();
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("--pair", "--", "first", "second", "tail");
        Assert.assertEquals(args.pair, List.of("first", "second"));
        Assert.assertEquals(args.mainParameters, List.of("tail"));
    }

    @Test(expectedExceptions = ParameterException.class)
    public void dashDashMissingValue() {
        class Parameters {
            @Parameter(names = "--value")
            String value;
        }

        JCommander.newBuilder().addObject(new Parameters()).build().parse("--value", "--");
    }

    public void access() {
        class Parameters {
            private int bar;

            @Parameter(names = {"-bar", "-foo"})
            private void setBar(int value) {
                bar = value;
            }

            @Parameter(names = "-otherName")
            private String otherName;
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("-bar", "1");
        assertThat(args.bar).isEqualTo(1);
    }

    public void noDash() {
        class Parameters {
            private int bar;

            @Parameter(names = {"bar", "foo"})
            private void setBar(int value) {
                bar = value;
            }

            @Parameter(names = "otherName")
            private String otherName;
        }

        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse("bar", "1");
        assertThat(args.bar).isEqualTo(1);
    }

    public void commitTest() {
        CommandCommit args = new CommandCommit();
        JCommander.newBuilder().addObject(args).build().parse("--author=cedric");
        assertThat(args.author).isEqualTo("cedric");
    }

    static class CommandTemplate {
        @Parameter
        private List<String> parameters = new ArrayList<>();

        @Parameter(names = "help", help = true)
        private boolean help;
    }

    public void noDashCommand() {
        class P1 {
            @Parameter(names = "hello")
            private int test;
        }
        P1 p1 = new P1();
        JCommander j = new JCommander();
        j.addCommand("p1", p1);
        j.parse("p1", "hello", "47");
        assertThat(p1.test).isEqualTo(47);
    }

    static class ValuesValidator implements IValueValidator<List<Integer>> {
        @Override
        public void validate(String name, List<Integer> values) throws ParameterException {
            int previous = Integer.MIN_VALUE;
            for (Integer i : values) {
                if (i <= previous) {
                    throw new ParameterException("Invalid: values should be strictly increasing.");
                }
                previous = i;
            }
        }
    }

    @Test(expectedExceptions = ParameterException.class, expectedExceptionsMessageRegExp = ".*strictly.*")
    public void issue() {
        class Parameters {
            @Parameter(names = {"-v", "--values"},
                    required = true,
                    variableArity = true,
                    validateValueWith = ValuesValidator.class)
            private List<Integer> values;
        }

        String[] argv = "-v 1 5 2".split("\\s+");
        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse(argv);
        JCommander jc = JCommander.newBuilder().addObject(args).build();
        jc.parse(argv);
    }

    static class FailingValueValidator implements IValueValidator<String> {
        FailingValueValidator() {
            throw new IllegalStateException("Cannot initialize validator");
        }

        @Override
        public void validate(String name, String value) {}
    }

    @Test
    public void valueValidatorConstructorFailure() {
        class Args {
            @Parameter(names = "-v", validateValueWith = FailingValueValidator.class)
            String value;
        }

        ParameterException error = catchThrowableOfType(ParameterException.class,
                () -> JCommander.newBuilder().addObject(new Args()).build().parse("-v", "text"));
        assertThat(error.getCause().getCause()).isInstanceOf(IllegalStateException.class);
    }

    static class MvParameters {
        @SubParameter(order = 0)
        String from;
        @SubParameter(order = 1)
        String to;
    }

    @Test
    public void arity() {
        class Parameters {
            @Parameter(names = {"--mv"}, arity = 2)
            private MvParameters mvParameters;
        }

        Parameters args = new Parameters();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"--mv", "from", "to"})
                .build();

        assertThat(args.mvParameters).isNotNull();
        assertThat(args.mvParameters.from).isEqualTo("from");
        assertThat(args.mvParameters.to).isEqualTo("to");
    }

    @Test
    public void twoCommandsSameOption() {
        class GenerateOption {
            @Parameter(names = {"--config"}, required = true, converter = FileConverter.class)
            public File configFile;
        }

        class RegenerateOption {
            @Parameter(names = {"--config"}, required = true, converter = FileConverter.class)
            public File configFile;
        }

        GenerateOption generateOption = new GenerateOption();
        RegenerateOption regenerateOption = new RegenerateOption();
        JCommander.newBuilder()
                .addCommand("--generate", generateOption)
                .addCommand("--regenerate", regenerateOption)
                .args(new String[]{"--generate", "--config", "foo.txt"})
                .build();
        assertThat(generateOption.configFile.getName()).isEqualTo("foo.txt");
    }

    @Test
    public void mainParameterWithNonListField() {
        class Args {
            @Parameter
            private String main;
        }

        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"a"})
                .build();
        assertThat(args.main).isEqualTo("a");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void mainParameterWithNonListFieldWithException() {
        class Args {
            @Parameter
            private String main;
        }

        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"a", "b"})
                .build();
    }

    @Test
    public void mainParameterWithCorrectArity() {
        class Args {
            @Parameter(arity = 2)
            private List<String> main;
        }

        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"a", "b"})
                .build();
        assertThat(args.main).containsExactly("a", "b");
    }

    @Test(expectedExceptions = ParameterException.class)
    public void mainParameterWithWrongArity() {
        class Args {
            @Parameter(arity = 2)
            private List<String> main;
        }

        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .args(new String[]{"a"})
                .build();
    }

    @Test
    public void scalarMainParameterArityCheckedBeforeConversion() {
        IndexConverter.converted.clear();
        class Args {
            @Parameter(required = true, converter = IndexConverter.class, arity = 1)
            private Index targetIndex;
        }

        try {
            JCommander.newBuilder()
                    .addObject(new Args())
                    .args(new String[]{"123", "abc"})
                    .build();
            fail("Expected an arity ParameterException");
        } catch (ParameterException ex) {
            assertThat(ex).hasMessage("There should be exactly 1 main parameters but 2 were found");
            assertThat(IndexConverter.converted).isEqualTo(List.of("123"));
        }
    }

    @Test
    public void mainParameterValueValidator() {
        class Args {
            @Parameter(validateValueWith = StrictlyPositiveInteger.class)
            private Integer value;
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("1");
        assertThat(args.value).isEqualTo(Integer.valueOf(1));

        ParameterException error = catchThrowableOfType(ParameterException.class,
                () -> JCommander.newBuilder().addObject(new Args()).build().parse("0"));
        assertThat(error).hasMessage("Parameter Default should be strictly positive (found 0)");
    }

    static class IncreasingValues implements IValueValidator<List<Integer>> {
        @Override
        public void validate(String name, List<Integer> values) throws ParameterException {
            if (!values.equals(values.stream().sorted().toList())) {
                throw new ParameterException("Not increasing: " + values);
            }
        }
    }

    @Test
    public void mainParameterListValueValidator() {
        class Args {
            @Parameter(validateValueWith = IncreasingValues.class)
            private List<Integer> values = new ArrayList<>(List.of(0));
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse("1", "2", "3");
        assertThat(args.values).isEqualTo(List.of(1, 2, 3));

        ParameterException error = catchThrowableOfType(ParameterException.class,
                () -> JCommander.newBuilder().addObject(new Args()).build().parse("1", "3", "2"));
        assertThat(error).hasMessage("Not increasing: [1, 3, 2]");
    }

    private static final class Index {
        private final int value;

        private Index(int value) {
            this.value = value;
        }
    }

    private static final class IndexConverter implements IStringConverter<Index> {
        private static final List<String> converted = new ArrayList<>();

        @Override
        public Index convert(String value) {
            converted.add(value);
            if (!value.matches("[1-9]\\d*")) {
                throw new ParameterException("The index must be a non-zero unsigned integer.");
            }
            return new Index(Integer.parseInt(value));
        }
    }

    @Test
    public void noMainParameter() {
        class Args {
            @Parameter(names = "-f")
            private int f;
        }
        Args args = new Args();
        JCommander jcommander =
            JCommander.newBuilder().addObject(args).args(new String[] {"-f", "1"}).build();
        assertThat(jcommander.getMainParameter()).isNull();
        assertThat(jcommander.getMainParameterDescription()).isNull();
        assertThat(jcommander.getMainParameterValue()).isNull();
    }

    @Test
    public void mainWithConverter() {

        String path = "..";
        File file = new File(path);
        ArgsMainParameter3 args = new ArgsMainParameter3();
        JCommander jc = new JCommander(args);

        jc.parse(path);
        assertThat(args.getPath().getAbsolutePath()).isEqualTo(file.getAbsolutePath());
    }

    @Test
    public void trimTest() {
        class Args {
            @Parameter(names = {"-L", "--replace-new-line"}, description = "Char used for replacing new line in value")
            protected String escapeNl;
        }
        Args args = new Args();
        JCommander.newBuilder()
                .addObject(args)
                .build()
                .parse("-L", " ");
        assertThat(args.escapeNl).isEqualTo(" ");
    }

    @Test(enabled = false)
    public static void main(String[] args) {
        new JCommanderTest().trimTest();
    }

    @Test
    public void ignoreDefaultValueForRequiredParameter() {
        class Parameters {
            @Parameter(names = "-v",
                    required = true,
                    validateValueWith = StrictlyPositiveInteger.class)
            private int value;
        }

        String[] argv = { "-v", "1" };
        Parameters args = new Parameters();
        JCommander.newBuilder().addObject(args).build().parse(argv);
    }
    static class StrictlyPositiveInteger implements IValueValidator<Integer> {
        @Override
        public void validate(String name, Integer i) throws ParameterException {
            if (i <= 0) {
                throw new ParameterException("Parameter " + name
                        + " should be strictly positive (found " + i + ")");
            }
        }
    }

    @Test
    public void javaTimeTest() {
        String[] argv = {
                "-d", "PT1M30S",
                "-i", "0",
                "-ld", "1970-01-12",
                "-ldt", "1970-01-12T11:15:09.000000333",
                "-lt", "11:15:09.000000333",
                "-odt", "1970-01-12T11:15:09.000000333+01:00",
                "-ot", "11:15:09.000000333+01:00",
                "-p", "P1Y2M3D",
                "-zdt", "1970-01-12T11:15:09.000000333Z"
        };
        JavaTimeParameters params = new JavaTimeParameters();
        JCommander.newBuilder().addObject(params).build().parse(argv);

        assertThat(params.duration).as("Duration parsed incorrectly").isEqualTo(Duration.ofSeconds(90));
        assertThat(params.instant).as("Instant parsed incorrectly").isEqualTo(Instant.EPOCH);

        LocalDate localDate = LocalDate.of(1970, 1, 12);
        assertThat(params.localDate).as("LocalDate parsed incorrectly").isEqualTo(localDate);

        LocalTime localTime = LocalTime.of(11, 15, 9, 333);
        assertThat(params.localDateTime).as("LocalDateTime parsed incorrectly").isEqualTo(LocalDateTime.of(localDate, localTime));

        assertThat(params.localTime).as("LocalTime parsed incorrectly").isEqualTo(localTime);

        ZoneOffset zoneOffset = ZoneOffset.ofHours(1);
        OffsetDateTime offsetDateTime = OffsetDateTime.of(localDate, localTime, zoneOffset);
        assertThat(params.offsetDateTime).as("OffsetDateTime parsed incorrectly").isEqualTo(offsetDateTime);

        OffsetTime offsetTime = OffsetTime.of(localTime, zoneOffset);
        assertThat(params.offsetTime).as("OffsetTime parsed incorrectly").isEqualTo(offsetTime);

        assertThat(params.period).as("Period parsed incorrectly").isEqualTo(Period.of(1, 2, 3));

        ZonedDateTime zonedDateTime = ZonedDateTime.of(localDate, localTime, ZoneOffset.UTC);
        assertThat(params.zonedDateTime).as("ZonedDateTime parsed incorrectly").isEqualTo(zonedDateTime);
    }

    @Test
    public void documentedTypesHaveDefaultConverters() {
        class Args {
            @Parameter(names = "--secret")
            private char[] secret;

            @Parameter(names = "--password", password = true)
            private char[] password;

            @Parameter(names = "--bind")
            private InetAddress bind;

            @Parameter(names = "--hosts")
            private List<InetAddress> hosts;

            @Parameter(names = "--byte-order")
            private ByteOrder byteOrder;

            @Parameter(names = "--encoding")
            private Charset encoding;
        }

        Args args = new Args();
        JCommander.newBuilder().addObject(args).build().parse(
                "--secret", "abc",
                "--password", "def",
                "--bind", "127.0.0.1",
                "--hosts", "127.0.0.1,127.0.0.2",
                "--byte-order", "LITTLE_ENDIAN",
                "--encoding", "UTF-8");

        assertThat(args.secret).containsExactly('a', 'b', 'c');
        assertThat(args.password).containsExactly('d', 'e', 'f');
        assertThat(args.bind.getHostAddress()).isEqualTo("127.0.0.1");
        assertThat(args.hosts).extracting(InetAddress::getHostAddress).containsExactly("127.0.0.1", "127.0.0.2");
        assertThat(args.byteOrder).isEqualTo(ByteOrder.LITTLE_ENDIAN);
        assertThat(args.encoding).isEqualTo(StandardCharsets.UTF_8);
    }

    @Test
    public void mainParameterArityWithoutInitialValue() {
        class ScalarArgs {
            @Parameter(arity = 1)
            private String file;
        }
        class ListArgs {
            @Parameter(arity = 2)
            private List<String> files;
        }

        ScalarArgs args = new ScalarArgs();
        JCommander.newBuilder().addObject(args).build().parse();
        assertThat(args.file).isNull();

        ParameterException error = catchThrowableOfType(ParameterException.class,
                () -> JCommander.newBuilder().addObject(new ListArgs()).build().parse());
        assertThat(error).hasMessage("There should be exactly 2 main parameters but 0 were found");
    }
}
