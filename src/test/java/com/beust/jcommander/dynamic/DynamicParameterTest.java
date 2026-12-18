package com.beust.jcommander.dynamic;

import com.beust.jcommander.DynamicParameter;
import com.beust.jcommander.JCommander;
import com.beust.jcommander.ParameterException;
import com.beust.jcommander.internal.Maps;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;
import java.util.TreeMap;

@Test
public class DynamicParameterTest {

  @Test(expectedExceptions = ParameterException.class)
  public void nonMapShouldThrow() {
    new JCommander(new DSimpleBad()).parse("-D", "a=b", "-D", "c=d");
  }

  @Test(expectedExceptions = ParameterException.class)
  public void wrongSeparatorShouldThrow() {
    DSimple ds = new DSimple();
    new JCommander(ds).parse("-D", "a:b", "-D", "c=d");
  }

  private void simple(String... parameters) {
    DSimple ds = new DSimple();
    new JCommander(ds).parse(parameters);
    Assert.assertEquals(ds.params, Maps.newHashMap("a", "b", "c", "d"));
  }

  public void simpleWithSpaces() {
    simple("-D", "a=b", "-D", "c=d");
  }

  public void simpleWithoutSpaces() {
    simple("-Da=b", "-Dc=d");
  }

  private static class RequiredAttributes {
    @DynamicParameter(names = {"-t", "--attribute"}, required = true)
    private Map<String, String> attributes;
  }

  public void initializesMapOnFirstAssignment() {
    RequiredAttributes args = new RequiredAttributes();
    JCommander jc = new JCommander(args);
    StringBuilder usage = new StringBuilder();
    jc.getUsageFormatter().usage(usage);
    Assert.assertNull(args.attributes);
    Assert.assertTrue(usage.toString().contains("Syntax: -tkey=value"));
    Assert.assertFalse(usage.toString().contains("Default: {}"));

    jc.parse("-tfirst=one", "--attribute", "second=two", "-tfirst=updated");
    Assert.assertEquals(args.attributes, Map.of("first", "updated", "second", "two"));
  }

  public void omittedRequiredMapStaysNull() {
    RequiredAttributes args = new RequiredAttributes();
    Assert.assertThrows(ParameterException.class, () -> new JCommander(args).parse());
    Assert.assertNull(args.attributes);
  }

  public void incompatibleMapTypeRequiresExplicitInitialization() {
    class Args {
      @DynamicParameter(names = "-t")
      private TreeMap<String, String> attributes;
    }
    Args args = new Args();
    ParameterException error = Assert.expectThrows(ParameterException.class,
        () -> new JCommander(args).parse("-tkey=value"));
    Assert.assertTrue(error.getMessage().contains("attributes"));
    Assert.assertTrue(error.getMessage().contains("TreeMap"));
    Assert.assertNull(args.attributes);
  }

  public void usage() {
    DSimple ds = new DSimple();
    JCommander jc = JCommander.newBuilder()
            .addObject(ds)
            .build();
    jc.getUsageFormatter().usage(new StringBuilder());
  }

  public void differentAssignment() {
    DSimple ds = new DSimple();
    new JCommander(ds).parse("-D", "a=b", "-A", "c@d");
    Assert.assertEquals(ds.params, Maps.newHashMap("a", "b"));
    Assert.assertEquals(ds.params2, Maps.newHashMap("c", "d"));
  }

  @Test(enabled = false)
  public static void main(String[] args) {
    DynamicParameterTest dpt = new DynamicParameterTest();
    dpt.simpleWithSpaces();
  }

  @Test
  public void shouldNotBreakSimilarParameter() {
    ShadowingParameter shadowingParameter = new ShadowingParameter();
    new JCommander(shadowingParameter).parse("-abc", "abc", "-ab", "a=b");
    Assert.assertEquals(shadowingParameter.abc, "abc");
    Assert.assertEquals(shadowingParameter.ab.get("a"), "b");
  }
}
