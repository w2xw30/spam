<?php
// JSON endpoints. Responses are always JSON, never HTML.
class ApiController extends Controller
{
    // POST /api/classify  {"text": "..."}  -> analysis only, nothing saved
    // Used by the report page (live suggestion).
    public function classify()
    {
        if (RateLimiter::tooMany('classify:' . client_ip(), 120, 1)) {
            $this->json(['error' => 'Too many requests'], 429);
        }
        RateLimiter::hit('classify:' . client_ip());

        $text = trim((string)($this->jsonInput()['text'] ?? ''));
        if (mb_strlen($text) < 3 || mb_strlen($text) > 1000) {
            $this->json(['error' => 'text must be 3 to 1000 characters'], 422);
        }
        $this->json(IntakeService::analyse($text));
    }

    // POST /api/sms  header X-Api-Key, body {"from": "98...", "text": "..."}
    // Simulates an SMS gateway forwarding a text message to us.
    public function sms()
    {
        $this->requireApiKey();
        $data = $this->jsonInput();
        $from = preg_replace('/[^0-9+]/', '', (string)($data['from'] ?? ''));
        $text = trim((string)($data['text'] ?? ''));
        if ($from === '' || mb_strlen($text) < 5 || mb_strlen($text) > 1000) {
            $this->json(['error' => 'from and text (5-1000 characters) are required'], 422);
        }
        $result = IntakeService::submit($text, 'sms', ['contact_phone' => $from]);
        $this->json($this->summary($result), 201);
    }

    private function summary($result)
    {
        return [
            'incident_id' => $result['incident_id'],
            'reference' => reference($result['incident_id']),
            'merged' => $result['merged'],
            'trust_score' => $result['trust']['score'],
            'analysis' => $result['analysis'],
        ];
    }

    // GET /api/map  -> pins for the map page (polled every 15 seconds)
    public function map()
    {
        if (!Auth::isResponder()) {
            // public: only number of verified incidents per district, no messages
            $rows = Incident::publicDistrictCounts();
            $this->json(['mode' => 'public', 'districts' => array_map(fn($r) => [
                'district' => $r['district'], 'count' => (int)$r['incidents'],
                'lat' => (float)$r['lat'], 'lng' => (float)$r['lng'],
            ], $rows)]);
        }

        $filters = ['category' => $_GET['category'] ?? '', 'urgency' => $_GET['urgency'] ?? ''];
        $only = Auth::is('volunteer') ? ['verified', 'assigned', 'on_the_way'] : null;
        $pins = [];
        foreach (Incident::forMap($filters) as $i) {
            if ($only && !in_array($i['status'], $only)) continue;
            $pins[] = [
                'id' => (int)$i['id'], 'ref' => reference($i['id']),
                'lat' => (float)$i['lat'], 'lng' => (float)$i['lng'],
                'place' => $i['place_name'] . ', ' . $i['district'],
                'category' => $i['category'], 'urgency' => $i['urgency'], 'status' => $i['status'],
                'needs' => $i['needs'], 'reports' => (int)$i['report_count'], 'trust' => (int)$i['trust_score'],
                'summary' => mb_substr($i['summary'], 0, 120),
                'url' => url('/incidents/' . $i['id']),
            ];
        }
        $this->json(['mode' => 'detailed', 'pins' => $pins, 'updated' => date('H:i:s')]);
    }
}
