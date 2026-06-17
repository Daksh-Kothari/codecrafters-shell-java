import java.util.ArrayList;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        System.out.println("Hello");
    }

    private static List<String> parseCommand(String input) {
        List<String> tokens = new ArrayList<>();

        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;

        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);

            if (ch == '\'') {
                inSingleQuote = !inSingleQuote;
                continue;
            }

            if (Character.isWhitespace(ch) && !inSingleQuote) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }

        if (current.length() > 0) {
            tokens.add(current.toString());
        }

        return tokens;
    }
}