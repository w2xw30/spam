package sahayog.service;

import sahayog.db.IncidentRepository;
import sahayog.trust.TrustContext;
import sahayog.trust.TrustScorer;

import java.sql.SQLException;

/** Recalculates the trust score of an incident with the latest evidence. */
public class TrustService {
    private final IncidentRepository incidents;
    private final TrustScorer scorer;

    public TrustService(IncidentRepository incidents, TrustScorer scorer) {
        this.incidents = incidents;
        this.scorer = scorer;
    }

    public TrustScorer.Result recalculate(int incidentId) throws SQLException {
        TrustContext context = incidents.loadTrustContext(incidentId);
        TrustScorer.Result result = scorer.score(context);
        incidents.saveTrust(incidentId, result);
        return result;
    }
}
