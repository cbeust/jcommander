package test;

import java.util.ArrayList;
import java.util.List;

import org.testng.annotations.Test;

import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;

import static org.assertj.core.api.Assertions.assertThat;

public class QuotedMainTest {
  @Parameter
  List<String> args = new ArrayList<>();
  
  String quoted = "\" \"";

  @Test
  public void testMain() {
    JCommander jc = new JCommander(this);
    jc.parse(quoted);
    assertThat(args.size()).isEqualTo(1);
    assertThat(args.getFirst()).isEqualTo(" ");
  }
  
  public static void main(String[] args) {
    new QuotedMainTest().testMain();
  }
}
