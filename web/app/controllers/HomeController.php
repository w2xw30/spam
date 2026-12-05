<?php
class HomeController extends Controller
{
    public function index()
    {
        $stats = Database::fetch(
            "SELECT SUM(status IN ('new','verified','assigned','on_the_way')) AS open_count,
                    SUM(status = 'resolved') AS resolved_count,
                    COUNT(DISTINCT CASE WHEN status IN ('verified','assigned','on_the_way') THEN place_id END) AS places
             FROM incidents WHERE category <> 'not_actionable'"
        );
        $zones = Database::fetchAll(
            'SELECT * FROM disaster_zones WHERE active_from <= CURDATE() AND (active_to IS NULL OR active_to >= CURDATE())'
        );
        $this->view('home', compact('stats', 'zones'));
    }

    // anyone with a reference number can see the status (no personal details shown)
    public function track()
    {
        $ref = trim($_GET['ref'] ?? '');
        $incident = null;
        $history = [];
        if ($ref !== '') {
            $id = (int)preg_replace('/\D/', '', $ref);
            $incident = Incident::find($id);
            if ($incident) {
                $history = Incident::history($id);
            } else {
                flash('error', 'No report found with that reference.');
            }
        }
        $this->view('track', compact('ref', 'incident', 'history'));
    }
}
