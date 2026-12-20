package org.watchtower.alert;

import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.regex.*;

final class DispatchLog {
    static final Pattern ROW = Pattern.compile("(?is)<tr\\b[^>]*>(.*?)</tr>");
    static final Pattern CELL = Pattern.compile("(?is)<td\\b[^>]*>(.*?)</td>");
    static final Pattern SUBJECT = Pattern.compile("(?i)\\b(gsw|gun ?shots?|shooting|shots fired|stabbing|stab wound|structure fire|wildfire|injury crash|traffic injury|fatal crash|vehicle fire)\\b");
    static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("M/d/uuuu h:mm:ss a", Locale.US)
        .withResolverStyle(ResolverStyle.STRICT);

    static List<String[]> parse(String html, boolean springfield, long now) {
        List<String[]> calls = new ArrayList<>();
        Matcher rows = ROW.matcher(html);
        boolean readable = false;
        while (rows.find()) {
            Matcher cells = CELL.matcher(rows.group(1));
            List<String> values = new ArrayList<>();
            while (cells.find()) values.add(cells.group(1).replaceAll("(?s)<[^>]*>", " ")
                .replace("&nbsp;", " ").replace("&#160;", " ").replace("&amp;", "&").trim().replaceAll("\\s+", " "));
            int event = springfield ? 6 : 5;
            if (values.size() < event+3 || !values.get(event).matches("[0-9]{6,12}")) continue;
            long age;
            try {
                age = now - LocalDateTime.parse(values.get(1), TIME)
                    .atZone(ZoneId.of("America/Los_Angeles")).toInstant().toEpochMilli();
            } catch (DateTimeException badTime) { continue; }
            readable = true;
            if (age < 0 || age > 4*3600000L || !SUBJECT.matcher(values.get(3)).find()) continue;
            calls.add(new String[]{values.get(event), values.get(1), values.get(3), values.get(event+1), values.get(event-1)});
        }
        if (!readable && !html.replaceAll("<[^>]*>", "").matches("(?is).*Number of Results:\\s*0\\b.*"))
            throw new IllegalArgumentException("Unreadable log");
        return calls;
    }
}
