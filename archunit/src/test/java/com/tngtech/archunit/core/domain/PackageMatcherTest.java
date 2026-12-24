package com.tngtech.archunit.core.domain;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.tngtech.archunit.core.domain.PackageMatcher.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static com.tngtech.archunit.core.domain.PackageMatcher.TO_GROUPS;
import static com.tngtech.archunit.testutil.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class PackageMatcherTest {

    @ParameterizedTest
    @CsvSource(delimiter = ',', ignoreLeadingAndTrailingWhitespace = true, value = {
            "some.arbitrary.pkg , some.arbitrary.pkg             , true",
            "some.arbitrary.pkg , some.thing.different           , false",
            "some..pkg          , some.arbitrary.pkg             , true",
            "some..middle..pkg  , some.arbitrary.middle.more.pkg , true",
            "*..pkg             , some.arbitrary.pkg             , true",
            "some..*            , some.arbitrary.pkg             , true",
            "*..pkg             , some.arbitrary.pkg.toomuch     , false",
            "toomuch.some..*    , some.arbitrary.pkg             , false",
            "*..wrong           , some.arbitrary.pkg             , false",
            "some..*            , wrong.arbitrary.pkg            , false",
            "..some             , some                           , true",
            "some..             , some                           , true",
            "*..some            , some                           , false",
            "some..*            , some                           , false",
            "..some             , asome                          , false",
            "some..             , somea                          , false",
            "*.*.*              , wrong.arbitrary.pkg            , true",
            "*.*.*              , wrong.arbitrary.pkg.toomuch    , false",
            "some.arbi*.pk*..   , some.arbitrary.pkg.whatever    , true",
            "some.arbi*..       , some.brbitrary.pkg             , false",
            "some.*rary.*kg..   , some.arbitrary.pkg.whatever    , true",
            "some.*rary..       , some.arbitrarz.pkg             , false",
            "some.pkg           , someepkg                       , false",
            "..pkg..            , some.random.pkg.maybe.anywhere , true",
            "..p..              , s.r.p.m.a                      , true",
            "*..pkg..*          , some.random.pkg.maybe.anywhere , true",
            "*..p..*            , s.r.p.m.a                      , true",
            "..[a|b|c].pk*..    , some.a.pkg.whatever            , true",
            "..[b|c].pk*..      , some.a.pkg.whatever            , false",
            "..[a|b*].pk*..     , some.bitrary.pkg.whatever      , true",
            "..[a|b*].pk*..     , some.a.pkg.whatever            , true",
            "..[a|b*].pk*..     , some.arbitrary.pkg.whatever    , false",
            "..[*c*|*d*].pk*..  , some.anydinside.pkg.whatever   , true",
            "..[*c*|*d*].pk*..  , some.nofit.pkg.whatever        , false",
            "some.*.pkg         , some.übersicht.pkg             , true",
            "some..pkg          , some.übersicht.pkg             , true",
            "..pkg              , über.pkg                       , true",
            "some..             , some.übersicht                 , true",
            "some.*.pkg         , some.$¢€.pkg                   , true",
            "some..pkg          , some.a$b.€.pkg                 , true",
            "..pkg              , $.pkg                          , true",
            "some..             , some.€                         , true",
            "some.a$b           , some.a$b                       , true",
            "$..                , $.pkg                          , true",
            "..[a$|b].pkg       , some.a$.pkg                    , true",
            "some.pkg$          , some.pkg                       , false",
    })
    public void match(String matcher, String target, boolean matches) {
        assertThat(PackageMatcher.of(matcher).matches(target))
                .as("package matches")
                .isEqualTo(matches);
    }

    @ParameterizedTest
    @CsvSource(delimiter = ',', ignoreLeadingAndTrailingWhitespace = true, nullValues = "null", value = {
            "some.(*).pkg , some.arbitrary.pkg , arbitrary",
            "some.arb(*)ry.pkg , some.arbitrary.pkg , itra",
            "some.arb(*)ry.pkg , some.arbit.rary.pkg , null",
            "some.(*).matches.(*).pkg , some.first.matches.second.pkg , first:second",
            "(*).matches.(*) , start.matches.end , start:end",
            "(*).(*).(*).(*) , a.b.c.d , a:b:c:d",
            "(*) , some , some",
            "some.(*).pkg , some.in.between.pkg , null",
            "some.(**).pkg , some.in.between.pkg , in.between",
            "some.(**).pkg.(*) , some.in.between.pkg.addon , in.between:addon",
            "some(**)pkg , somerandom.in.between.longpkg , random.in.between.long",
            "some.(**).pkg , somer.in.between.pkg , null",
            "some.(**).pkg , some.in.between.gpkg , null",
            "so(*)me.(**)pkg.an(*).more , soinfme.in.between.gpkg.and.more , inf:in.between.g:d",
            "so(*)me.(**)pkg.an(*).more , soinfme.in.between.gpkg.an.more , null",
            "so(**)me , some , null",
            "so(*)me , some , null",
            "(**)so , awe.some.aso , awe.some.a",
            "so(**) , soan.some.we , an.some.we",
            "..(a|b).pk*.(c|d).. , some.a.pkg.d.whatever , a:d",
            "..(a|b).[p|*g].(c|d).. , some.a.pkg.d.whatever , a:d",
            "..[a|b|c].pk*.(c|d).. , some.c.pkg.d.whatever , d",
            "..(a|b*|cd).pk*.(**).end , some.bitrary.pkg.in.between.end, bitrary:in.between",
            "..(a.b|c.d).pk* , some.a.b.pkg , a.b",
            "..[application|domain.*|infrastructure].(*).. , com.example.application.a.http , a",
            "..[application|domain.*|infrastructure].(*).. , com.example.domain.api.a , a",
            "..[application|domain.*|infrastructure].(*).. , com.example.domain.logic.a , a",
            "..[application|domain.*|infrastructure].(*).. , com.example.infrastructure.a.file , a",
            "some.(*).pkg , some.übersicht.pkg , übersicht",
            "some.(**) , some.übersicht.änderungen , übersicht.änderungen",
            "some.(*).pkg , some.€uro.pkg , €uro",
            "some.(**) , some.a$b.€ , a$b.€"
    })
    public void capture_groups(String matcher, String target, String groupString) {
        Optional<Result> match = PackageMatcher.of(matcher).match(target);
        assertThat(match.isPresent())
                .as("'%s' matching '%s'", matcher, target)
                .isEqualTo(groupString != null);

        match.ifPresent(result -> {
            String[] groups = groupString.split(":");
            for (int i = 0; i < groups.length; i++) {
                assertThat(result.getGroup(i + 1))
                        .as("group number %d matches when matching '%s' against '%s'", i + 1, matcher, target)
                        .isEqualTo(groups[i]);
            }
            assertThatThrownBy(() -> result.getGroup(-1))
                    .isInstanceOf(IndexOutOfBoundsException.class);
            assertThatThrownBy(() -> result.getGroup(groups.length + 1))
                    .isInstanceOf(IndexOutOfBoundsException.class);
        });
    }

    @Test
    public void should_reject_more_than_two_dots_in_a_row() {
        assertThatThrownBy(() -> PackageMatcher.of("some...pkg"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier may not contain more than two '.' in a row");
    }

    @Test
    public void should_reject_more_than_one_star_in_a_row() {
        assertThatThrownBy(() -> PackageMatcher.of("some**package"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier may not contain more than one '*' in a row");
    }

    @Test
    public void should_reject_capturing_with_two_dots() {
        assertThatThrownBy(() -> PackageMatcher.of("some.(..).package"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier does not support capturing via (..), use (**) instead");
    }

    @Test
    public void should_reject_non_alternating_alternatives() {
        assertThatThrownBy(() -> PackageMatcher.of("some.[nonalternating].package"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier does not allow alternation brackets '[]' without specifying any alternative via '|' inside");
    }

    @Test
    public void should_reject_toplevel_alternations() {
        assertThatThrownBy(() -> PackageMatcher.of("some.pkg|other.pkg"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier only supports '|' inside of '[]' or '()'");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "some.(pkg.(other).pkg)..",
            "some.(pkg.[a|b].pkg)..",
            "some.[inside.(pkg).it|other.(pkg).it].pkg",
            "some.[inside.[a|b].it|other].pkg"
    })
    void reject_nesting_of_groups(String packageIdentifier) {
        assertThatThrownBy(() -> PackageMatcher.of(packageIdentifier))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier does not support nesting '()' or '[]' within other '()' or '[]'");
    }

    @Test
    public void should_reject_illegal_characters() {
        String illegalPackageIdentifier = "some" + PackageMatcher.TWO_STAR_REGEX_MARKER + "package";

        assertThatThrownBy(() -> PackageMatcher.of(illegalPackageIdentifier))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier '%s' may only consist of valid java identifier parts or the symbols '.)(*'", illegalPackageIdentifier);
    }

    @Test
    public void transform_match_to_groups() {
        Optional<Result> result = PackageMatcher.of("com.(*)..service.(**)")
                .match("com.mycompany.some.service.special.name");

        assertThat(result.map(TO_GROUPS).get()).contains("mycompany", "special.name");
    }

    @Test
    public void transform_mismatch_to_absent() {
        Optional<Result> result = PackageMatcher.of("com.(*)..").match("mycompany");

        assertThat(result).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = ',', ignoreLeadingAndTrailingWhitespace = true, value = {
            "com.foo      , com.foo                , true",
            "com.foo      , com.foo.bar            , false",
            "com.foo..    , com.foo                , true",
            "com.foo..    , com.foo.               , true",
            "com.foo..    , com.foo.bar            , true",
            "com.foo..    , com.foo.bar.           , true",
            "com.foo..    , com.foo.bar.baz        , true",
            "com.foo..    , com.foob               , false",
            "com.foo..    , com.foo..bar           , false",
            "com.foo..    , com.foo.bar..          , false",
            "com.foo..    , com.foo.bar-baz        , false",
            "com.foo..    , com.foo/bar            , false",
            "com.foo..    , com.foo.bar baz        , false",
            "com.foo$..   , com.foo$.bar           , true",
            "com.foo$..   , com.foo.bar            , false",
            "..foo        , foo                    , true",
            "..foo        , .foo                   , true",
            "..foo        , .bar.foo               , true",
            "..foo        , a.b.foo                , true",
            "..foo        , afoo                   , false",
            "..foo        , a..foo                 , false",
            "..foo        , ..foo                  , false",
            "..foo        , a-b.foo                , false",
            "..foo        , a b.foo                , false",
            "..foo..      , foo                    , true",
            "..foo..      , .foo.                  , true",
            "..foo..      , a.foo.b                , true",
            "..foo..      , fooa.foo               , true",
            "..foo..      , foo.afoo               , true",
            "..foo..      , afoo.b                 , false",
            "..foo..      , a.foob                 , false",
            "..foo..      , a..foo.b               , false",
            "..foo..      , a.foo..b               , false",
            "..foo..      , a-b.foo.c              , false",
            "..foo..      , a.foo.b-c              , false",
            "..a.b..      , x.a.b.y                , true",
            "..a.b..      , x.a.b                  , true",
            "..a.b..      , a.b.y                  , true",
            "..a.b..      , x.ab.y                 , false",
            "com..foo     , comfoo                 , true",
            "com..foo     , com.foo                , true",
            "com..foo     , com.a.b.foo            , true",
            "com..foo     , com..foo               , false",
            "com..foo     , com.a..foo             , false",
            "com..foo     , com.a-b.foo            , false",
            "com..foo     , com.afoo               , false",
            "com..foo     , coma.foo               , false",
            "ab..ba       , aba                    , false",
            "ab..ba       , abba                   , true",
            "ab..ba       , ab.ba                  , true",
            "a..a         , a                      , false",
            "a..a         , aa                     , true",
            "a..a         , a.a                    , true",
            "a.b..b.a     , a.b.a                  , false",
            "a.b..b.a     , a.bb.a                 , true",
            "a.b..b.a     , a.b.b.a                , true",
            "..a..        , ba.a.a                 , true",
            "..a..        , ba.a.ab                , true",
            "..a..        , x.a!.a.y               , false",
            "..a..        , .a.a.                  , true",
            "..a..        , a.a                    , true",
            "..a.a..      , ba.a.a                 , true",
            "..a.a..      , ba.a.ab                , false",
            "..a.a..      , x.a!.a.y               , false",
            "..a.a..      , .a.a.                  , true",
            "..a.a..      , a.a                    , true",
            "..           , .                      , true",
            "..           , a.b                    , true",
            "..           , a                      , false",
            "..           , ..                     , false",
            ".            , .                      , true",
            ".            , ..                     , false",
            ".a           , .a                     , true",
            "a.           , a.                     , true",
    })
    void edge_case_matches(String matcher, String target, boolean matches) {
        assertThat(PackageMatcher.of(matcher).matches(target))
                .as("'%s' matching '%s'", matcher, target)
                .isEqualTo(matches);
    }

    @Test
    void empty_string_and_unicode_and_control_char_edge_cases() {
        assertThat(PackageMatcher.of("").matches("")).isTrue();
        assertThat(PackageMatcher.of("").matches("a")).isFalse();
        assertThat(PackageMatcher.of("..").matches("")).isTrue();
        assertThat(PackageMatcher.of("com.foo..").matches("")).isFalse();
        assertThat(PackageMatcher.of("..foo").matches("")).isFalse();
        assertThat(PackageMatcher.of("..foo..").matches("")).isFalse();
        assertThat(PackageMatcher.of("com..foo").matches("")).isFalse();

        // Supplementary Unicode Java identifier code points (U+1D400 MATHEMATICAL BOLD CAPITAL A)
        String suppId = new String(Character.toChars(0x1D400));
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo." + suppId)).isTrue();
        assertThat(PackageMatcher.of("..foo").matches(suppId + ".foo")).isTrue();
        assertThat(PackageMatcher.of("..foo..").matches(suppId + ".foo." + suppId)).isTrue();
        assertThat(PackageMatcher.of("com..foo").matches("com." + suppId + ".foo")).isTrue();

        // Unpaired surrogates and non-identifier supplementary code points are not Java identifier parts
        String nonIdSupp = new String(Character.toChars(0x1F600));
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.\uD800")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.\uD800a")).isFalse();
        assertThat(PackageMatcher.of("..foo").matches("\uD800.foo")).isFalse();
        assertThat(PackageMatcher.of("..foo..").matches("a.foo.\uDC00")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo." + nonIdSupp)).isFalse();
        assertThat(PackageMatcher.of("..foo").matches(nonIdSupp + ".foo")).isFalse();

        // Newlines, all Java regex '$' line terminators, and NEL (\u0085) edge cases
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.bar\n")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo\n")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.bar\r")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.bar\r\n")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.\u2028")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.\u2029")).isFalse();
        assertThat(PackageMatcher.of("com.foo..").matches("com.foo.\u0085")).isTrue();
        assertThat(PackageMatcher.of("..\u0085").matches(".a\u0085")).isTrue();
        assertThat(PackageMatcher.of("a..\u0085").matches("a.b\u0085")).isTrue();
        assertThat(PackageMatcher.of("..\u0085..").matches("a.\u0085.b")).isTrue();
        assertThat(PackageMatcher.of("\u0085..").matches("\u0085.a")).isTrue();
    }

    @Test
    void validation_guard_edge_cases() {
        assertThatThrownBy(() -> PackageMatcher.of(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> PackageMatcher.of("(**).a**b"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier may not contain more than one '*' in a row");
        assertThatThrownBy(() -> PackageMatcher.of("[]"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Package Identifier does not allow alternation brackets '[]' without specifying any alternative via '|' inside");
    }

    @ParameterizedTest
    @CsvSource(delimiter = ',', ignoreLeadingAndTrailingWhitespace = true, value = {
            "com.foo  , com.foo         , com.bar",
            "com.foo.., com.foo.bar.baz , org.foo.bar",
            "..foo    , a.b.foo         , a.b.bar",
            "..foo..  , a.foo.b         , a.bar.b",
            "com..foo , com.a.b.foo     , com.a.b.bar",
            "..       , a.b             , a",
            "a..b..   , a.x.b.y         , x.a.b.y",
            "..a..b   , x.a.y.b         , a.b.y",
    })
    void match_result_without_capturing_groups(String pattern, String matchingTarget, String nonMatchingTarget) {
        PackageMatcher matcher = PackageMatcher.of(pattern);

        assertThat(matcher.toString()).isEqualTo("PackageMatcher{" + pattern + "}");
        assertThat(matcher.match(nonMatchingTarget)).isEmpty();

        Optional<Result> resultOptional = matcher.match(matchingTarget);
        assertThat(resultOptional).isPresent();
        Result result = resultOptional.get();
        assertThat(result.getNumberOfGroups()).isEqualTo(0);
        assertThat(result.getGroup(0)).isEqualTo(matchingTarget);
        assertThat(TO_GROUPS.apply(result)).isEmpty();
        assertThatThrownBy(() -> result.getGroup(-1))
                .isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> result.getGroup(1))
                .isInstanceOf(IndexOutOfBoundsException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"com.foo", "com.foo..", "..foo", "..foo..", "com..foo", ".."})
    void null_target_throws_null_pointer_exception(String pattern) {
        PackageMatcher matcher = PackageMatcher.of(pattern);

        assertThatThrownBy(() -> matcher.matches(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> matcher.match(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void fast_path_is_equivalent_to_reference_regex_across_edge_cases() {
        String[] patterns = {
                "", ".", ".a", "a.", "com.foo", "com.a$b", "com.übersicht",
                "com.foo..", ".foo..", "a..", "$..", "com.a$b..", "\u0085..",
                "..foo", "..foo.", "..a.b", "..$", "..a$b", "..\u0085",
                "..foo..", "..a..", "..a.b..", "..a.a..", "..$..", "..übersicht..", "..\u0085..",
                "com..foo", ".a..b.", "a..b", "a$..$b", "ab..ba", "a..a", "a.b..b.a", "a..\u0085",
                "..", "a..b..c", "..a..b..", "a..b..", "..a..b"
        };
        String suppId = new String(Character.toChars(0x1D400));
        String nonIdSupp = new String(Character.toChars(0x1F600));
        String[] targets = {
                "", ".", "..", "...", ".a", "a.", ".a.", "..a", "a..", "a..b",
                "com.foo", "com.foo.", "com.foo.bar", "com.foo.bar.", "com.foob", "com.foo..bar",
                "com.foo.bar-baz", "com.foo.bar baz", "com/foo/bar", "com.foo\n", "com.foo.bar\n",
                "com.foo.bar\r", "com.foo.bar\r\n", "com.foo.\u2028", "com.foo.\u2029",
                "com.foo.\u0085", ".a\u0085", "a.\u0085.b", "a.b\u0085", "\u0085.a", "bar.foo\u0085",
                "foo", ".foo", ".foo.", "a.foo", "a.foo.b", "afoo", "fooa", "fooa.foo", "foo.afoo",
                "a", "aa", "aba", "abba", "ab.ba", "a.b.a", "a.bb.a", "a.b.b.a",
                "ba.a.a", "ba.a.ab", "x.a!.a.y", ".a.a.", "a.a",
                "a.b", ".a.b.", "a.b.y", "x.a.b", "x.a.b.y", "a.x.b.y", "x.a.y.b", "a.a.a", "a..a.a",
                "comfoo", "com.a.b.foo", "com.a..foo", "com.a-b.foo", "com.afoo", "coma.foo",
                ".ab.", ".a.b.", ".a..b.", ".a.x.b.", ".a.x-y.b.",
                "$", "$.a", "a.$", "a.$.b", "com.a$b", "com.a$b.c", "a$$b", "a$.$b",
                "com.übersicht", "a.übersicht.b", "com.foo." + suppId, suppId + ".foo." + suppId,
                "com.foo.\uD800", "com.foo.\uD800a", "\uD800.foo", "a.foo.\uDC00", "com.foo." + nonIdSupp, "com.foo.\u0000"
        };

        String javaIdPart = "\\p{javaJavaIdentifierPart}";
        String twoDotsRegex = String.format("(?:%s%s%s)?",
                "(?:^" + javaIdPart + "*)?",
                "\\.(?:" + javaIdPart + "+\\.)*",
                "(?:" + javaIdPart + "*$)?");

        for (String patternStr : patterns) {
            PackageMatcher packageMatcher = PackageMatcher.of(patternStr);
            Pattern referencePattern = Pattern.compile(
                    patternStr.replace("$", "\\$").replace(".", "\\.").replace("\\.\\.", twoDotsRegex));

            for (String target : targets) {
                Matcher refMatcher = referencePattern.matcher(target);
                boolean expected = refMatcher.matches();

                assertThat(packageMatcher.matches(target))
                        .as("matches('%s') for pattern '%s'", target, patternStr)
                        .isEqualTo(expected);

                Optional<Result> result = packageMatcher.match(target);
                assertThat(result.isPresent())
                        .as("match('%s').isPresent() for pattern '%s'", target, patternStr)
                        .isEqualTo(expected);
                if (expected) {
                    assertThat(result.get().getNumberOfGroups()).isEqualTo(refMatcher.groupCount());
                    assertThat(result.get().getGroup(0)).isEqualTo(refMatcher.group(0));
                }
            }
        }
    }
}
