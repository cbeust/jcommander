package com.beust.jcommander;

import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.PrintWriter;

import static org.assertj.core.api.Assertions.assertThat;
import java.io.StringWriter;

class Main {
    static PrintWriter out;
    @Parameter(names={"--length", "-l"})
    int length;
    @Parameter(names={"--pattern", "-p"})
    int pattern;

    public static void main(String ... argv) {
        Main args = new Main();
        JCommander.newBuilder().addObject(args).build().parse(argv);
        args.run();
    }

    public void run() {
        out.printf("%d %d", length, pattern);
    }
}

public class SimpleExample {
    StringWriter out;

    @BeforeMethod
    public void setupMain(){
        out=new StringWriter();
        Main.out=new PrintWriter(out);
    }

    @Test
    public void testLongArgs() {
        Main.main("--length", "512", "--pattern", "2");
        assertThat("512 2").isEqualTo(out.toString());
    }

    @Test
    public void testShortArgs() {
        Main.main("-l", "256", "-p", "171");
        assertThat("256 171").isEqualTo(out.toString());
    }

}
