<?php
class ReportController extends Controller
{
    public function create()
    {
        $this->view('report/create');
    }

    public function store()
    {
        $user = Auth::user();
        $limitKey = 'report:' . ($user['id'] ?? client_ip());
        if (RateLimiter::tooMany($limitKey, 10, 60)) {
            $this->back(['You have sent many reports in the last hour. Please wait a little.']);
        }

        $v = new Validator($_POST);
        $v->required('text', 'Message')->minLength('text', 'Message', 10)->maxLength('text', 'Message', 1000)
          ->maxLength('contact_name', 'Name', 100)->phone('contact_phone');
        if (!$user) {
            $v->required('contact_phone', 'Phone number');   // so a coordinator can call back
        }
        $errors = $v->errors();

        $lat = $_POST['lat'] ?? '';
        $lng = $_POST['lng'] ?? '';
        if ($lat !== '' || $lng !== '') {
            // must be numbers inside Nepal
            if (!is_numeric($lat) || !is_numeric($lng) || $lat < 26 || $lat > 31 || $lng < 80 || $lng > 89) {
                $errors[] = 'The location is not inside Nepal.';
            }
        }

        [$photo, $photoError] = PhotoService::save($_FILES['photo'] ?? null);
        if ($photoError) {
            $errors[] = $photoError;
        }
        if ($errors) {
            $this->back($errors);
        }

        RateLimiter::hit($limitKey);
        $result = IntakeService::submit(trim($_POST['text']), 'web', [
            'reporter' => $user,
            'contact_name' => trim($_POST['contact_name'] ?? '') ?: null,
            'contact_phone' => trim($_POST['contact_phone'] ?? '') ?: null,
            'lat' => $lat !== '' ? (float)$lat : null,
            'lng' => $lng !== '' ? (float)$lng : null,
            'photo' => $photo,
        ]);

        $ref = reference($result['incident_id']);
        $text = $result['merged']
            ? "Thank you. Others reported the same need, so your message was added to report $ref."
            : "Thank you. Your report number is $ref. Keep it to check the status.";
        flash('success', $text);
        redirect($user ? '/my-reports' : '/track?ref=' . $ref);
    }

    public function bulkForm()
    {
        $this->view('report/bulk', ['results' => $_SESSION['bulk_results'] ?? null]);
        unset($_SESSION['bulk_results']);
    }

    // paste many social media posts at once, separated by an empty line
    public function bulkStore()
    {
        $posts = preg_split('/\R\s*\R/', trim($_POST['posts'] ?? ''));
        $posts = array_values(array_filter(array_map('trim', $posts), fn($p) => mb_strlen($p) >= 10));

        if (!$posts) {
            $this->back(['Paste at least one post (10 characters or more).']);
        }
        if (count($posts) > 50) {
            $this->back(['Paste at most 50 posts at a time.']);
        }

        $results = [];
        foreach ($posts as $post) {
            $r = IntakeService::submit(mb_substr($post, 0, 1000), 'paste', [
                'contact_name' => 'Pasted by ' . Auth::user()['name'],
            ]);
            $results[] = [
                'text' => $post,
                'incident_id' => $r['incident_id'],
                'merged' => $r['merged'],
                'category' => $r['analysis']['category'],
                'urgency' => $r['analysis']['urgency'],
                'place' => $r['analysis']['place']['name'] ?? null,
            ];
        }
        Audit::log('bulk_paste', null, count($results));
        $_SESSION['bulk_results'] = $results;
        flash('success', count($results) . ' posts processed.');
        redirect('/report/bulk');
    }

    public function mine()
    {
        $incidents = Incident::forReporter(Auth::id());
        $this->view('report/mine', compact('incidents'));
    }

    public function confirmHelp($id)
    {
        $mine = array_column(Incident::forReporter(Auth::id()), 'status', 'id');
        if (($mine[$id] ?? null) !== 'resolved') {
            flash('error', 'You can only confirm help on your own resolved reports.');
        } else {
            Database::query('UPDATE incidents SET reporter_confirmed = 1 WHERE id = ?', [$id]);
            Incident::addHistory($id, 'resolved', 'resolved', Auth::id(), 'Reporter confirmed help arrived');
            flash('success', 'Thank you for confirming.');
        }
        redirect('/my-reports');
    }
}
