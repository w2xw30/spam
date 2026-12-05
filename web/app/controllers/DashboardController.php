<?php
class DashboardController extends Controller
{
    public function index()
    {
        $totals = Database::fetch(
            "SELECT COUNT(*) AS total,
                    SUM(status = 'new') AS new_count,
                    SUM(status IN ('verified','assigned','on_the_way')) AS active,
                    SUM(status = 'resolved') AS resolved,
                    SUM(status = 'fake') AS fake,
                    SUM(urgency = 'critical' AND status NOT IN ('resolved','fake')) AS critical
             FROM incidents"
        );

        // from the SQL view
        $byDistrict = Database::fetchAll(
            'SELECT district, SUM(incidents) AS incidents, SUM(reports) AS reports, SUM(critical) AS critical
             FROM v_needs_by_district GROUP BY district ORDER BY incidents DESC LIMIT 10'
        );
        $byCategory = Database::fetchAll(
            "SELECT category, COUNT(*) AS n FROM incidents WHERE status NOT IN ('resolved','fake')
             GROUP BY category ORDER BY n DESC"
        );
        $byChannel = Database::fetchAll('SELECT channel, COUNT(*) AS n FROM messages GROUP BY channel ORDER BY n DESC');

        // CTE: time from report to first assignment, and to resolution, per urgency
        $responseTimes = Database::fetchAll(
            "WITH first_assign AS (
                 SELECT incident_id, MIN(assigned_at) AS assigned_at FROM assignments GROUP BY incident_id
             ),
             resolved AS (
                 SELECT incident_id, MIN(changed_at) AS resolved_at FROM status_history
                 WHERE to_status = 'resolved' GROUP BY incident_id
             )
             SELECT i.urgency,
                    COUNT(fa.incident_id) AS assigned,
                    ROUND(AVG(TIMESTAMPDIFF(MINUTE, i.created_at, fa.assigned_at))) AS avg_assign_min,
                    ROUND(AVG(TIMESTAMPDIFF(MINUTE, i.created_at, r.resolved_at))) AS avg_resolve_min
             FROM incidents i
             LEFT JOIN first_assign fa ON fa.incident_id = i.id
             LEFT JOIN resolved r ON r.incident_id = i.id
             GROUP BY i.urgency
             ORDER BY FIELD(i.urgency, 'critical','high','medium','low')"
        );

        $lowStock = Database::fetchAll('SELECT * FROM supplies WHERE stock <= low_threshold ORDER BY stock');
        $modelInfo = ['version' => Classifier::version(), 'scores' => Classifier::testScores()];
        $corrections = Database::fetch("SELECT COUNT(*) AS n FROM label_feedback WHERE verdict = 'corrected'")['n'];

        $this->view('dashboard', compact('totals', 'byDistrict', 'byCategory', 'byChannel', 'responseTimes',
            'lowStock', 'modelInfo', 'corrections'));
    }
}
