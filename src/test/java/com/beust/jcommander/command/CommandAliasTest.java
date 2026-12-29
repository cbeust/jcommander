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

import com.beust.jcommander.JCommander;
import com.beust.jcommander.ParameterException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.fail;
import org.testng.annotations.Test;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tests command alias functionality
 *
 * @author rodionmoiseev
 */
public class CommandAliasTest {
  @Test
  public void commandWithoutAliasesHasAnEmptyAliasList() {
    JCommander jc = new JCommander();
    jc.addCommand("deploy", new Object());
    JCommander.ProgramName name = jc.getRawCommands().keySet().iterator().next();

    assertThat(name.getAliases()).isEmpty();
    assertThat(name.getDisplayName()).isEqualTo("deploy");
  }

  @Test
  public void aliasesPreserveOrderAndEmbeddedCommas() {
    JCommander separate = new JCommander();
    separate.addCommand("deploy", new Object(), "ship", "d");
    JCommander combined = new JCommander();
    combined.addCommand("deploy", new Object(), "ship,d");

    JCommander.ProgramName first = separate.getRawCommands().keySet().iterator().next();
    JCommander.ProgramName second = combined.getRawCommands().keySet().iterator().next();

    assertThat(first.getDisplayName()).isEqualTo("deploy(ship,d)");
    assertThat(second.getDisplayName()).isEqualTo(first.getDisplayName());
    assertThat(first.getAliases()).containsExactly("ship", "d");
    assertThat(second.getAliases()).containsExactly("ship,d");
    assertThat(separate.findCommandByAlias("d")).isNotNull();
    assertThat(combined.findCommandByAlias("d")).isNull();
    assertThatThrownBy(() -> first.getAliases().set(0, "other"))
        .isInstanceOf(UnsupportedOperationException.class);
  }

  @Test
  public void oneCommandWithSingleAlias() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add, "a");
    jc.parse("a", "-i", "A.java");

    assertThat(jc.getParsedCommand()).isEqualTo("add");
    assertThat(jc.getParsedAlias()).isEqualTo("a");
    assertThat(add.interactive).isTrue();
    assertThat(add.patterns).isEqualTo(List.of("A.java"));
  }

  @Test
  public void oneCommandWithMultipleAliases_commit_ci() {
    testCommitWithAlias("ci");
  }

  @Test
  public void oneCommandWithMultipleAliases_commit_cmt() {
    testCommitWithAlias("cmt");
  }

  private void testCommitWithAlias(String alias) {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit, "ci", "cmt");
    jc.parse(alias, "--amend", "--author", "jack", "file1.txt");

    assertThat(jc.getParsedCommand()).isEqualTo("commit");
    assertThat(jc.getParsedAlias()).isEqualTo(alias);
    assertThat(commit.amend).isTrue();
    assertThat(commit.author).isEqualTo("jack");
    assertThat(commit.files).isEqualTo(List.of("file1.txt"));
  }

  @Test
  public void twoCommandsWithAliases() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add, "a");
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit, "ci", "cmt");
    jc.parse("a", "-i", "A.java");

    assertThat(jc.getParsedCommand()).isEqualTo("add");
    assertThat(add.interactive).isTrue();
    assertThat(add.patterns).isEqualTo(List.of("A.java"));
  }

  @Test
  public void clashingAliasesAreNotAllowed() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add, "xx");
    CommandCommit commit = new CommandCommit();
    try {
      jc.addCommand("commit", commit, "ci", "xx");
      fail("Should not be able to register clashing alias 'xx'");
    } catch (ParameterException pe) {
      //Make sure the message mentions that "xx" aliases is already
      //defined for "add" command
      assertThat(pe).hasMessageContaining("xx");
      assertThat(pe).hasMessageContaining("add");
    }
  }

  @Test
  public void mainCommandReturnsNullsForGetCommandAndGetParsedAlias() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    assertThat(jc.getParsedCommand()).isNull();
    assertThat(jc.getParsedAlias()).isNull();
  }

  @Test
  public void usageCanBeRetrievedWithBothCommandAndAlias() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit, "ci", "cmt");
    StringBuilder out = new StringBuilder();
    jc.getUsageFormatter().usage("commit", out);
    patternMatchesTimes("commit\\(ci,cmt\\)", out.toString(), 1);

    out = new StringBuilder();
    jc.getUsageFormatter().usage("ci", out);
    patternMatchesTimes("commit\\(ci,cmt\\)", out.toString(), 1);

    out = new StringBuilder();
    jc.getUsageFormatter().usage("cmt", out);
    patternMatchesTimes("commit\\(ci,cmt\\)", out.toString(), 1);
  }

  @Test
  public void usageDisplaysCommandWithAliasesOnlyOnce() {
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit, "ci", "cmt");
    StringBuilder out = new StringBuilder();
    jc.getUsageFormatter().usage(out);
    // The usage should display this string twice: one as the command name
    // and one after Usage:
    patternMatchesTimes("commit\\(ci,cmt\\)", out.toString(), 2);
  }

  /**
   * Visually test the formatting for "prettiness"
   */
  @Test(enabled = false, description = "TODO: test the output instead of displaying it")
  public void formattingLooksNice(){
    CommandMain cm = new CommandMain();
    JCommander jc = new JCommander(cm);
    CommandAdd add = new CommandAdd();
    jc.addCommand("add", add, "a");
    CommandCommit commit = new CommandCommit();
    jc.addCommand("commit", commit, "ci", "cmt");
    StringBuilder sb = new StringBuilder();
    jc.getUsageFormatter().usage(sb);
    System.out.println("--- usage() formatting ---");
    System.out.println(sb.toString());

    sb = new StringBuilder();
    jc.getUsageFormatter().usage("commit", sb);
    System.out.println("--- usage('commit') formatting ---");
    System.out.println(sb.toString());
  }

  private void patternMatchesTimes(String pattern, String input, int times) {
    Matcher m = Pattern.compile(pattern).matcher(input);
    int matches = 0;
    while (m.find()) matches++;
    assertThat(matches).isEqualTo(times);
  }
}
