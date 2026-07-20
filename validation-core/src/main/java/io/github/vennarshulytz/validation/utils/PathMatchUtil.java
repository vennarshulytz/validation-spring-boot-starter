package io.github.vennarshulytz.validation.utils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 路径匹配工具类
 *
 * @author vennarshulytz
 * @since 1.0.0
 */
public final class PathMatchUtil {

    private PathMatchUtil() {
    }

    public static boolean match(String candidate, String pattern) {
        return compile(pattern).matches(candidate);
    }

    public static CompiledPath compile(String pattern) {
        return new CompiledPath(pattern);
    }

    public static final class CompiledPath {
        private final String pattern;
        private final List<Segment> segments;

        private CompiledPath(String pattern) {
            this.pattern = pattern;
            this.segments = parsePattern(pattern);
        }

        public boolean matches(String candidate) {
            if (candidate == null || pattern == null) {
                return false;
            }
            return matchSegments(candidate, segments);
        }

        public String getPattern() {
            return pattern;
        }
    }

    private static List<Segment> parsePattern(String pattern) {
        if (pattern == null) {
            return Collections.emptyList();
        }
        int pi = 0;
        int plen = pattern.length();
        List<Segment> segments = new ArrayList<>();

        while (pi < plen) {
            int nameStart = pi;
            while (pi < plen && pattern.charAt(pi) != '.' && pattern.charAt(pi) != '[') {
                pi++;
            }
            String name = pattern.substring(nameStart, pi);

            List<String> indexes = new ArrayList<>();
            while (pi < plen && pattern.charAt(pi) == '[') {
                int close = findCloseBracket(pattern, pi);
                indexes.add(pattern.substring(pi + 1, close));
                pi = close + 1;
            }

            segments.add(new Segment(name, indexes));
            if (pi < plen && pattern.charAt(pi) == '.') {
                pi++;
            }
        }
        return Collections.unmodifiableList(segments);
    }

    private static boolean matchSegments(String candidate, List<Segment> patternSegments) {
        int ci = 0;
        int clen = candidate.length();

        for (Segment segment : patternSegments) {
            if (ci >= clen) {
                return false;
            }

            int cNameStart = ci;
            while (ci < clen && candidate.charAt(ci) != '.' && candidate.charAt(ci) != '[') {
                ci++;
            }
            int cNameEnd = ci;

            if (!regionEquals(candidate, cNameStart, cNameEnd,
                    segment.name, 0, segment.name.length())) {
                return false;
            }

            // 2. pattern 中的 [] 必须被满足
            for (String index : segment.indexes) {
                if (ci >= clen || candidate.charAt(ci) != '[') {
                    return false;
                }

                int cClose = findCloseBracket(candidate, ci);

                if (!regionEquals(candidate, ci + 1, cClose,
                        index, 0, index.length())) {
                    return false;
                }

                ci = cClose + 1;
            }

            // 3. candidate 可以有多余的 []
            while (ci < clen && candidate.charAt(ci) == '[') {
                ci = findCloseBracket(candidate, ci) + 1;
            }

            // 4. 段结束处理
            if (ci < clen) {
                if (ci < clen && candidate.charAt(ci) == '.') {
                    ci++;
                } else {
                    return false;
                }
            }
        }

        // 5. candidate 不能再有新的段
        while (ci < clen && candidate.charAt(ci) == '[') {
            ci = findCloseBracket(candidate, ci) + 1;
        }

        return ci == clen;
    }

    private static final class Segment {
        private final String name;
        private final List<String> indexes;

        private Segment(String name, List<String> indexes) {
            this.name = name;
            this.indexes = Collections.unmodifiableList(indexes);
        }
    }

    private static int findCloseBracket(String s, int openIndex) {
        int i = openIndex + 1;
        while (i < s.length() && s.charAt(i) != ']') {
            i++;
        }
        return i;
    }

    private static boolean regionEquals(
            String s1, int s1Start, int s1End,
            String s2, int s2Start, int s2End) {

        int len = s1End - s1Start;
        if (len != s2End - s2Start) {
            return false;
        }
        for (int i = 0; i < len; i++) {
            if (s1.charAt(s1Start + i) != s2.charAt(s2Start + i)) {
                return false;
            }
        }
        return true;
    }
}
