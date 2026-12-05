<?php
// POST /api/analyse   body: {"text": "..."}   ->   everything the AI knows about one message
declare(strict_types=1);
require __DIR__ . '/SahayogClassifier.php';
require __DIR__ . '/SahayogRules.php';

header('Content-Type: application/json; charset=utf-8');

function fail(int $status, string $message): never
{
    http_response_code($status);
    echo json_encode(['error' => $message]);
    exit;
}

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    fail(405, 'Use POST');
}
$body = json_decode(file_get_contents('php://input'), true);
$text = is_array($body) ? trim((string) ($body['text'] ?? '')) : '';
if ($text === '' || mb_strlen($text) > 2000) {
    fail(422, 'text is required (1 to 2000 characters)');
}

try {
    $model = new SahayogClassifier(__DIR__ . '/../models/sahayog_model.json');
    $rules = new SahayogRules(__DIR__ . '/../models/places.csv');

    $clean = SahayogClassifier::clean($text);
    $ml = $model->predict($text);
    $needs = $rules->needTypes($clean);
    $people = $rules->peopleCount($clean);
    $place = $rules->place($clean);

    echo json_encode([
        'category' => $ml['label'],
        'confidence' => $ml['confidence'],
        'needs_review' => $ml['confidence'] < 0.5,
        'why' => array_column($ml['top_words'], 0),
        'needs' => $needs,
        'people' => $people,
        'urgency' => $rules->urgency($clean, $ml['label'], $needs, $people),
        'place' => $place === null ? null : [
            'name' => $place['name'], 'district' => $place['district'],
            'lat' => (float) $place['lat'], 'lng' => (float) $place['lng'], 'match' => $place['match'],
        ],
        'model_version' => $ml['model_version'],
    ], JSON_PRETTY_PRINT);
} catch (Throwable $e) {
    error_log('analyse error: ' . $e->getMessage());
    fail(500, 'AI unavailable');
}
