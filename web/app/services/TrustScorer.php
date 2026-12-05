<?php
// Trust score from 0 to 100. Starts at 50 and each signal adds or removes points.
// A low score only flags the incident for checking. Nothing is ever deleted automatically.
// The Java Relief Desk has the same signals (TrustScorer.java) and recalculates when new evidence comes in.
class TrustScorer
{
    const BASE = 50;

    public static function score($c)
    {
        $signals = [];

        // account
        $reporter = $c['reporter'] ?? null;
        if ($reporter && $reporter['email_verified']) {
            $signals[] = ['verified_account', 10, 'Reporter has a verified account'];
        } elseif (!$reporter) {
            $signals[] = ['anonymous', -5, 'Sent without an account'];
        }
        if ($reporter && strtotime($reporter['created_at']) < strtotime('-7 days')) {
            $signals[] = ['account_age', 5, 'Account is older than 7 days'];
        }
        if (!empty($c['history']['verified'])) {
            $points = min(15, 5 * $c['history']['verified']);
            $signals[] = ['good_history', $points, $c['history']['verified'] . ' earlier reports were verified'];
        }
        if (!empty($c['history']['fake'])) {
            $signals[] = ['bad_history', -20, $c['history']['fake'] . ' earlier reports were marked fake'];
        }

        // content
        if (!empty($c['scam_reasons'])) {
            $signals[] = ['scam_pattern', -30, 'Message ' . implode(', ', $c['scam_reasons'])];
        }
        if (($c['category'] ?? '') === 'not_actionable') {
            $signals[] = ['not_actionable', -10, 'Model thinks the message does not ask for help'];
        }

        // location
        if (empty($c['place'])) {
            $signals[] = ['no_location', -5, 'No place found in the message'];
        } elseif (!empty($c['in_zone'])) {
            $signals[] = ['disaster_zone', 15, 'Place is inside an active disaster zone'];
        } else {
            $signals[] = ['outside_zone', -10, 'Place is not inside any active disaster zone'];
        }

        // photo
        if (!empty($c['photo_reused'])) {
            $signals[] = ['reused_photo', -15, 'The same photo was used in another report'];
        }
        if (!empty($c['photo_taken_at']) && strtotime($c['photo_taken_at']) < strtotime('-7 days')) {
            $signals[] = ['old_photo', -10, 'Photo was taken more than 7 days ago'];
        }

        // crowd
        if (($c['report_count'] ?? 1) > 1) {
            $points = min(20, 5 * ($c['report_count'] - 1));
            $signals[] = ['corroborated', $points, ($c['report_count'] - 1) . ' other reports about the same need'];
        }
        if (!empty($c['confirmed'])) {
            $signals[] = ['crowd_confirmed', min(30, 15 * $c['confirmed']), 'Volunteer confirmed it on the ground'];
        }
        if (!empty($c['not_found'])) {
            $signals[] = ['crowd_not_found', -20 * $c['not_found'], 'Volunteer could not find it'];
        }

        $score = self::BASE;
        foreach ($signals as $s) {
            $score += $s[1];
        }
        $score = max(0, min(100, $score));

        return ['score' => $score, 'signals' => $signals];
    }
}
