/**
 * Copyright (C) 2010 the original author or authors.
 * See the notice.md file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.beust.jcommander;

import com.beust.jcommander.args.ArgsDefault;
import com.beust.jcommander.defaultprovider.PropertyFileDefaultProvider;

import org.testng.annotations.DataProvider;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class DefaultProviderTest {
  private static final IDefaultProvider DEFAULT_PROVIDER = new IDefaultProvider() {

    public String getDefaultValueFor(String optionName) {
      return "-debug".equals(optionName) ? "false" : "42";
    }
    
  };

  private ArgsDefault defaultProvider(IDefaultProvider provider, String... args) {
    ArgsDefault a = new ArgsDefault();
    JCommander jc = new JCommander(a);
    jc.setDefaultProvider(provider);

    jc.parse(args);
    return a;
  }

  @Test
  public void defaultProvider1() {
    ArgsDefault a = defaultProvider(DEFAULT_PROVIDER, "f");

    assertThat(a.groups).isEqualTo("42");
    assertThat(a.level).isEqualTo(42);
    assertThat(a.log.intValue()).isEqualTo(42);
  }

  @Test
  public void defaultProvider2() {
    ArgsDefault a = defaultProvider(DEFAULT_PROVIDER, "-groups", "foo", "f");

    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(42);
    assertThat(a.log.intValue()).isEqualTo(42);
  }

  @Test
  public void defaultProvider3() {
    ArgsDefault a = defaultProvider(DEFAULT_PROVIDER, "-groups", "foo", "-level", "13", "f");

    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(13);
    assertThat(a.log.intValue()).isEqualTo(42);
  }

  @Test
  public void defaultProvider4() {
    ArgsDefault a = defaultProvider(DEFAULT_PROVIDER,
        "-log", "19", "-groups", "foo", "-level", "13", "f");

    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(13);
    assertThat(a.log.intValue()).isEqualTo(19);
  }

  @Test
  public void propertyFileDefaultProvider1() {
    ArgsDefault a = defaultProvider(new PropertyFileDefaultProvider(), "f");

    assertThat(a.groups).isEqualTo("unit");
    assertThat(a.level).isEqualTo(17);
    assertThat(a.log.intValue()).isEqualTo(18);
  }

  @Test
  public void propertyFileDefaultProvider2() {
    ArgsDefault a = defaultProvider(new PropertyFileDefaultProvider(), "-groups", "foo", "f");
    
    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(17);
    assertThat(a.log.intValue()).isEqualTo(18);
  }

  @Test
  public void propertyFileDefaultProvider3() {
    ArgsDefault a = defaultProvider(new PropertyFileDefaultProvider(),
        "-groups", "foo", "-level", "13", "f");

    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(13);
    assertThat(a.log.intValue()).isEqualTo(18);
  }

  @Test
  public void propertyFileDefaultProvider4() {
    ArgsDefault a = defaultProvider(new PropertyFileDefaultProvider(),
        "-log", "19", "-groups", "foo", "-level", "13", "f");

    assertThat(a.groups).isEqualTo("foo");
    assertThat(a.level).isEqualTo(13);
    assertThat(a.log.intValue()).isEqualTo(19);
  }

  @Test
  public void propertyFileDefaultProviderFromPath() throws IOException {
    final var f = Files.createTempFile("JCommander", null);
    f.toFile().deleteOnExit();
    Files.write(f, Set.of("groups the file group", "level 123", "log 456"));
    final var a = defaultProvider(new PropertyFileDefaultProvider(f));

    assertThat(a.groups).isEqualTo("the file group");
    assertThat(a.level).isEqualTo(123);
    assertThat(a.log.intValue()).isEqualTo(456);
  }

  @Test
  public void propertyFileDefaultProviderWithCustomOptionNameTransformer() throws IOException {
    final var f = Files.createTempFile("JCommander", null);
    f.toFile().deleteOnExit();
    Files.write(f, Set.of("GROUPS the file group", "L_V_L 123", "LOG 456"));
    final var a = defaultProvider(new PropertyFileDefaultProvider(f,
        optionName -> optionName.replaceFirst("^-+", "").replace("e", "_").toUpperCase()));

    assertThat(a.groups).isEqualTo("the file group");
    assertThat(a.level).isEqualTo(123);
    assertThat(a.log.intValue()).isEqualTo(456);
  }

  @Test
  public void missingRequiredParameterWithDefaultValueProviderShouldNotRaiseParameterException() {
    class ArgsRequired {
      @Parameter(names = "-log", description = "Level of verbosity", required = true)
      public Integer log;
    }

    IDefaultProvider defaultProvider = new IDefaultProvider() {
      public String getDefaultValueFor(String optionName) {
        return "-log".equals(optionName) ? "1" : "";
      }
    };

    ArgsRequired a = new ArgsRequired();
    JCommander jc = new JCommander(a);
    jc.setDefaultProvider(defaultProvider);
    jc.parse();

    assertThat(a.log.intValue()).isEqualTo(1);
  }

  @DataProvider
  public Object[][] aliasedDefaults() {
    return new Object[][] {
        {"first", "second", List.of("first")},
        {null, "fallback", List.of("fallback")},
        {"same,same", "other", List.of("same", "same")}
    };
  }

  @Test(dataProvider = "aliasedDefaults")
  public void defaultProviderAppliesOncePerParameter(String first, String second, List<String> expected) {
    ArgsWithAliases args = new ArgsWithAliases();
    JCommander.newBuilder().addObject(args)
        .defaultProvider(name -> "--label".equals(name) ? first : second)
        .build().parse();

    assertThat(args.labels).isEqualTo(expected);
  }

  @Test
  public void commandLineValuesOverrideAliasedDefault() {
    ArgsWithAliases args = new ArgsWithAliases();
    JCommander.newBuilder().addObject(args)
        .defaultProvider(name -> "default")
        .build().parse("-l", "first", "--label", "second");

    assertThat(args.labels).isEqualTo(List.of("first", "second"));
  }

  @Test
  public void defaultProviderAppliesOnceToAliasedSetter() {
    class Args {
      private List<String> labels;

      @Parameter(names = {"--label", "-l"})
      public void setLabels(List<String> labels) {
        this.labels = List.copyOf(labels);
      }
    }
    Args args = new Args();
    JCommander.newBuilder().addObject(args)
        .defaultProvider(name -> "hello")
        .build().parse();

    assertThat(args.labels).isEqualTo(List.of("hello"));
  }

  @Test
  public void defaultProviderAppliesToDynamicParameterWithAliases() {
    class Args {
      @DynamicParameter(names = {"-D", "--define"})
      Map<String, String> values = new HashMap<>();
    }
    Args args = new Args();
    JCommander.newBuilder().addObject(args)
        .defaultProvider(name -> "answer=42")
        .build().parse();

    assertThat(args.values).isEqualTo(Map.of("answer", "42"));
  }

  @Test
  public void defaultProviderAddsCollectionValuesOfCommandsOnce() {
    class Args {
      @Parameter(names = "--label")
      List<String> labels;
    }
    Args main = new Args();
    Args command = new Args();
    Args subCommand = new Args();
    Args unusedCommand = new Args();
    JCommander jc = JCommander.newBuilder()
        .addObject(main)
        .addCommand("add", command)
        .addCommand("other", unusedCommand)
        .defaultProvider(name -> "a,b")
        .build();
    jc.findCommandByAlias("add").addCommand("sub", subCommand);

    jc.parse("add", "sub");

    assertThat(main.labels).isEqualTo(List.of("a", "b"));
    assertThat(command.labels).isEqualTo(List.of("a", "b"));
    assertThat(subCommand.labels).isEqualTo(List.of("a", "b"));
    assertThat(unusedCommand.labels).isEqualTo(List.of("a", "b"));
  }

  @Test
  public void commandLineValuesReplaceDefaultProviderValuesOfCommand() {
    class Args {
      @Parameter(names = "--label")
      List<String> labels;
    }
    Args command = new Args();
    JCommander.newBuilder()
        .addCommand("add", command)
        .defaultProvider(name -> "a,b")
        .build()
        .parse("add", "--label", "c", "--label", "a");

    assertThat(command.labels).isEqualTo(List.of("c", "a"));
  }

  @Test
  public void defaultProviderAppliesToCommandAgainWhenParsingAgain() {
    class Args {
      @Parameter(names = "--name")
      String name;
    }
    Args command = new Args();
    JCommander jc = JCommander.newBuilder()
        .addCommand("add", command)
        .defaultProvider(name -> "default")
        .build();

    jc.parse("add", "--name", "first");
    assertThat(command.name).isEqualTo("first");
    jc.parse("add");
    assertThat(command.name).isEqualTo("default");
  }

  private static class ArgsWithAliases {
    @Parameter(names = {"--label", "-l"}, required = true)
    List<String> labels;
  }
}
