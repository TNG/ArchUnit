/*
 * Copyright 2014-2026 TNG Technology Consulting GmbH
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.tngtech.archunit.core.domain;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.common.base.CharMatcher;
import com.tngtech.archunit.PublicAPI;

import static com.tngtech.archunit.PublicAPI.Usage.ACCESS;
import static java.util.stream.Collectors.toList;

/**
 * Matches packages with a syntax similar to AspectJ. In particular
 * <ul>
 *     <li><b>{@code *}</b> stands for any non-empty sequence of Java identifier characters but not the dot '.', while</li>
 *     <li><b>{@code ..}</b> stands for any sequence of packages, including zero packages.</li>
 * </ul>
 * For example
 * <ul>
 *    <li>{@code "..pack.."} matches {@code a.pack}, {@code a.pack.b} or {@code a.b.pack.c.d},
 *        but not {@code a.packa.b}</li>
 *    <li>{@code "*.pack.*"} matches {@code a.pack.b},
 *        but not {@code a.b.pack.c}</li>
 *    <li>{@code "..*pack*.."} matches {@code a.prepackfix.b},
 *        but not {@code a.prepack.b}</li>
 *    <li>{@code "*.*.pack*.."} matches {@code a.b.packfix.c.d},
 *        but neither {@code a.packfix.b} nor {@code a.b.prepack.d}</li>
 * </ul>
 * <p>
 * You can also use alternations with the <b>{@code |}</b> operator within brackets. For example
 * <ul>
 *    <li>{@code "pack.[a.c|b*].d"} matches {@code pack.a.c.d} or {@code pack.bar.d},
 *        but neither {@code pack.a.d} nor {@code pack.b.c.d}</li>
 * </ul>
 * <p>
 * Furthermore, the use of capturing groups is supported:
 * <ul>
 *     <li><b>{@code (*)}</b> matches any non-empty sequence of Java identifier characters, but not the dot '.', while</li>
 *     <li><b>{@code (**)}</b> matches any sequence including the dot.</li>
 * </ul>
 * For example
 * <ul>
 *     <li>{@code "..service.(*).."} matches {@code a.service.hello.b},
 *         and group 1 would be {@code "hello"}</li>
 *     <li>{@code "..service.(**)"} matches {@code a.service.hello.more},
 *         and group 1 would be {@code "hello.more"}</li>
 *     <li>{@code "my.(*)..service.(**)"} matches {@code my.company.some.service.hello.more},
 *         group 1 would be {@code "company"}, and group 2 would be {@code "hello.more"}</li>
 *     <li>{@code "..service.(a|b*).."} matches {@code a.service.bar.more},
 *         and group 1 would be {@code "bar"}</li>
 * </ul>
 *The segments matched by capturing groups can be retrieved from the result of {@link #match(String)}
 * via {@link Result#getGroup(int)}.
 *
 * @see PackageMatcher#of(String) PackageMatcher.of(packageIdentifier)
 */
@PublicAPI(usage = ACCESS)
public final class PackageMatcher {
    private static final String JAVA_IDENTIFIER_PART = "\\p{javaJavaIdentifierPart}";
    private static final String OPT_LETTERS_AT_START = "(?:^" + JAVA_IDENTIFIER_PART + "*)?";
    private static final String OPT_LETTERS_AT_END = "(?:" + JAVA_IDENTIFIER_PART + "*$)?";
    private static final String ARBITRARY_PACKAGES = "\\.(?:" + JAVA_IDENTIFIER_PART + "+\\.)*";
    private static final String TWO_DOTS_REGEX = String.format("(?:%s%s%s)?", OPT_LETTERS_AT_START, ARBITRARY_PACKAGES, OPT_LETTERS_AT_END);

    private static final String TWO_STAR_CAPTURE_LITERAL = "(**)";
    private static final String TWO_STAR_CAPTURE_REGEX = "(" + JAVA_IDENTIFIER_PART + "+(?:\\." + JAVA_IDENTIFIER_PART + "+)*)";
    static final String TWO_STAR_REGEX_MARKER = "#%#%#";

    private static final Pattern ALTERNATION_BRACKETS_PATTERN = Pattern.compile("\\[(.*?)]");
    private static final Pattern ILLEGAL_ALTERNATION_PATTERN = Pattern.compile("\\[[^|]*]");
    private static final Pattern ILLEGAL_NESTED_GROUP_PATTERN = Pattern.compile(
            nestedGroupRegex('(', ')', '(')
                    + "|" + nestedGroupRegex('(', ')', '[')
                    + "|" + nestedGroupRegex('[', ']', '(')
                    + "|" + nestedGroupRegex('[', ']', '['));

