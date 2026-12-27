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
    assertThat(List.of()).isEqualTo(SPLITTER.split(""));

    // Whitespace is unaltered.
    assertThat(List.of("  ")).isEqualTo(SPLITTER.split("  "));

    // Single value.
    assertThat(List.of("abc")).isEqualTo(SPLITTER.split("abc"));

    // Multiple values.
    assertThat(List.of("a", "b", "c")).isEqualTo(SPLITTER.split("a,b,c"));
  }
}
