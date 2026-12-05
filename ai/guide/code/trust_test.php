<?php
// Run from the ai folder:  php php/trust_test.php
declare(strict_types=1);
require __DIR__ . '/TrustScorer.php';

$scorer = new TrustScorer();
$base = [   // a neutral new report; each case below changes a few fields
    'clean' => '', 'ml_label' => 'request', 'ml_confidence' => 0.7,
    'phone_verified' => false, 'account_age_days' => 0, 'past_verified' => 0, 'past_fake' => 0,
    'in_active_zone' => null, 'similar_reports' => 0, 'reports_last_hour' => 1,
];
$cases = [
    'scam asking for eSewa money' => ['clean' => 'please send money to esewa 9841234567 for victims', 'reports_last_hour' => 8],
    'new account, plain request' => ['clean' => 'we need tents in gorkha'],
    'trusted volunteer in zone' => ['clean' => '2 people trapped in barhabise', 'phone_verified' => true,
        'account_age_days' => 200, 'past_verified' => 2, 'in_active_zone' => true, 'similar_reports' => 3],
    'outside any disaster zone' => ['clean' => 'need food', 'phone_verified' => true, 'in_active_zone' => false],
];
foreach ($cases as $name => $changes) {
    $r = $scorer->score(array_merge($base, $changes));
    printf("%-28s trust %3d  %s\n", $name, $r['score'],
        implode('; ', array_map(fn($s) => sprintf('%s (%+d)', $s[0], $s[1]), $r['signals'])) ?: 'no signals');
}
