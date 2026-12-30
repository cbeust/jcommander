JCommander
==========

This is an annotation based parameter parsing framework for Java 8 (JCommander 1.x), 11 (JCommander 2.x), 17 (JCommander 3.x) and 21 (JCommander 4.x).

Here is a quick example:

```java
import com.beust.jcommander.DynamicParameter;
import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class JCommanderTest {
    @Parameter
    public List<String> parameters = new ArrayList<>();

    @Parameter(names = { "-log", "-verbose" }, description = "Level of verbosity")
    public Integer verbose = 1;

    @Parameter(names = "-groups", description = "Comma-separated list of group names to be run",
               placeholder = "<group1>,<group2>...")
    public String groups;

    @Parameter(names = "-debug", description = "Debug mode")
    public boolean debug = false;

    @DynamicParameter(names = "-D", description = "Dynamic parameters go here")
    public Map<String, String> dynamicParams = new HashMap<>();

    public static void main(String[] args) {
        JCommanderTest jct = new JCommanderTest();
        String[] argv = { "-log", "2", "-groups", "unit1,unit2,unit3",
                          "-debug", "-Doption=value", "a", "b", "c" };
        JCommander.newBuilder()
            .addObject(jct)
            .build()
            .parse(argv);

        check(jct.verbose.intValue() == 2, "verbose");
        check("unit1,unit2,unit3".equals(jct.groups), "groups");
        check(jct.debug, "debug");
        check("value".equals(jct.dynamicParams.get("option")), "dynamic option");
        check(List.of("a", "b", "c").equals(jct.parameters), "parameters");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("Unexpected value for " + name);
        }
    }
}
```

The full doc is available at [https://jcommander.org](https://jcommander.org).

## Building JCommander

```
./gradlew assemble
```