    private static final boolean[] ASCII_JAVA_IDENTIFIER_PART = new boolean[128];

    static {
        for (int i = 0; i < ASCII_JAVA_IDENTIFIER_PART.length; i++) {
            ASCII_JAVA_IDENTIFIER_PART[i] = Character.isJavaIdentifierPart(i);
        }
    }

    private final String packageIdentifier;
    private final MatchKind matchKind;
    private final String primaryLiteral;
    private final String secondaryLiteral;
    private final Pattern packagePattern;

    private PackageMatcher(String packageIdentifier) {
        boolean simple = validate(packageIdentifier);

        this.packageIdentifier = packageIdentifier;
        if (simple) {
            int firstTwoDots = packageIdentifier.indexOf("..");
            if (firstTwoDots < 0) {
                this.matchKind = MatchKind.EXACT;
                this.primaryLiteral = packageIdentifier;
                this.secondaryLiteral = null;
                this.packagePattern = null;
                return;
            }
            int length = packageIdentifier.length();
            int secondTwoDots = packageIdentifier.indexOf("..", firstTwoDots + 2);
            if (secondTwoDots < 0) {
                if (length > 2) {
                    if (firstTwoDots == length - 2) {
                        this.matchKind = MatchKind.PREFIX;
                        this.primaryLiteral = packageIdentifier.substring(0, firstTwoDots);
                        this.secondaryLiteral = null;
                        this.packagePattern = null;
                        return;
                    }
                    if (firstTwoDots == 0) {
                        this.matchKind = MatchKind.SUFFIX;
                        this.primaryLiteral = packageIdentifier.substring(2);
                        this.secondaryLiteral = null;
                        this.packagePattern = null;
                        return;
                    }
                    this.matchKind = MatchKind.PREFIX_SUFFIX;
                    this.primaryLiteral = packageIdentifier.substring(0, firstTwoDots);
                    this.secondaryLiteral = packageIdentifier.substring(firstTwoDots + 2);
                    this.packagePattern = null;
                    return;
                }
            } else if (firstTwoDots == 0 && secondTwoDots == length - 2) {
                this.matchKind = MatchKind.INFIX;
                this.primaryLiteral = packageIdentifier.substring(2, secondTwoDots);
                this.secondaryLiteral = null;
                this.packagePattern = null;
                return;
            }
        }
        this.matchKind = MatchKind.REGEX;
        this.primaryLiteral = null;
        this.secondaryLiteral = null;
        this.packagePattern = Pattern.compile(convertToRegex(packageIdentifier));
    }

    private boolean validate(String packageIdentifier) {
        if (packageIdentifier.contains("...")) {
            throw new IllegalArgumentException("Package Identifier may not contain more than two '.' in a row");
        }
        if (packageIdentifier.indexOf('*') >= 0 && packageIdentifier.replace("(**)", "").contains("**")) {
            throw new IllegalArgumentException("Package Identifier may not contain more than one '*' in a row");
        }
        if (packageIdentifier.contains("(..)")) {
            throw new IllegalArgumentException("Package Identifier does not support capturing via (..), use (**) instead");
        }
        if (packageIdentifier.indexOf('[') >= 0 && ILLEGAL_ALTERNATION_PATTERN.matcher(packageIdentifier).find()) {
            throw new IllegalArgumentException(
                    "Package Identifier does not allow alternation brackets '[]' without specifying any alternative via '|' inside");
        }
        if (packageIdentifier.indexOf('|') >= 0 && containsToplevelAlternation(packageIdentifier)) {
            throw new IllegalArgumentException(
                    "Package Identifier only supports '|' inside of '[]' or '()'");
        }
        if ((packageIdentifier.indexOf('(') >= 0 || packageIdentifier.indexOf('[') >= 0)
                && ILLEGAL_NESTED_GROUP_PATTERN.matcher(packageIdentifier).find()) {
            throw new IllegalArgumentException("Package Identifier does not support nesting '()' or '[]' within other '()' or '[]'");
        }
        return validateCharactersAndCheckSimple(packageIdentifier);
    }

    private boolean containsToplevelAlternation(String packageIdentifier) {
        Stream<String> prefixesBeforeAlternation = IntStream.range(0, packageIdentifier.length())
                .filter(i -> packageIdentifier.charAt(i) == '|')
                .mapToObj(alternationIndex -> packageIdentifier.substring(0, alternationIndex));

        return prefixesBeforeAlternation.anyMatch(beforeAlternation ->
                sameNumberOfOccurrences(beforeAlternation, '(', ')')
                        && sameNumberOfOccurrences(beforeAlternation, '[', ']'));
    }

