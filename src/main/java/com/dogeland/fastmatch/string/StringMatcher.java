package com.dogeland.fastmatch.string;

import com.dogeland.fastmatch.Matcher;
import com.dogeland.fastmatch.string.matcher.StringRuleMatcher;
import com.dogeland.fastmatch.string.matcher.StringRuleMatcherBuilder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Created by htf on 2021/3/25.
 */
public class StringMatcher<T extends StringRule> implements Matcher<T, String> {

    private List<StringRuleMatcher<T>> matchers;

    private final boolean ignoreCase;

    private final StringRuleMatcherBuilder matcherBuilder;

    public StringMatcher() {
        this(false, null);
    }

    public StringMatcher(boolean ignoreCase, StringRuleMatcherBuilder matcherBuilder) {
        this.ignoreCase = ignoreCase;
        if (matcherBuilder == null) {
            this.matcherBuilder = new StringRuleMatcherBuilder();
        } else {
            this.matcherBuilder = matcherBuilder;
        }
    }

    @Override
    public void setRules(List<T> rules) {
        List<StringRuleMatcher<T>> matchers = new ArrayList<>(Arrays.asList(null, null, null, null, null));
        for (T rule : rules) {
            StringRule.Type type = rule.getType();
            StringRuleMatcher<T> matcher = matchers.get(type.code());
            if (matcher == null) {
                matchers.set(type.code(), matcherBuilder.build(type, ignoreCase));
                matcher = matchers.get(type.code());
            }
            matcher.addRule(rule);
        }
        for (int i = matchers.size() - 1; i >= 0; i--) {
            if (matchers.get(i) == null) {
                matchers.remove(i);
            } else {
                matchers.get(i).compile();
            }
        }
        List<StringRuleMatcher<T>> oldMatchers = this.matchers;
        this.matchers = matchers;
        if (oldMatchers != null) {
            for (StringRuleMatcher<T> oldMatcher : oldMatchers) {
                if (oldMatcher != null) {
                    oldMatcher.close();
                }
            }
        }
    }

    @Override
    public List<T> match(String matched) {
        List<T> result = new ArrayList<>();
        for (StringRuleMatcher<T> stringRuleMatcher : matchers) {
            result.addAll(stringRuleMatcher.match(matched));
        }
        return result;
    }

    @Override
    public void match(String matched, Consumer<T> matchHandler) {
        for (StringRuleMatcher<T> stringRuleMatcher : matchers) {
            stringRuleMatcher.match(matched, matchHandler);
        }
    }

    public static char lowerCase(char c) {
        if (c >= 'A' && c <= 'Z') {
            return (char) (c - 'A' + 'a');
        }
        return c;
    }
}
