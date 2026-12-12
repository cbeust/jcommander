package com.beust.jcommander.converters;

import org.testng.annotations.Test;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.testng.Assert.assertEquals;

public class ISO8601DateConverterTest {

  @Test
  public void concurrentConversionsWithSeparateConverters() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(8);
    CountDownLatch start = new CountDownLatch(1);
    List<Future<?>> results = new ArrayList<>();
    try {
      for (int i = 0; i < 8; i++) {
        String value = LocalDate.of(2001 + i, 2 + i, 10 + i).toString();
        long expected = new SimpleDateFormat("yyyy-MM-dd").parse(value).getTime();
        results.add(pool.submit(() -> {
          ISO8601DateConverter converter = new ISO8601DateConverter("--date");
          start.await();
          for (int j = 0; j < 500; j++) {
            assertEquals(converter.convert(value).getTime(), expected);
          }
          return null;
        }));
      }
      start.countDown();
      for (Future<?> result : results) {
        result.get(20, TimeUnit.SECONDS);
      }
    } finally {
      start.countDown();
      pool.shutdownNow();
      pool.awaitTermination(5, TimeUnit.SECONDS);
    }
  }
}
