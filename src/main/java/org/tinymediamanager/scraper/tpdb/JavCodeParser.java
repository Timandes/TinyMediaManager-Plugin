package org.tinymediamanager.scraper.tpdb;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts identities, not arbitrary words containing digits. Never rewrites the user's query. */
final class JavCodeParser {
    record Code(String value, String site) { }
    private record Hit(int start, int end, Code code) { }
    private record Rule(Pattern pattern, Function<Matcher, Code> code) { }

    private static final String LEFT = "(?<![A-Z0-9])";
    private static final String RIGHT = "(?![A-Z0-9])";
    private static final String SEP = "[-_.\\s]*";
    private static final String PAIR_SEP = "[-_.\\s]+";
    private static final String SITES = "1PONDO|1PON|CARIBBEAN|CARIBPR|CARIB|10MUSUME|PACOPACOMAMA";
    private static final Set<String> RESERVED = Set.of("X", "H", "AVC", "HEVC", "AV", "WMV", "MP", "AAC",
        "AC", "DTS", "HDR", "DV", "VR", "HD", "FHD", "UHD", "DVD", "CD", "DISC", "DISK", "PART",
        "VOL", "VOLUME", "BOX", "EP", "PPV", "HEYZO", "HEYDOUGA", "CARIB", "CARIBBEAN", "CARIBPR",
        "PACOPACOMAMA");

    // Specific formats consume the whole code before the generic rule sees inner fragments.
    private static final List<Rule> RULES = List.of(
        rule("FC2" + SEP + "(?:PPV" + SEP + ")?([0-9]{5,10})", m -> plain("FC2-PPV-" + m.group(1))),
        rule("HEYDOUGA" + SEP + "([0-9]{4})" + PAIR_SEP + "([0-9]{3,5})",
            m -> plain("HEYDOUGA-" + m.group(1) + "-" + m.group(2))),
        rule("(" + SITES + ")" + SEP + "([0-9]{6})" + PAIR_SEP + "([0-9]{2,4})",
            m -> site(m.group(1), m.group(2), m.group(3))),
        rule("([0-9]{6})" + PAIR_SEP + "([0-9]{2,4})" + PAIR_SEP + "(" + SITES + ")",
            m -> site(m.group(3), m.group(1), m.group(2))),
        rule("TOKYO[-_\\s]?HOT" + SEP + "((?:N|K|CZ)[0-9]{3,5})", m -> plain("TOKYO-HOT-" + m.group(1))),
        rule("HEYZO" + SEP + "([0-9]{4})", m -> plain("HEYZO-" + m.group(1))),
        rule("(T28|S2MBD|S2M|3DSVR|300MAAN|748SP)" + SEP + "([0-9]{2,6})",
            m -> plain(m.group(1) + "-" + m.group(2))),
        rule("(MKBD|MKD)-?S([0-9]{2,3})", m -> plain(m.group(1) + "-S" + m.group(2)))
    );
    private static final Pattern GENERIC = Pattern.compile(LEFT + "([A-Z]{2,10})" + SEP + "([0-9]{2,6})" + RIGHT);
    private static final Pattern SPLIT_NUMERIC_PREFIX = Pattern.compile("(?:^|[^A-Z0-9-])[0-9]+_$");

    private JavCodeParser() { }

    static List<Code> extract(String query) {
        if (query == null || query.isBlank()) return List.of();
        String text = normalize(query);
        List<Hit> hits = new ArrayList<>();
        for (Rule rule : RULES) {
            Matcher matcher = rule.pattern.matcher(text);
            while (matcher.find()) add(hits, matcher, rule.code.apply(matcher));
        }
        Matcher generic = GENERIC.matcher(text);
        while (generic.find()) {
            if (RESERVED.contains(generic.group(1))) continue;
            // 438_emiri_01 is a split descriptive filename, not the registered prefix 438EMIRI.
            if (SPLIT_NUMERIC_PREFIX.matcher(text.substring(0, generic.start())).find()) continue;
            add(hits, generic, plain(generic.group(1) + "-" + generic.group(2)));
        }
        hits.sort(Comparator.comparingInt(Hit::start));
        LinkedHashMap<String, Code> identities = new LinkedHashMap<>();
        for (Hit hit : hits) identities.putIfAbsent(hit.code.value, hit.code);
        return List.copyOf(identities.values());
    }

    private static void add(List<Hit> hits, Matcher matcher, Code code) {
        if (hits.stream().noneMatch(h -> matcher.start() < h.end && matcher.end() > h.start)) {
            hits.add(new Hit(matcher.start(), matcher.end(), code));
        }
    }

    private static Rule rule(String body, Function<Matcher, Code> code) {
        return new Rule(Pattern.compile(LEFT + body + RIGHT), code);
    }

    private static Code plain(String value) {
        return new Code(value, null);
    }

    private static Code site(String prefix, String date, String serial) {
        String canonical = prefix.equals("1PON") ? "1PONDO" : prefix;
        return new Code(canonical + "-" + date + "-" + serial, canonical);
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toUpperCase(Locale.ROOT)
            .replaceAll("[\\u2010-\\u2015\\u2212]", "-");
    }
}
