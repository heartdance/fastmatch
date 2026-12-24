package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringRule;

import java.util.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class RegexRuleMatcher<T extends StringRule> implements StringRuleMatcher<T> {

    private final List<Node<T>> rules = new ArrayList<>();

    private final boolean ignoreCase;

    public RegexRuleMatcher() {
        this(false);
    }

    public RegexRuleMatcher(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    @Override
    public void addRule(T rule) {
        rules.add(new Node<>(rule, ignoreCase));
    }

    @Override
    public List<T> match(String matched) {
        List<T> result = new ArrayList<>();
        for (Node<T> rule : rules) {
            if (rule.pattern.matcher(matched).find()) {
                result.add(rule.rule);
            }
        }
        return result;
    }

    @Override
    public void match(String matched, Consumer<T> matchHandler) {
        for (Node<T> rule : rules) {
            if (rule.pattern.matcher(matched).find()) {
                matchHandler.accept(rule.rule);
            }
        }
    }

    private static class Node<T extends StringRule> {
        private final Pattern pattern;
        private final T rule;

        public Node(T rule, boolean ignoreCase) {
            this.rule = rule;
            if (ignoreCase) {
                this.pattern = Pattern.compile(rule.getCompare(), Pattern.CASE_INSENSITIVE);
            } else {
                this.pattern = Pattern.compile(rule.getCompare());
            }
        }
    }
}
