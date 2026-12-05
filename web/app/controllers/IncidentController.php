<?php
class IncidentController extends Controller
{
    public function index()
    {
        $filters = [
            'q' => trim($_GET['q'] ?? ''),
            'category' => in_array($_GET['category'] ?? '', Incident::CATEGORIES) ? $_GET['category'] : '',
            'urgency' => in_array($_GET['urgency'] ?? '', Incident::URGENCIES) ? $_GET['urgency'] : '',
            'status' => in_array($_GET['status'] ?? '', Incident::STATUSES) ? $_GET['status'] : '',
            'district' => trim($_GET['district'] ?? ''),
        ];
        $page = max(1, (int)($_GET['page'] ?? 1));
        $perPage = config('per_page');

        // volunteers only see incidents a coordinator has checked
        $only = Auth::is('volunteer') ? ['verified', 'assigned', 'on_the_way'] : null;
        [$incidents, $total] = Incident::search($filters, $page, $perPage, $only);
        $pages = max(1, (int)ceil($total / $perPage));
        $districts = Place::districts();

        $this->view('incidents/index', compact('incidents', 'filters', 'page', 'pages', 'total', 'districts'));
    }

    public function show($id)
    {
        $incident = Incident::find($id);
        if (!$incident || (Auth::is('volunteer') && in_array($incident['status'], ['new', 'fake']))) {
            http_response_code(404);
            require APP_DIR . '/views/errors/404.php';
            return;
        }
        $messages = Message::forIncident($id);
        if (!Auth::is('admin')) {
            $messages = array_filter($messages, fn($m) => !$m['hidden']);
        }
        $history = Incident::history($id);
        $signals = Incident::trustSignals($id);
        $assignment = Incident::assignment($id);
        $comments = Database::fetchAll(
            'SELECT c.*, u.name AS user_name, u.role FROM comments c JOIN users u ON u.id = c.user_id
             WHERE c.incident_id = ? ORDER BY c.created_at',
            [$id]
        );
        $nextStatuses = Incident::NEXT_STATUS[$incident['status']];

        $this->view('incidents/show', compact('incident', 'messages', 'history', 'signals', 'assignment', 'comments', 'nextStatuses'));
    }

    public function updateStatus($id)
    {
        $to = $_POST['status'] ?? '';
        $note = mb_substr(trim($_POST['note'] ?? ''), 0, 255) ?: null;
        $error = Incident::changeStatus($id, $to, Auth::id(), $note, (int)($_POST['version'] ?? 0));

        if ($error) {
            flash('error', $error);
        } else {
            // verified / fake decisions are saved as labels for retraining
            if ($to === 'verified' || $to === 'fake') {
                $incident = Incident::find($id);
                $first = Message::forIncident($id)[0];
                Database::query(
                    'INSERT INTO label_feedback (message_id, old_category, new_category, verdict, coordinator_id) VALUES (?, ?, ?, ?, ?)',
                    [$first['id'], $first['predicted'] ?? $incident['category'], $incident['category'], $to, Auth::id()]
                );
                IntakeService::recalculateTrust($id);
            }
            Audit::log('status_' . $to, 'incident', $id);
            flash('success', 'Status changed to ' . label($to) . '.');
        }
        redirect('/incidents/' . $id);
    }

    public function correctCategory($id)
    {
        $new = $_POST['category'] ?? '';
        $incident = Incident::find($id);
        if (!$incident || !in_array($new, Incident::CATEGORIES)) {
            flash('error', 'Choose a valid category.');
            redirect('/incidents/' . $id);
        }
        if ($new !== $incident['category']) {
            Database::query('UPDATE incidents SET category = ?, version = version + 1 WHERE id = ?', [$new, $id]);
            $first = Message::forIncident($id)[0];
            Database::query(
                'INSERT INTO label_feedback (message_id, old_category, new_category, verdict, coordinator_id) VALUES (?, ?, ?, ?, ?)',
                [$first['id'], $incident['category'], $new, 'corrected', Auth::id()]
            );
            IntakeService::recalculateTrust($id);
            Audit::log('category_corrected', 'incident', $id);
            flash('success', 'Category corrected. This will be used the next time the model is retrained.');
        }
        redirect('/incidents/' . $id);
    }

    public function comment($id)
    {
        $body = trim($_POST['body'] ?? '');
        if ($body === '' || mb_strlen($body) > 1000) {
            flash('error', 'Comment must be between 1 and 1000 characters.');
        } else {
            Database::query('INSERT INTO comments (incident_id, user_id, body) VALUES (?, ?, ?)', [$id, Auth::id(), $body]);
        }
        redirect('/incidents/' . $id . '#comments');
    }

    // volunteer on the ground says "confirmed" or "not found"
    public function ground($id)
    {
        $result = $_POST['result'] ?? '';
        if (!in_array($result, ['confirmed', 'not_found'])) {
            redirect('/incidents/' . $id);
        }
        Volunteer::confirm($id, Auth::id(), $result, mb_substr(trim($_POST['note'] ?? ''), 0, 255) ?: null);
        $trust = IntakeService::recalculateTrust($id);
        Audit::log('ground_' . $result, 'incident', $id);
        flash('success', 'Thank you. Trust score is now ' . $trust['score'] . '.');
        redirect('/incidents/' . $id);
    }

    // photos live outside the public folder, so only allowed people can see them
    public function photo($messageId)
    {
        $message = Message::find($messageId);
        $allowed = $message && $message['photo_path']
            && (Auth::is('coordinator', 'operator', 'admin') || $message['reporter_id'] == Auth::id());
        if (!$allowed) {
            http_response_code(404);
            exit;
        }
        $path = STORAGE_DIR . '/uploads/' . basename($message['photo_path']);
        header('Content-Type: ' . mime_content_type($path));
        header('Cache-Control: private, max-age=3600');
        readfile($path);
    }
}
