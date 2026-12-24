package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringRule;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Tests for {@link WildcardRuleMatcher}
 *
 * Created by htf on 2021/4/20.
 */
public class WildcardRuleMatcherTest {

    private final WildcardRuleMatcher<StringRule> matcher = new WildcardRuleMatcher<>();

    @Test
    public void testNoRule() {
        List<StringRule> result = matcher.match("test");
        Assert.assertEquals(0, result.size());
    }

    @Test
    public void testOneRule() {
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, "the ** is ?");
        matcher.addRule(rule);

        List<StringRule> result = matcher.match("the letter is a");
        Assert.assertEquals(1, result.size());
        Assert.assertEquals(rule, result.get(0));

        result = matcher.match("the  is b");
        Assert.assertEquals(1, result.size());
        Assert.assertEquals(rule, result.get(0));

        result = matcher.match("letter is a");
        Assert.assertEquals(0, result.size());

        result = matcher.match("the letter is ");
        Assert.assertEquals(0, result.size());
    }

    @Test
    public void testOneMoreRule() {
        StringRule rule1 = new StringRule(StringRule.Type.WILDCARD, "the * is ?");
        StringRule rule2 = new StringRule(StringRule.Type.WILDCARD, "the letter is a");
        StringRule rule3 = new StringRule(StringRule.Type.WILDCARD, "*");
        matcher.addRule(rule1);
        matcher.addRule(rule2);
        matcher.addRule(rule3);

        List<StringRule> result = matcher.match("the letter is a");
        Assert.assertEquals(3, result.size());
        Assert.assertEquals(rule2, result.get(0));
        Assert.assertEquals(rule1, result.get(1));
        Assert.assertEquals(rule3, result.get(2));
    }

    @Test
    public void testSameRule() {
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, "test");
        matcher.addRule(rule);
        matcher.addRule(rule);

        List<StringRule> result = matcher.match("test");
        Assert.assertEquals(2, result.size());
        Assert.assertEquals(rule, result.get(0));
        Assert.assertEquals(rule, result.get(1));

        result = matcher.match("test1");
        Assert.assertEquals(0, result.size());

        result = matcher.match("1test");
        Assert.assertEquals(0, result.size());
    }

    @Test
    public void testFullMatch() {
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, "ab");
        matcher.addRule(rule);

        Assert.assertEquals(1, matcher.match("ab").size());
        Assert.assertEquals(0, matcher.match("xab").size());
        Assert.assertEquals(0, matcher.match("abx").size());
        Assert.assertEquals(0, matcher.match("xabx").size());
    }

    @Test
    public void testLiteralContiguity() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, "the ?"));
        Assert.assertEquals(1, matcher.match("the x").size());
        // 字面字符之间不允许跳过其他字符
        Assert.assertEquals(0, matcher.match("the letter is a").size());
        Assert.assertEquals(0, matcher.match("txhexex").size());
    }

    @Test
    public void testQuestionMark() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, "a?c"));
        Assert.assertEquals(1, matcher.match("abc").size());
        Assert.assertEquals(1, matcher.match("axc").size());
        Assert.assertEquals(0, matcher.match("ac").size());
        Assert.assertEquals(0, matcher.match("abbc").size());
        Assert.assertEquals(0, matcher.match("abcd").size());
    }

    @Test
    public void testStar() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, "a*b"));
        Assert.assertEquals(1, matcher.match("ab").size());
        Assert.assertEquals(1, matcher.match("axxxb").size());
        Assert.assertEquals(0, matcher.match("abx").size());
        Assert.assertEquals(0, matcher.match("xab").size());
        Assert.assertEquals(0, matcher.match("a").size());
    }

    @Test
    public void testLeadingAndTrailingStar() {
        StringRule leading = new StringRule(StringRule.Type.WILDCARD, "*bc");
        StringRule trailing = new StringRule(StringRule.Type.WILDCARD, "ab*");
        matcher.addRule(leading);
        matcher.addRule(trailing);

        List<StringRule> result = matcher.match("abc");
        Assert.assertEquals(2, result.size());
        Assert.assertTrue(result.contains(leading));
        Assert.assertTrue(result.contains(trailing));

        Assert.assertEquals(1, matcher.match("xbc").size());
        Assert.assertEquals(1, matcher.match("abx").size());
        Assert.assertEquals(0, matcher.match("xbd").size());
    }

    @Test
    public void testDoubleStarCollapse() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, "a**b"));
        Assert.assertEquals(1, matcher.match("ab").size());
        Assert.assertEquals(1, matcher.match("axb").size());
        Assert.assertEquals(1, matcher.match("axxxxb").size());
        Assert.assertEquals(0, matcher.match("axbx").size());
    }

    @Test
    public void testEmptyText() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, "*"));
        Assert.assertEquals(1, matcher.match("").size());

        WildcardRuleMatcher<StringRule> question = new WildcardRuleMatcher<>();
        question.addRule(new StringRule(StringRule.Type.WILDCARD, "?"));
        Assert.assertEquals(0, question.match("").size());
    }

    @Test
    public void testEmptyPattern() {
        matcher.addRule(new StringRule(StringRule.Type.WILDCARD, ""));
        Assert.assertEquals(1, matcher.match("").size());
        Assert.assertEquals(0, matcher.match("a").size());
    }

    @Test
    public void testIgnoreCase() {
        WildcardRuleMatcher<StringRule> caseInsensitive = new WildcardRuleMatcher<>(true);
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, "The * End");
        caseInsensitive.addRule(rule);

        Assert.assertEquals(1, caseInsensitive.match("the middle end").size());
        Assert.assertEquals(1, caseInsensitive.match("THE MIDDLE END").size());
        Assert.assertEquals(0, caseInsensitive.match("the middle").size());

        WildcardRuleMatcher<StringRule> caseSensitive = new WildcardRuleMatcher<>(false);
        caseSensitive.addRule(rule);
        Assert.assertEquals(0, caseSensitive.match("the middle end").size());
        Assert.assertEquals(1, caseSensitive.match("The middle End").size());
    }

    @Test
    public void testRulePrefixes() {
        StringRule shortRule = new StringRule(StringRule.Type.WILDCARD, "ab");
        StringRule longRule = new StringRule(StringRule.Type.WILDCARD, "abc");
        matcher.addRule(shortRule);
        matcher.addRule(longRule);

        List<StringRule> result = matcher.match("ab");
        Assert.assertEquals(1, result.size());
        Assert.assertEquals(shortRule, result.get(0));

        result = matcher.match("abc");
        Assert.assertEquals(1, result.size());
        Assert.assertEquals(longRule, result.get(0));
    }

    @Test
    public void testResultOrderMostSpecificFirst() {
        StringRule any = new StringRule(StringRule.Type.WILDCARD, "*");
        StringRule middle = new StringRule(StringRule.Type.WILDCARD, "*ab*");
        StringRule twoStars = new StringRule(StringRule.Type.WILDCARD, "*b*b*");
        matcher.addRule(any);
        matcher.addRule(middle);
        matcher.addRule(twoStars);

        List<StringRule> result = matcher.match("abab");
        Assert.assertEquals(3, result.size());
        Assert.assertEquals(twoStars, result.get(0));
        Assert.assertEquals(middle, result.get(1));
        Assert.assertEquals(any, result.get(2));
    }

    @Test
    public void testMatchHandler() {
        StringRule rule1 = new StringRule(StringRule.Type.WILDCARD, "the * is ?");
        StringRule rule2 = new StringRule(StringRule.Type.WILDCARD, "the letter is a");
        matcher.addRule(rule1);
        matcher.addRule(rule2);

        List<StringRule> collected = new ArrayList<>();
        matcher.match("the letter is a", collected::add);

        Assert.assertEquals(matcher.match("the letter is a"), collected);
    }

    @Test(timeout = 10000)
    public void testStarHeavyPerformance() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 60; i++) {
            sb.append("abcdefgh");
        }
        String text = sb.toString();
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, "*a*b*c*d*e*");
        matcher.addRule(rule);

        long start = System.currentTimeMillis();
        List<StringRule> result = matcher.match(text);
        long cost = System.currentTimeMillis() - start;

        Assert.assertEquals(1, result.size());
        Assert.assertTrue("cost=" + cost + "ms", cost < 1000);
    }

    @Test(timeout = 10000)
    public void testManyStarsPerformance() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            sb.append("*a");
        }
        StringRule rule = new StringRule(StringRule.Type.WILDCARD, sb.toString());
        matcher.addRule(rule);

        StringBuilder textBuilder = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            textBuilder.append('x');
            textBuilder.append('a');
        }
        List<StringRule> result = matcher.match(textBuilder.toString());
        Assert.assertEquals(1, result.size());
    }
}
