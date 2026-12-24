# fastmatch

一套基于规则、简单、高效的匹配方式


### 字符串匹配

支持相等、前缀、后缀、包含、通配符

```java
List<StringRule> rules = new ArrayList<>();
rules.add(new StringRule(StringRule.Type.EQUAL, "i am a test string"));
rules.add(new StringRule(StringRule.Type.START_WITH, "i am"));
rules.add(new StringRule(StringRule.Type.END_WITH, "test string"));
rules.add(new StringRule(StringRule.Type.CONTAIN, "test"));
matcher.setRules(rules);

Matcher<StringRule, String> matcher = new StringMatcher<>();

// 命中所有规则
List<StringRule> matchResult = matcher.match("i am a test string");
```

#### 通配符匹配

支持 `*` 和 `?`：`*` 匹配任意个（含零个）字符，`?` 匹配恰好一个字符，连续的 `*` 等价于一个 `*`。规则命中当且仅当模式与整个文本匹配（类似 Elasticsearch 的 wildcard 查询）；命中结果按模式长度降序返回，更具体的规则优先。

```java
List<StringRule> rules = new ArrayList<>();
rules.add(new StringRule(StringRule.Type.WILDCARD, "order-????-*"));
rules.add(new StringRule(StringRule.Type.WILDCARD, "*@example.com"));
matcher.setRules(rules);

// 命中第一条规则
List<StringRule> matchResult = matcher.match("order-2024-abc");
```

### 范围匹配

支持开闭区间，自动切割、合并重叠项

```java
List<RangeRule<Integer>> rules = new ArrayList<>();
rules.add(new RangeRule<>(Cut.eq(10), Cut.lt(30))); // 规则1
rules.add(new RangeRule<>(Cut.gt(20), Cut.eq(40))); // 规则2
matcher.setRules(rules);

Matcher<RangeRule<Integer>, Integer> matcher = new RangeMatcher<>();

// 命中规则1
List<RangeRule<Integer>> matchResult1 = matcher.match(10);
// 命中规则1、规则2
List<RangeRule<Integer>> matchResult2 = matcher.match(25);
// 命中规则2
List<RangeRule<Integer>> matchResult3 = matcher.match(30);
```
