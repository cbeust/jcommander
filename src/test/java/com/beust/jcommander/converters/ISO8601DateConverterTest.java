package com.beust.jcommander.converters;

import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.beust.jcommander.ParameterException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class ISO8601DateConverterTest {

  private static class Args {
    @Parameter(names = "--end")
    Date end;
  }

  @Test(dataProvider = "invalidDates")
  public void invalidDateShouldThrowException(String value) {
    JCommander commander = JCommander.newBuilder().addObject(new Args()).build();
    assertThatThrownBy(() -> commander.parse("--end", value))
        .isInstanceOf(ParameterException.class)
        .hasMessageContaining("--end")
        .hasMessageContaining(value);
  }

  @DataProvider
  public static Object[][] invalidDates() {
    return new Object[][]{
        {"31-12-2026"},
        {"2025-02-29"},
        {"2026-04-31"},
        {"2026-13-01"},
        {"2024-02-29abc"},
        {"2026-01-05!"},
        {"2026-01-05,"},
        {"2026-01-05 "},
        {"2026-01-05T00:00:00"}
    };
  }

  @Test(dataProvider = "validDates")
  public void validDateShouldConvert(String value, LocalDate expected) {
    Args args = new Args();
    JCommander.newBuilder().addObject(args).build().parse("--end", value);
    assertThat(args.end).isEqualTo(Date.from(expected.atStartOfDay(ZoneId.systemDefault()).toInstant()));
  }

  @DataProvider
  public static Object[][] validDates() {
    return new Object[][]{
        {"2024-02-29", LocalDate.of(2024, 2, 29)},
        {"2026-1-5", LocalDate.of(2026, 1, 5)}
    };
  }
}
