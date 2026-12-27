package com.beust.jcommander;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Test
public class StringsTest {

    @Test
    public void testArrayJoinSpaceDelimiter() {
        String expected = "A B C  c";
        String actual = Strings.join(" ", new String[] { "A", "B", "C  c" });
        assertThat(actual).isEqualTo(expected);
    }

    @Test
    public void testArrayJoinEmptyDelimiter() {
        String expected = "ABC  c";
        String actual = Strings.join("", new Object[] { "A", "B", "C  c" });
        assertThat(actual).isEqualTo(expected);
    }
}
