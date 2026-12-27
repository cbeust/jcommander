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

package com.beust.jcommander.command;

import com.beust.jcommander.ArgsValidate2;
import com.beust.jcommander.JCommander;
import com.beust.jcommander.ParameterException;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.io.File;
import java.util.List;

public class CommandTest {
  @Test
  public void namedCommandTest1() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    NamedCommandAdd add = new NamedCommandAdd();
    jc.addCommand(add);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit);
    jc.parse("add", "-i", "A.java");

    assertThat(jc.getParsedCommand()).isEqualTo("add");
    assertThat(add.interactive.booleanValue()).isEqualTo(true);
    assertThat(add.patterns).isEqualTo(List.of("A.java"));
  }

  @Test(expectedExceptions = ParameterException.class)
  public void shouldComplainIfNoAnnotations() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand(add);
  }

  @Test
  public void commandTest1() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit);
    jc.parse("add", "-i", "A.java");

    assertThat(jc.getParsedCommand()).isEqualTo("add");
    assertThat(add.interactive.booleanValue()).isEqualTo(true);
    assertThat(add.patterns).isEqualTo(List.of("A.java"));
  }

  @Test
  public void commandTest2() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit);
    jc.parse("-v", "commit", "--amend", "--author=cbeust", "A.java", "B.java");

    assertThat(cm.verbose).isTrue();
    assertThat(jc.getParsedCommand()).isEqualTo("commit");
    assertThat(commit.amend).isTrue();
    assertThat(commit.author).isEqualTo("cbeust");
    assertThat(commit.files).isEqualTo(List.of("A.java", "B.java"));
  }

    @Test
    public void hiddenCommandTest() {
        CommandMain cm = new CommandMain();
        JCommander jc = new JCommander(cm);
        CommandAdd add = new CommandAdd();
        jc.addCommand("add", add);
        CommandHidden hidden = new CommandHidden();
        jc.addCommand("hidden", hidden);
        jc.parse("hidden", "-i", "A.java");

        assertThat(jc.getParsedCommand()).isEqualTo("hidden");
        assertThat(hidden.interactive.booleanValue()).isEqualTo(true);
        assertThat(hidden.patterns).isEqualTo(List.of("A.java"));

        jc.setProgramName("TestCommander");
        StringBuilder out = new StringBuilder();
        jc.getUsageFormatter().usage(out);

        assertThat(out.toString().contains("add      Add file contents to the index")).isTrue();
        assertThat(out.toString().contains("hidden      Hidden command to add file contents to the index")).isFalse();
    }

  @Test
  public void noParametersAnnotationOnCommandTest() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandNoParametersAnnotation noParametersAnnotation = new CommandNoParametersAnnotation();
    jc.addCommand("no-annotation", noParametersAnnotation);

    jc.setProgramName("TestCommander");
    StringBuilder out = new StringBuilder();
    jc.getUsageFormatter().usage(out);

    assertThat(out.toString().contains("no-annotation")).isTrue();
  }

  @Test
  public void noTrailingSpaceInUsageTest() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit);
    jc.parse("-v", "commit", "--amend", "--author=cbeust", "A.java", "B.java");
    StringBuilder out = new StringBuilder();
    jc.getUsageFormatter().usage(out);
    String firstLine = out.toString().split("\n")[0];
    assertThat(firstLine.endsWith(" ")).as("Usage should not have trailing spaces").isFalse();
  }

  @Test(expectedExceptions = ParameterException.class)
  public void validateSubCommand() throws Exception {
    JCommander jc = new JCommander(new CommandMain());
    final ArgsValidate2 sub = new ArgsValidate2();
    sub.template = null;
    jc.addCommand("sub", sub);
    jc.parse("sub", "-template", "foo");
  }

  @Test
  public void doNotValidateSubCommand() throws Exception {
    JCommander jc = new JCommander(new CommandMain());
    final ArgsValidate2 sub = new ArgsValidate2();
    sub.template = null;
    jc.addCommand("sub", sub);
    jc.parseWithoutValidation("sub", "-template", "foo");
    assertThat(sub.template).isEqualTo(new File("foo"));

  }

  public static void main(String[] args) {
    new CommandTest().shouldComplainIfNoAnnotations();
  }
}
