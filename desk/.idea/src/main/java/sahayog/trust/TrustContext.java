package sahayog.trust;

import java.util.ArrayList;
import java.util.List;

/** All the evidence about one incident that the trust signals look at. Plain data. */
public class TrustContext {
    public boolean hasAccount;
    public boolean emailVerified;
    public int accountAgeDays;
    public int verifiedBefore;
    public int fakeBefore;
    public List<String> messageTexts = new ArrayList<>();
    public String category = "";
    public boolean hasLocation;
    public boolean inDisasterZone;
    public boolean photoReused;
    public int photoAgeDays = -1;   // -1 = no photo date
    public int reportCount = 1;
    public int confirmed;
    public int notFound;
}
