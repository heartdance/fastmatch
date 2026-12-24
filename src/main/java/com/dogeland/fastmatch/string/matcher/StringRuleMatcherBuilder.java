package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringRule;

public class StringRuleMatcherBuilder {

    public <T extends StringRule> StringRuleMatcher<T> build(StringRule.Type type, boolean ignoreCase) {
        switch (type) {
            case EQUAL:
                return buildEqualMatcher(ignoreCase);
            case CONTAIN:
                return buildContainMatcher(ignoreCase);
            case START_WITH:
                return buildStartWithMatcher(ignoreCase);
            case END_WITH:
                return buildEndWithMatcher(ignoreCase);
            case WILDCARD:
                return buildWildcardMatcher(ignoreCase);
            case REGEX:
                return buildRegexMatcher(ignoreCase);
        }
        throw new IllegalArgumentException();
    }

    public <T extends StringRule> StringRuleMatcher<T> buildEqualMatcher(boolean ignoreCase) {
        return new EqualRuleMatcher<>(ignoreCase);
    }

    public <T extends StringRule> StringRuleMatcher<T> buildContainMatcher(boolean ignoreCase) {
        return new ContainRuleMatcher<>(ignoreCase);
    }

    public <T extends StringRule> StringRuleMatcher<T> buildStartWithMatcher(boolean ignoreCase) {
        return new StartWithRuleMatcher<>(ignoreCase);
    }

    public <T extends StringRule> StringRuleMatcher<T> buildEndWithMatcher(boolean ignoreCase) {
        return new EndWithRuleMatcher<>(ignoreCase);
    }

    public <T extends StringRule> StringRuleMatcher<T> buildWildcardMatcher(boolean ignoreCase) {
        return new WildcardRuleMatcher<>(ignoreCase);
    }

    public <T extends StringRule> StringRuleMatcher<T> buildRegexMatcher(boolean ignoreCase) {
        return new RegexRuleMatcher<>(ignoreCase);
    }
}
