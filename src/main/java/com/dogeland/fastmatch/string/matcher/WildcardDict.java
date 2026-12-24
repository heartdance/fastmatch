package com.dogeland.fastmatch.string.matcher;

import com.dogeland.fastmatch.string.StringMatcher;
import com.dogeland.fastmatch.string.StringRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 通配符规则的字典树实现。
 *
 * <p>模式语义（类似 Elasticsearch 的 wildcard 查询）：
 * <ul>
 *   <li>'*' 匹配任意个（含零个）字符，连续的 '*' 合并为一个；</li>
 *   <li>'?' 匹配恰好一个字符；</li>
 *   <li>其余字符按字面值匹配；</li>
 *   <li>规则命中当且仅当模式与整个文本匹配。</li>
 * </ul>
 *
 * <p>匹配阶段把字典树编译为 NFA 后按字符做状态集合模拟，
 * 时间复杂度 O(文本长度 × 活跃状态数)，不随模式中 '*' 的数量指数增长。
 *
 * <p>命中结果按模式长度降序输出（更具体的规则优先），同长度按字典树构建顺序。
 *
 * Created by htf on 2021/3/26.
 */
public class WildcardDict<T extends StringRule> {

    private static final char[] EMPTY_KEYS = new char[0];
    private static final int[] EMPTY_TARGETS = new int[0];

    private final boolean ignoreCase;

    private final Node<T> root = new Node<>(false, 0);

    private volatile Compiled<T> compiled;

    private final ThreadLocal<Sim> sim = ThreadLocal.withInitial(Sim::new);

    public WildcardDict() {
        this(false);
    }

    public WildcardDict(boolean ignoreCase) {
        this.ignoreCase = ignoreCase;
    }

