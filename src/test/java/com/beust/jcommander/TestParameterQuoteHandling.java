package com.beust.jcommander;

import java.util.List;

import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Parameters(separators = "=", commandDescription = "Just for testing quote handling.")
public class TestParameterQuoteHandling {

    @Parameter(names = { "--aParameter" }, description = "A String.")
    public String aParameter = null;

    @Parameter(names = { "--aParameterList"}, description = "A String list.")
    public List<String> aParameterList = null;

    @Test
    public void testParameterHavingQuotes() {
        JCommander jc = new JCommander(this);
        jc.parse("--aParameter=\"X\"");
        assertThat(aParameter).isNotNull();
        // as of JCommander 1.74/75
        assertThat(aParameter).as("Expect \"X\" for JCommander 1.74/75 and more recent").isEqualTo("\"X\"");
    }

    @Test
    public void testParameterListHavingQuotes() {
        JCommander jc = new JCommander(this);
        jc.parse("--aParameterList=\"X,Y\"");
        assertThat(aParameterList).isNotNull();
        assertThat(aParameterList.size()).isEqualTo(2);
        assertThat(aParameterList.getFirst()).isEqualTo("\"X");
        assertThat(aParameterList.get(1)).isEqualTo("Y\"");
    }
}