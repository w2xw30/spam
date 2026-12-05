<?php
// Run from the ai folder:  php php/parity_test.php
declare(strict_types=1);
require __DIR__ . '/SahayogClassifier.php';

$t0 = microtime(true);
$model = new SahayogClassifier(__DIR__ . '/../models/sahayog_model.json');
printf("model %s loaded in %.0f ms, using %.0f MB\n",
    $model->version, (microtime(true) - $t0) * 1000, memory_get_peak_usage() / 1e6);

$cases = json_decode(file_get_contents(__DIR__ . '/../models/parity_cases.json'), true);
$cleanFail = 0;
$labelFail = 0;
$maxDiff = 0.0;
$t1 = microtime(true);
foreach ($cases as $i => $case) {
    // 1. cleaning must be identical
    $phpClean = SahayogClassifier::clean($case['text']);
    if ($phpClean !== $case['clean']) {
        $cleanFail++;
        echo "CLEAN MISMATCH #$i\n  python: {$case['clean']}\n  php:    $phpClean\n";
    }
    // 2. label and probabilities must match
    $r = $model->predict($case['text']);
    if ($r['label'] !== $case['label']) {
        $labelFail++;
    }
    foreach ($case['proba'] as $class => $p) {
        $maxDiff = max($maxDiff, abs($r['probabilities'][$class] - $p));
    }
}
$n = count($cases);
printf("%d cases | cleaning mismatches: %d | label mismatches: %d | max probability difference: %.5f | %.2f ms per message\n",
    $n, $cleanFail, $labelFail, $maxDiff, (microtime(true) - $t1) * 1000 / $n);
echo ($cleanFail === 0 && $labelFail === 0 && $maxDiff < 0.001) ? "PASS\n" : "FAIL\n";
