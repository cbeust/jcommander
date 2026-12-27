package com.beust.jcommander.converters;

import com.beust.jcommander.ParameterException;
import org.testng.annotations.DataProvider;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.time.LocalTime;
import java.time.OffsetTime;
import java.time.ZoneOffset;

public class OffsetTimeConverterTest {

  private final OffsetTimeConverter converter = new OffsetTimeConverter("-p");

  @Test(dataProvider = "supported")
  public void supportedFormats_ShouldConvert(String value) {
    OffsetTime actual = converter.convert(value);
    OffsetTime expected = OffsetTime.of(LocalTime.of(10, 11, 0, 0), ZoneOffset.UTC);
    assertThat(actual).as("Incorrectly parsed offset time").isEqualTo(expected);
  }

  @DataProvider(name = "supported")
  public static Object[][] supported() {
    return new Object[][]{
            {"10:11:00.000+00:00"},
            {"10:11+00:00"}
    };
  }

  @Test(dataProvider = "unsupported", expectedExceptions = ParameterException.class)
  public void unsupportedFormats_ShouldThrowException(String value) {
    converter.convert(value);
  }

  @DataProvider(name = "unsupported")
  public static Object[][] unsupported() {
    return new Object[][]{
            {"10-11"},
            {"10:11"},
            {"qwe"}
    };
  }
}