    private boolean sameNumberOfOccurrences(String string, char first, char second) {
        return CharMatcher.is(first).countIn(string) == CharMatcher.is(second).countIn(string);
    }

    private boolean validateCharactersAndCheckSimple(String packageIdentifier) {
        boolean simple = true;
        for (int i = 0; i < packageIdentifier.length(); i++) {
            char c = packageIdentifier.charAt(i);
            if (c == '.') {
                continue;
            }
            if (c < 128) {
                if (ASCII_JAVA_IDENTIFIER_PART[c]) {
                    continue;
                }
            } else if (Character.isJavaIdentifierPart(c)) {
                if (c == '\u0085') {
                    // '\u0085' (NEL) is both a Java identifier part and a regex '$' line terminator
                    simple = false;
                }
                continue;
            }
            if (!isRegexControlSymbol(c)) {
                throw new IllegalArgumentException(
                        String.format("Package Identifier '%s' may only consist of valid java identifier parts or the symbols '.)(*'",
                                packageIdentifier));
            }
            simple = false;
        }
        return simple;
    }

    private static boolean isRegexControlSymbol(char c) {
        return c == '*' || c == '(' || c == ')' || c == '|' || c == '[' || c == ']';
    }

    private String convertToRegex(String packageIdentifier) {
        String regex = packageIdentifier.replace("$", "\\$"); // '$' is a valid java identifier part, but a regex anchor
        if (regex.indexOf('[') >= 0) {
            regex = ALTERNATION_BRACKETS_PATTERN.matcher(regex).replaceAll("(?:$1)"); // replacing all '[..|..]' with '(?:..|..)'
        }
        return regex
                .replace(TWO_STAR_CAPTURE_LITERAL, TWO_STAR_REGEX_MARKER)
                .replace("*", JAVA_IDENTIFIER_PART + "+")
                .replace(".", "\\.")
                .replace(TWO_STAR_REGEX_MARKER, TWO_STAR_CAPTURE_REGEX)
                .replace("\\.\\.", TWO_DOTS_REGEX);
    }

    /**
     * Creates a new {@link PackageMatcher}
     *
     * @param packageIdentifier The package literal to match against (e.g. {@code 'some*..pk*'} --&gt; {@code 'somewhere.in.some.pkg'})
     * @return {@link PackageMatcher} to match packages against the supplied literal
     * supporting AspectJ syntax
     */
    @PublicAPI(usage = ACCESS)
    public static PackageMatcher of(String packageIdentifier) {
        return new PackageMatcher(packageIdentifier);
    }

    @PublicAPI(usage = ACCESS)
    public boolean matches(String aPackage) {
        switch (matchKind) {
            case EXACT:
                return aPackage.equals(primaryLiteral);
            case PREFIX:
                return matchesPrefix(aPackage, primaryLiteral);
            case SUFFIX:
                return matchesSuffix(aPackage, primaryLiteral);
            case INFIX:
                return matchesInfix(aPackage, primaryLiteral);
            case PREFIX_SUFFIX:
                return matchesPrefixSuffix(aPackage, primaryLiteral, secondaryLiteral);
            case REGEX:
                return packagePattern.matcher(aPackage).matches();
            default:
                throw new AssertionError("Unexpected match kind: " + matchKind);
        }
    }

    /**
     * Returns a matching {@link PackageMatcher.Result Result}
     * against the provided package name. If the package identifier of this {@link PackageMatcher} does not match the
     * given package name, then {@link Optional#empty()} is returned.
     *
     * @param aPackage The package name to match against
     * @return A {@link PackageMatcher.Result Result} if the package name matches,
     * otherwise {@link Optional#empty()}
     */
    @PublicAPI(usage = ACCESS)
    public Optional<Result> match(String aPackage) {
        if (matchKind == MatchKind.REGEX) {
            Matcher matcher = packagePattern.matcher(aPackage);
            return matcher.matches() ? Optional.of(new Result(matcher)) : Optional.empty();
        }
        return matches(aPackage) ? Optional.of(new Result(aPackage)) : Optional.empty();
    }

    private static boolean matchesPrefix(String aPackage, String prefix) {
        if (!aPackage.startsWith(prefix)) {
            return false;
        }
        int prefixLength = prefix.length();
        if (aPackage.length() == prefixLength) {
            return true;
        }
        return aPackage.charAt(prefixLength) == '.'
                && isValidDotSeparatedIdentifiers(aPackage, prefixLength, aPackage.length());
    }

