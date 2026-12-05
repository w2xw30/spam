<?php
// Checks that PHP gives the same probabilities and the same request rule result as Python for the sample sentences.
// Run: php scripts/check_model.php
define('STORAGE_DIR', dirname(__DIR__) . '/storage');
require dirname(__DIR__) . '/app/services/Classifier.php';
require dirname(__DIR__) . '/app/services/TextRules.php';

$samples = json_decode(file_get_contents(STORAGE_DIR . '/model/parity_samples.json'), true);
$allOk = true;
foreach ($samples as $s) {
    $result = Classifier::predict($s['text']);
    $maxDiff = 0;
    foreach ($s['probs'] as $class => $p) {
        $maxDiff = max($maxDiff, abs($p - $result['probs'][$class]));
    }
    $rule = (bool)TextRules::isClearRequest(Classifier::clean($s['text']));
    $ok = $maxDiff < 0.001 && $rule === $s['rule'];
    $allOk = $allOk && $ok;
    printf("%-4s %-16s %.3f  (max difference %.5f, rule %s)  %s\n", $ok ? 'OK' : 'FAIL', $result['category'],
        $result['confidence'], $maxDiff, $rule ? 'yes' : 'no', $s['text']);
}
echo $allOk ? "\nPHP matches Python.\n" : "\nPHP does NOT match Python.\n";
