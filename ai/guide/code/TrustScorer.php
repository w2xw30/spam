<?php
declare(strict_types=1);

/**
 * Explainable trust score, 0-100. Starts at 50; each signal adds or removes points
 * and records a reason. Low trust only FLAGS for review. Nothing is auto-deleted.
 */
final class TrustScorer
{
    private const SCAM_PATTERNS = [
        '~\b(esewa|khalti|ime ?pay|bank account|account (no|number)|send money|transfer money)\b~',
        '~\b\d{10,16}\b~',                       // long account-like numbers
    ];

    /**
     * @param array $m keys: clean, ml_label, ml_confidence, phone_verified (bool),
     *   account_age_days (int), past_verified (int), past_fake (int),
     *   in_active_zone (bool|null), similar_reports (int), reports_last_hour (int)
     * @return array{score:int, signals:array<int,array{0:string,1:int}>}
     */
    public function score(array $m): array
    {
        $s = 50;
        $signals = [];
        $add = function (string $reason, int $points) use (&$s, &$signals) {
            $s += $points;
            $signals[] = [$reason, $points];
        };

        // account
        if ($m['phone_verified']) $add('phone/email verified', +10);
        if ($m['account_age_days'] >= 30) $add('account older than 30 days', +5);
        if ($m['past_verified'] > 0) $add("{$m['past_verified']} earlier reports verified", min(15, 5 * $m['past_verified']));
        if ($m['past_fake'] > 0) $add("{$m['past_fake']} earlier reports marked fake", -20 * $m['past_fake']);

        // content
        foreach (self::SCAM_PATTERNS as $p) {
            if (preg_match($p, $m['clean'])) { $add('asks for money / account number', -30); break; }
        }
        if ($m['ml_label'] === 'not_actionable' && $m['ml_confidence'] > 0.8) $add('model: not an actionable message', -10);

        // location
        if ($m['in_active_zone'] === true) $add('inside an active disaster zone', +10);
        if ($m['in_active_zone'] === false) $add('outside all active disaster zones', -15);

        // crowd + behaviour
        if ($m['similar_reports'] > 0) $add("{$m['similar_reports']} similar reports from others", min(20, 5 * $m['similar_reports']));
        if ($m['reports_last_hour'] > 5) $add("{$m['reports_last_hour']} reports from this account in 1 hour", -15);

        return ['score' => max(0, min(100, $s)), 'signals' => $signals];
    }
}