    /**
     * 插入一条通配符规则。模式为空字符串时规则挂在根节点（仅匹配空文本）。
     */
    public void addRule(T rule) {
        String pattern = rule.getCompare();
        Node<T> node = root;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '*') {
                if (node.star) {
                    continue; // "**" 合并为 "*"
                }
                if (node.asteriskNode == null) {
                    node.asteriskNode = new Node<>(true, node.depth + 1);
                }
                node = node.asteriskNode;
            } else if (c == '?') {
                if (node.questionNode == null) {
                    node.questionNode = new Node<>(false, node.depth + 1);
                }
                node = node.questionNode;
            } else {
                char key = ignoreCase ? StringMatcher.lowerCase(c) : c;
                node = childNode(node, key);
            }
        }
        node.addRule(rule);
        compiled = null;
    }

    private Node<T> childNode(Node<T> node, char key) {
        if (node.childMap == null) {
            node.childMap = new HashMap<>();
        }
        Node<T> child = node.childMap.get(key);
        if (child == null) {
            child = new Node<>(false, node.depth + 1);
            node.childMap.put(key, child);
        }
        return child;
    }

    /**
     * 预编译 NFA。首次 search 时也会自动触发。
     */
    public void compile() {
        if (compiled == null) {
            build();
        }
    }

    public void search(String text, Consumer<T> matchHandler) {
        if (text == null) {
            return;
        }
        Compiled<T> c = compiled;
        if (c == null) {
            c = build();
        }

        Sim s = sim.get();
        s.ensure(c.nodeCount);

        s.beginStep();
        s.add(c, 0);
        s.commit();

        for (int i = 0; i < text.length() && s.ac > 0; i++) {
            char ch = text.charAt(i);
            if (ignoreCase) {
                ch = StringMatcher.lowerCase(ch);
            }
            s.beginStep();
            for (int a = 0; a < s.ac; a++) {
                int node = s.active[a];
                char[] keys = c.literalKeys[node];
                int[] targets = c.literalTargets[node];
                for (int k = 0; k < keys.length; k++) {
                    if (keys[k] == ch) {
                        s.add(c, targets[k]);
                    }
                }
                if (c.questionTarget[node] >= 0) {
                    s.add(c, c.questionTarget[node]);
                }
                if (c.starTarget[node] >= 0) {
                    s.add(c, c.starTarget[node]);
                }
                if (c.star[node]) {
                    s.add(c, node);
                }
            }
            s.commit();
        }

        if (s.ac > 0) {
            report(c, s, matchHandler);
        }
    }

    private void report(Compiled<T> c, Sim s, Consumer<T> matchHandler) {
        int hits = 0;
        for (int a = 0; a < s.ac; a++) {
            int node = s.active[a];
            if (c.rules[node] != null) {
                s.hits[hits++] = node;
            }
        }
        for (int i = 1; i < hits; i++) {
            int node = s.hits[i];
            int d = c.depth[node];
            int j = i - 1;
            while (j >= 0 && c.depth[s.hits[j]] < d) {
                s.hits[j + 1] = s.hits[j];
                j--;
            }
            s.hits[j + 1] = node;
        }
        for (int i = 0; i < hits; i++) {
            for (T rule : c.rules[s.hits[i]]) {
                matchHandler.accept(rule);
            }
        }
    }

    private synchronized Compiled<T> build() {
        Compiled<T> existing = compiled;
        if (existing != null) {
            return existing;
        }

        List<Node<T>> order = new ArrayList<>();
        order.add(root);
        for (int i = 0; i < order.size(); i++) {
            Node<T> node = order.get(i);
            node.id = i;
            if (node.childMap != null) {
                order.addAll(node.childMap.values());
            }
            if (node.questionNode != null) {
                order.add(node.questionNode);
            }
            if (node.asteriskNode != null) {
                order.add(node.asteriskNode);
            }
        }

        int count = order.size();
        char[][] literalKeys = new char[count][];
        int[][] literalTargets = new int[count][];
        int[] questionTarget = new int[count];
        int[] starTarget = new int[count];
        boolean[] star = new boolean[count];
        int[] depth = new int[count];
        List<T>[] rules = newArray(count);

        for (int i = 0; i < count; i++) {
            Node<T> node = order.get(i);
            star[i] = node.star;
            depth[i] = node.depth;
            questionTarget[i] = node.questionNode != null ? node.questionNode.id : -1;
            starTarget[i] = node.asteriskNode != null ? node.asteriskNode.id : -1;
            rules[i] = node.rules;
            if (node.childMap == null || node.childMap.isEmpty()) {
                literalKeys[i] = EMPTY_KEYS;
                literalTargets[i] = EMPTY_TARGETS;
            } else {
                int size = node.childMap.size();
                char[] keys = new char[size];
                int[] targets = new int[size];
                int j = 0;
                for (Map.Entry<Character, Node<T>> entry : node.childMap.entrySet()) {
                    keys[j] = entry.getKey();
                    targets[j] = entry.getValue().id;
                    j++;
                }
                sortByKey(keys, targets);
                literalKeys[i] = keys;
                literalTargets[i] = targets;
            }
        }

        Compiled<T> result = new Compiled<>(count, literalKeys, literalTargets,
                questionTarget, starTarget, star, depth, rules);
        compiled = result;
        return result;
    }

    private static void sortByKey(char[] keys, int[] targets) {
        for (int i = 1; i < keys.length; i++) {
            char key = keys[i];
            int target = targets[i];
            int j = i - 1;
            while (j >= 0 && keys[j] > key) {
                keys[j + 1] = keys[j];
                targets[j + 1] = targets[j];
                j--;
            }
            keys[j + 1] = key;
            targets[j + 1] = target;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends StringRule> List<T>[] newArray(int count) {
        return (List<T>[]) new List<?>[count];
    }

    /**
     * 单线程匹配状态：活跃状态集合的稠密数组 + 世代戳去重，跨次 search 复用。
     */
    private final class Sim {
        private int[] active = new int[0];
        private int[] next = new int[0];
        private int[] mark = new int[0];
        private int[] hits = new int[0];
        private int gen;
        private int ac;
        private int nc;

        private void ensure(int nodeCount) {
            if (mark.length >= nodeCount) {
                return;
            }
            int capacity = Math.max(nodeCount, mark.length * 2);
            active = new int[capacity];
            next = new int[capacity];
            mark = new int[capacity];
            hits = new int[capacity];
            gen = 0;
        }

        private void beginStep() {
            int g = gen + 1;
            if (g < 0) { // 世代溢出，重置标记
                Arrays.fill(mark, 0);
                g = 1;
            }
            gen = g;
            nc = 0;
        }

        /**
         * 将节点加入下一步状态集合，并加入其 '*' 空匹配（epsilon）后继。
         */
        private void add(Compiled<T> c, int node) {
            if (mark[node] != gen) {
                mark[node] = gen;
                next[nc++] = node;
                int target = c.starTarget[node];
                if (target >= 0 && mark[target] != gen) {
                    mark[target] = gen;
                    next[nc++] = target;
                }
            }
        }

        private void commit() {
            int[] swap = active;
            active = next;
            next = swap;
            ac = nc;
        }
    }

    private static final class Node<T extends StringRule> {
        private Map<Character, Node<T>> childMap;
        private Node<T> questionNode;
        private Node<T> asteriskNode;
        private List<T> rules;
        private final boolean star;
        private final int depth;
        private int id;

        private Node(boolean star, int depth) {
            this.star = star;
            this.depth = depth;
        }

        private void addRule(T rule) {
            if (rules == null) {
                rules = new ArrayList<>();
            }
            rules.add(rule);
        }
    }

    private static final class Compiled<T extends StringRule> {
        private final int nodeCount;
        private final char[][] literalKeys;   // 每个节点的字面子节点 key，升序
        private final int[][] literalTargets;
        private final int[] questionTarget;   // 无 '?': -1
        private final int[] starTarget;       // 无 '*': -1
        private final boolean[] star;         // 是否为 '*' 状态（任意字符自环）
        private final int[] depth;            // 模式元素深度，用于命中排序
        private final List<T>[] rules;        // 无规则: null

        private Compiled(int nodeCount, char[][] literalKeys, int[][] literalTargets,
                         int[] questionTarget, int[] starTarget, boolean[] star,
                         int[] depth, List<T>[] rules) {
            this.nodeCount = nodeCount;
            this.literalKeys = literalKeys;
            this.literalTargets = literalTargets;
            this.questionTarget = questionTarget;
            this.starTarget = starTarget;
            this.star = star;
            this.depth = depth;
            this.rules = rules;
        }
    }
}
