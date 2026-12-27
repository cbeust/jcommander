package com.beust.jcommander;

import com.beust.jcommander.JCommanderTest.BaseArgs;
import com.beust.jcommander.JCommanderTest.ConfigureArgs;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Test
public class FinderTest {
  public void caseInsensitiveOption() {
    class Arg {
  
      @Parameter(names = { "-p", "--param" })
      private String param;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);
    jc.parse("--PARAM", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  public void caseInsensitiveCommand() {
    BaseArgs a = new BaseArgs();
    ConfigureArgs conf = new ConfigureArgs();
    JCommander jc = new JCommander(a);
    jc.addCommand(conf);
    jc.setCaseSensitiveOptions(false);
    jc.parse("--CONFIGURE");
    String command = jc.getParsedCommand();
    assertThat(command).isEqualTo("--configure");
  }


  public void caseInsensitiveArguments() throws Exception {
    @Parameters(separators = "=")
    class TestJobRunnerArgs {
      @Parameter(names = "someParameter2")
      private String someParameter2;
    }

    String[] testValues = {"someparameter2=2"};
    TestJobRunnerArgs testJobRunnerArgs = new TestJobRunnerArgs();

    JCommander jCommander = JCommander.newBuilder().addObject(testJobRunnerArgs).build();
    jCommander.setCaseSensitiveOptions(false);
    jCommander.parse(testValues);
    assertThat("2").isEqualTo(testJobRunnerArgs.someParameter2);
  }

  public void abbreviatedOptions() {
    class Arg {
      @Parameter(names = { "-p", "--param" })
      private String param;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--par", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  public void abbreviatedOptionsCaseInsensitive() {
    class Arg {
      @Parameter(names = { "-p", "--param" })
      private String param;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--PAR", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  public void caseInsensitiveOptionWithTurkishDefaultLocale() {
    class Arg {
      @Parameter(names = "--input")
      private String input;
    }

    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);

    LocaleTestHelper.withDefaultLocale(Locale.forLanguageTag("tr-TR"), () -> jc.parse("--INPUT", "value"));

    assertThat(a.input).isEqualTo("value");
  }

  public void abbreviatedOptionsCaseInsensitiveWithTurkishDefaultLocale() {
    class Arg {
      @Parameter(names = "--input")
      private String input;
    }

    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);
    jc.setAllowAbbreviatedOptions(true);

    LocaleTestHelper.withDefaultLocale(Locale.forLanguageTag("tr-TR"), () -> jc.parse("--INP", "value"));

    assertThat(a.input).isEqualTo("value");
  }

  public void optionPrefixDoesNotStopVariableArityWithoutASeparator() {
    class Arg {
      @Parameter(names = "--files", variableArity = true)
      private List<String> files = new ArrayList<>();

      @Parameter(names = "--format")
      private String format;
    }

    Arg a = new Arg();
    new JCommander(a).parse("--files", "--formatter", "test", "--format", "json");

    assertThat(a.files).isEqualTo(List.of("--formatter", "test"));
    assertThat(a.format).isEqualTo("json");
  }

  public void caseInsensitiveOptionStopsVariableArityWithTurkishDefaultLocale() {
    class Arg {
      @Parameter(names = "--files", variableArity = true)
      private List<String> files = new ArrayList<>();

      @Parameter(names = "--input")
      private String input;
    }

    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);

    LocaleTestHelper.withDefaultLocale(Locale.forLanguageTag("tr-TR"),
        () -> jc.parse("--files", "first.txt", "--INPUT", "value.txt"));

    assertThat(a.files).isEqualTo(List.of("first.txt"));
    assertThat(a.input).isEqualTo("value.txt");
  }

  @Test(expectedExceptions = ParameterException.class)
  public void ambiguousAbbreviatedOptions() {
    class Arg {
      @Parameter(names = { "--param" })
      private String param;
      @Parameter(names = { "--parb" })
      private String parb;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--par", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  @Test(expectedExceptions = ParameterException.class)
  public void ambiguousAbbreviatedOptionsCaseInsensitive() {
    class Arg {
      @Parameter(names = { "--param" })
      private String param;
      @Parameter(names = { "--parb" })
      private String parb;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--PAR", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  public void abbreviatedOptionsPreferExactMatch() {
    class Arg {
      @Parameter(names = "--debug")
      private boolean debug;
      @Parameter(names = "--debug-level")
      private String debugLevel;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--debug", "--debug-level", "3");
    assertThat(a.debug).isTrue();
    assertThat(a.debugLevel).isEqualTo("3");
  }

  public void abbreviatedOptionsPreferExactMatchCaseInsensitive() {
    class Arg {
      @Parameter(names = "--debug")
      private boolean debug;
      @Parameter(names = "--debug-level")
      private String debugLevel;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setCaseSensitiveOptions(false);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--DEBUG");
    assertThat(a.debug).isTrue();
  }

  public void abbreviationMatchingSeveralNamesOfSameOption() {
    class Arg {
      @Parameter(names = { "--param", "--parameter" })
      private String param;
    }
    Arg a = new Arg();
    JCommander jc = new JCommander(a);
    jc.setAllowAbbreviatedOptions(true);
    jc.parse("--par", "foo");
    assertThat(a.param).isEqualTo("foo");
  }

  public void abbreviatedCommandPrefersExactMatch() {
    JCommander jc = new JCommander(new Object());
    jc.setAllowAbbreviatedOptions(true);
    jc.addCommand("build", new Object());
    jc.addCommand("build-all", new Object());
    jc.parse("build");
    assertThat(jc.getParsedCommand()).isEqualTo("build");
  }

  @Test(enabled = false)
  public static void main(String[] args) throws Exception {
    new FinderTest().ambiguousAbbreviatedOptionsCaseInsensitive();
  }

}
