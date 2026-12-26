package com.beust.jcommander;

import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Tests for @Parameter on top of methods.
 */
@Test
public class MethodSetterTest {
  public void arityStringsSetter() {
    class ArgsArityStringSetter {

      @Parameter(names = "-pairs", arity = 2, description = "Pairs")
      public void setPairs(List<String> pairs) {
        this.pairs = pairs;
      }

      public List<String> getPairs() {
        return this.pairs;
      }

      public List<String> pairs;

      @Parameter(description = "Rest")
      public void setRest(List<String> rest) {
        this.rest = rest;
      }

      public List<String> rest;
    }
    ArgsArityStringSetter args = new ArgsArityStringSetter();
    String[] argv = { "-pairs", "pair0", "pair1", "rest" };
    JCommander.newBuilder().addObject(args).build().parse(argv);

    Assert.assertEquals(args.pairs.size(), 2);
    Assert.assertEquals(args.pairs.getFirst(), "pair0");
    Assert.assertEquals(args.pairs.get(1), "pair1");
    Assert.assertEquals(args.rest.size(), 1);
    Assert.assertEquals(args.rest.getFirst(), "rest");
  }

  @DataProvider
  public Object[][] collectionSetterArguments() {
    return new Object[][] {
        { new String[] { "-values", "first" }, List.of("first") },
        { new String[] { "-values", "first,second" }, List.of("first", "second") },
        { new String[] { "-values", "first", "-values", "second" }, List.of("first", "second") },
        { new String[] { "-values", "first,second", "-values", "third" }, List.of("first", "second", "third") }
    };
  }

  @Test(dataProvider = "collectionSetterArguments")
  public void collectionSetterCopiesValues(String[] argv, List<String> expected) {
    class Args {
      private List<String> values = new ArrayList<>(List.of("default"));

      @Parameter(names = "-values")
      public void setValues(List<String> values) {
        this.values = new ArrayList<>(values);
      }

      public List<String> getValues() {
        return values;
      }
    }
    Args args = new Args();
    JCommander.newBuilder().addObject(args).build().parse(argv);

    Assert.assertEquals(args.getValues(), expected);
  }

  public void collectionSetterConvertsElements() {
    class Args {
      private List<Integer> numbers;
      private Set<Thread.State> states;

      @Parameter(names = "-numbers")
      public void setNumbers(List<Integer> numbers) {
        this.numbers = numbers;
      }

      @Parameter(names = "-states")
      public void setStates(Set<Thread.State> states) {
        this.states = states;
      }
    }
    Args args = new Args();
    JCommander.newBuilder().addObject(args).build()
        .parse("-numbers", "1,2", "-numbers", "3", "-states", "NEW,BLOCKED");

    Assert.assertEquals(args.numbers, List.of(1, 2, 3));
    Assert.assertEquals(args.states, Set.of(Thread.State.NEW, Thread.State.BLOCKED));
  }

  public void setterThatThrows() {
    class Arg {
      @Parameter(names = "--host")
      public void setHost(String host) {
        throw new ParameterException("Illegal host");
      }
    }
    boolean passed = false;
    try {
      JCommander.newBuilder().addObject(new Arg()).build().parse("--host", "host");
    } catch (ParameterException ex) {
      Assert.assertEquals(ex.getCause(), null);
      passed = true;
    }
    Assert.assertTrue(passed, "Should have thrown an exception");
  }

  @Test(expectedExceptions = ParameterException.class)
  public void setterThatThrowsKeepsOriginalException() {
    class Arg {
      @Parameter(names = "--host")
      public void setHost(String host) {
        throw new IllegalArgumentException("Illegal host");
      }
    }
    try {
      JCommander.newBuilder().addObject(new Arg()).build().parse("--host", "host");
    } catch (ParameterException ex) {
      Assert.assertEquals(ex.getCause().getClass(), IllegalArgumentException.class);
      Assert.assertEquals(ex.getCause().getMessage(), "Illegal host");
      throw ex;
    }
  }

  public void getterReturningNonString() {
    class Arg {
      private Integer port;

      @Parameter(names = "--port")
      public void setPort(String port) {
        this.port = Integer.parseInt(port);
      }

      public Integer getPort() {
        return port;
      }
    }
    Arg args = new Arg();
    JCommander.newBuilder().addObject(args).build().parse("--port", "42");

    Assert.assertEquals(args.port, Integer.valueOf(42));
  }

  public void noGetterButWithField() {
    class Arg {
      private Integer port = 43;

      @Parameter(names = "--port")
      public void setPort(String port) {
        this.port = Integer.parseInt(port);
      }
    }
    Arg args = new Arg();
    JCommander jc = JCommander.newBuilder().addObject(args).build();
    jc.parse("--port", "42");
    ParameterDescription pd = jc.getParameters().getFirst();
    Assert.assertEquals(pd.getDefault(), 43);
  }

  @Test(enabled = false)
  public static void main(String[] args) throws Exception {
    new MethodSetterTest().noGetterButWithField();
  }
}
