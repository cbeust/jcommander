package com.beust.jcommander.converters;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Set;

/**
 * Converter to {@link LocalDate}.
 */
public class LocalDateConverter extends JavaTimeConverter<LocalDate> {

  // the default resolver style turns 31-02-2026 into 28-02-2026
  private static final DateTimeFormatter DAY_MONTH_YEAR =
          DateTimeFormatter.ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.STRICT);

  public LocalDateConverter(String optionName) {
    super(optionName, LocalDate.class);
  }

  @Override
  protected Set<DateTimeFormatter> supportedFormats() {
    return Set.of(DateTimeFormatter.ISO_LOCAL_DATE, DAY_MONTH_YEAR);
  }

  @Override
  protected LocalDate parse(String value, DateTimeFormatter formatter) {
    return LocalDate.parse(value, formatter);
  }
}
