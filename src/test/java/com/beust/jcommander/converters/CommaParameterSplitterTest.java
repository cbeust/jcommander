package com.beust.jcommander.converters;

import java.util.List;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Test
public class CommaParameterSplitterTest {

  private static final IParameterSplitter SPLITTER = new CommaParameterSplitter();

  @Test
  public void testSplit() {
    // An empty string becomes an empty list.
    assertThat(SPLITTER.split("")).isEmpty();

    // Whitespace is unaltered.
    assertThat(SPLITTER.split("  ")).isEqualTo(List.of("  "));

    // Single value.
    assertThat(SPLITTER.split("abc")).isEqualTo(List.of("abc"));

    // Multiple values.
    assertThat(SPLITTER.split("a,b,c")).isEqualTo(List.of("a", "b", "c"));
  }
}
