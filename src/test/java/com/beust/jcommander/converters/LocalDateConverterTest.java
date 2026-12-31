package com.beust.jcommander.converters;

import com.beust.jcommander.ParameterException;
import org.testng.annotations.DataProvider;

import static org.assertj.core.api.Assertions.assertThat;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.Month;

public class LocalDateConverterTest {

  private final LocalDateConverter converter = new LocalDateConverter("-p");

  @Test(dataProvider = "supported")
  public void supportedFormats_ShouldConvert(String value) {
    LocalDate actual = converter.convert(value);
    LocalDate expected = LocalDate.of(2023, Month.MAY, 11);
    assertThat(actual).as("Incorrectly parsed local date").isEqualTo(expected);
  }

  @DataProvider(name = "supported")
  public static Object[][] supported() {
    return new Object[][]{
            {"2023-05-11"},
            {"11-05-2023"}
    };
  }

  @Test(dataProvider = "unsupported", expectedExceptions = ParameterException.class)
  public void unsupportedFormats_ShouldThrowException(String value) {
    converter.convert(value);
  }

  @DataProvider(name = "unsupported")
  public static Object[][] unsupported() {
    return new Object[][]{
            {"2023:05:11"},
            {"asd"},
            {"31-02-2026"},
            {"29-02-2023"},
            {"31-04-2026"}
    };
  }
}
