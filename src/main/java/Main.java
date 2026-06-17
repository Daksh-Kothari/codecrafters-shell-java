import java.util.ArrayList;
import java.util.List;

public class Main {

    private static List<String> parseCommand(String input) {
    List<String> args = new ArrayList<>();
    StringBuilder current = new StringBuilder();

    boolean inSingleQuotes = false;
    boolean inDoubleQuotes = false;

    for (int i = 0; i < input.length(); i++) {
        char c = input.charAt(i);

        // Inside single quotes: everything is literal
        if (inSingleQuotes) {
            if (c == '\'') {
                inSingleQuotes = false;
            } else {
                current.append(c);
            }
            continue;
        }

        // Inside double quotes
        if (inDoubleQuotes) {
            if (c == '\\') {
                if (i + 1 < input.length()) {
                    char next = input.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                    } else {
                        current.append('\\');
                        current.append(next);
                        i++;
                    }
                } else {
                    current.append('\\');
                }
                continue;
            }

            if (c == '"') {
                inDoubleQuotes = false;
                continue;
            }

            current.append(c);
            continue;
        }

        // Outside quotes: backslash escapes next character
        if (c == '\\') {
            if (i + 1 < input.length()) {
                current.append(input.charAt(i + 1));
                i++;
            }
            continue;
        }

        if (c == '\'') {
            inSingleQuotes = true;
            continue;
        }

        if (c == '"') {
            inDoubleQuotes = true;
            continue;
        }

        if (Character.isWhitespace(c)) {
            if (current.length() > 0) {
                args.add(current.toString());
                current.setLength(0);
            }
        } else {
            current.append(c);
        }
    }

    if (current.length() > 0) {
        args.add(current.toString());
    }

    return args;
}
}