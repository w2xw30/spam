package sahayog.trust;

public class OldPhotoSignal implements TrustSignal {
    @Override
    public SignalResult evaluate(TrustContext c) {
        if (c.photoAgeDays > 7) {
            return new SignalResult("old_photo", -10, "Photo was taken more than 7 days ago");
        }
        return null;
    }
}
