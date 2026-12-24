package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * 通配符规则匹配器：'*' 匹配任意个（含零个）字符，'?' 匹配恰好一个字符，
 * 规则命中当且仅当模式与整个文本匹配（类似 Elasticsearch 的 wildcard 查询）。
 * 命中结果按模式长度降序输出（更具体的规则优先）。
 *
 * Created by htf on 2021/4/20.
 */
public class WildcardRuleMatcher<T extends StringRule> implements StringRuleMatcher<T> {

    protected WildcardDict<T> dict;

    private final boolean ignoreCase;

    public WildcardRuleMatcher() {
        this(false);
    }

    public WildcardRuleMatcher(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    @Override
    public void addRule(T rule) {
        if (this.dict == null) {
            this.dict = new WildcardDict<>(ignoreCase);
        }
        this.dict.addRule(rule);
    }

    @Override
    public void compile() {
        if (this.dict != null) {
            this.dict.compile();
        }
    }

    @Override
    public List<T> match(String matched) {
        if (this.dict == null || matched == null) {
            return Collections.emptyList();
        }
        List<T> result = new ArrayList<>();
        this.dict.search(matched, result::add);
        return result;
    }

    @Override
    public void match(String matched, Consumer<T> matchHandler) {
        if (this.dict == null || matched == null) {
            return;
        }
        this.dict.search(matched, matchHandler);
    }
}
