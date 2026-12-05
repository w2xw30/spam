package sahayog.trust;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Same patterns as TextRules::scamReasons() in PHP. */
public class ScamPatternSignal implements TrustSignal {
    private static final Pattern WALLET = Pattern.compile("\\b(esewa|khalti|ime pay|imepay|fonepay|connectips)\\b");
    private static final Pattern ACCOUNT = Pattern.compile("\\b(account|a/c|acc)\\s*(no|number|num)?\\.?\\s*:?\\s*\\d{6,}");
    private static final Pattern SEND_MONEY = Pattern.compile("\\b(send|transfer|deposit)\\s+(money|cash|rs|npr|funds)\\b");

    public List<String> reasons(String text) {
        String t = text.toLowerCase();
        List<String> found = new ArrayList<>();
        if (WALLET.matcher(t).find()) found.add("asks for payment through a wallet app");
        if (ACCOUNT.matcher(t).find()) found.add("contains a bank account number");
        if (SEND_MONEY.matcher(t).find()) found.add("asks to send money");
        return found;
    }

    @Override
    public SignalResult evaluate(TrustContext c) {
        List<String> all = new ArrayList<>();
        for (String text : c.messageTexts) {
            for (String r : reasons(text)) {
                if (!all.contains(r)) all.add(r);
            }
        }
        if (all.isEmpty()) {
            return null;
        }
        return new SignalResult("scam_pattern", -30, "Message " + String.join(", ", all));
    }
}