    private static boolean matchesSuffix(String aPackage, String suffix) {
        if (!aPackage.endsWith(suffix)) {
            return false;
        }
        int prefixLength = aPackage.length() - suffix.length();
        if (prefixLength == 0) {
            return true;
        }
        return aPackage.charAt(prefixLength - 1) == '.'
                && isValidDotSeparatedIdentifiers(aPackage, 0, prefixLength);
    }

    private static boolean matchesInfix(String aPackage, String infix) {
        int packageLength = aPackage.length();
        int infixLength = infix.length();
        int searchFrom = 0;
        while (true) {
            int index = aPackage.indexOf(infix, searchFrom);
            if (index < 0) {
                return false;
            }
            int endIndex = index + infixLength;
            boolean validLeftBoundary = index == 0 || aPackage.charAt(index - 1) == '.';
            boolean validRightBoundary = endIndex == packageLength || aPackage.charAt(endIndex) == '.';
            if (validLeftBoundary && validRightBoundary) {
                return isValidDotSeparatedIdentifiers(aPackage, 0, index)
                        && isValidDotSeparatedIdentifiers(aPackage, endIndex, packageLength);
            }
            searchFrom = index + 1;
        }
    }

    private static boolean matchesPrefixSuffix(String aPackage, String prefix, String suffix) {
        int prefixLength = prefix.length();
        int suffixLength = suffix.length();
        int packageLength = aPackage.length();
        if (packageLength < prefixLength + suffixLength
                || !aPackage.startsWith(prefix)
                || !aPackage.endsWith(suffix)) {
            return false;
        }
        int middleEnd = packageLength - suffixLength;
        if (prefixLength == middleEnd) {
            return true;
        }
        return aPackage.charAt(prefixLength) == '.'
                && aPackage.charAt(middleEnd - 1) == '.'
                && isValidDotSeparatedIdentifiers(aPackage, prefixLength, middleEnd);
    }

    private static boolean isValidDotSeparatedIdentifiers(String aPackage, int start, int end) {
        boolean previousWasDot = false;
        int i = start;
        while (i < end) {
            char c = aPackage.charAt(i);
            if (c == '.') {
                if (previousWasDot) {
                    return false;
                }
                previousWasDot = true;
                i++;
            } else if (c < 128) {
                if (!ASCII_JAVA_IDENTIFIER_PART[c]) {
                    return false;
                }
                previousWasDot = false;
                i++;
            } else {
                int codePoint = Character.isHighSurrogate(c) && i + 1 < end ? aPackage.codePointAt(i) : c;
                if (!Character.isJavaIdentifierPart(codePoint)) {
                    return false;
                }
                previousWasDot = false;
                i += Character.charCount(codePoint);
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return "PackageMatcher{" + packageIdentifier + '}';
    }

    private static String nestedGroupRegex(char outerOpeningChar, char outerClosingChar, char nestedOpeningChar) {
        return "\\" + outerOpeningChar + "[^" + outerClosingChar + "]*\\" + nestedOpeningChar;
    }

    private enum MatchKind {
        EXACT,
        PREFIX,
        SUFFIX,
        INFIX,
        PREFIX_SUFFIX,
        REGEX
    }

    @PublicAPI(usage = ACCESS)
    public static final class Result {
        private final Matcher matcher;
        private final String matchedPackage;

        private Result(Matcher matcher) {
            this.matcher = matcher;
            this.matchedPackage = null;
        }

        private Result(String matchedPackage) {
            this.matcher = null;
            this.matchedPackage = matchedPackage;
        }

        @PublicAPI(usage = ACCESS)
        public int getNumberOfGroups() {
            return matcher != null ? matcher.groupCount() : 0;
        }

        /**
         * @param number 1-based number of the capturing group
         * @return The subsequence captured by the given group during the previous match operation.
         * @throws IndexOutOfBoundsException if there is no capturing group in the pattern with the given number.
         */
        @PublicAPI(usage = ACCESS)
        public String getGroup(int number) {
            if (matcher != null) {
                return matcher.group(number);
            }
            if (number == 0) {
                return matchedPackage;
            }
            throw new IndexOutOfBoundsException("No group " + number);
        }
    }

    @PublicAPI(usage = ACCESS)
    public static final Function<Result, List<String>> TO_GROUPS = input ->
            IntStream.rangeClosed(1, input.getNumberOfGroups())
                    .mapToObj(input::getGroup)
                    .collect(toList());
}
