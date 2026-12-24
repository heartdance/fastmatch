package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringMatcher;
import com.dogeland.fastmatch.string.StringRule;

import java.util.*;

/**
 * Created by htf on 2021/3/26.
 */
public class CharacterDict<T extends StringRule> {

    private final boolean ignoreCase;

    private final Map<Character, CharacterNode<T>> nodeMap = new HashMap<>();

    private Map<Character, CharacterNode<T>> tempNodeMap = nodeMap;

    public CharacterDict() {
        this(false);
    }

    public CharacterDict(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    public void next(char c) {
        if (ignoreCase) {
            c = StringMatcher.lowerCase(c);
        }
        CharacterNode<T> containIndex = tempNodeMap.computeIfAbsent(c, k -> new CharacterNode<>());
        if (containIndex.childNodeMap == null) {
            containIndex.childNodeMap = new HashMap<>();
        }
        tempNodeMap = containIndex.childNodeMap;
    }

    public void last(char c, T rule) {
        if (ignoreCase) {
            c = StringMatcher.lowerCase(c);
        }
        CharacterNode<T> containIndex = tempNodeMap.computeIfAbsent(c, k -> new CharacterNode<>());
        containIndex.addRule(rule);
        tempNodeMap = nodeMap;
    }

    public Searcher<T> createSearcher() {
        return new Searcher<>(nodeMap, ignoreCase);
    }

    public static class CharacterNode<T extends StringRule> {
        public Map<Character, CharacterNode<T>> childNodeMap;
        public List<T> rules;

        public void addRule(T rule) {
            if (this.rules == null) {
                this.rules = new ArrayList<>();
            }
            this.rules.add(rule);
        }
    }

    public static class Searcher<T extends StringRule> {
        private final Map<Character, CharacterNode<T>> dict;
        private final boolean ignoreCase;
        private Map<Character, CharacterNode<T>> tempDict;
        private boolean hasNext = true;

        public Searcher(Map<Character, CharacterNode<T>> dict, boolean ignoreCase) {
            this.dict = dict;
            this.ignoreCase = ignoreCase;
            reset();
        }

        public void reset() {
            this.tempDict = dict;
            this.hasNext = true;
        }

        public boolean hasNext() {
            return hasNext;
        }

        public List<T> next(char c) {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            CharacterNode<T> node = tempDict.get(ignoreCase ? StringMatcher.lowerCase(c) : c);
            if (node == null) {
                this.hasNext = false;
                return null;
            }
            if (node.childNodeMap == null) {
                this.hasNext = false;
            } else {
                tempDict = node.childNodeMap;
            }
            return node.rules;
        }
    }
}
