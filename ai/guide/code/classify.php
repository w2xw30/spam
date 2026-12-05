<?php
// POST /api/classify   body: {"text": "..."}   ->   JSON prediction
// In your MVC app this becomes an action in an ApiController; the logic is the same.
declare(strict_types=1);
require __DIR__ . '/SahayogClassifier.php';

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
    echo json_encode($model->predict($text));
} catch (Throwable $e) {
    error_log('classifier error: ' . $e->getMessage());   // log the detail, never show it to users
    fail(500, 'Classifier unavailable');
}
