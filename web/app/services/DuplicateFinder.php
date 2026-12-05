<?php
// Decides if a new message is about an incident we already have.
// Rule: same place + open incident from the last 48 hours + (same need and a bit similar, or very similar text).
class DuplicateFinder
{
    const HOURS = 48;
    const SIMILAR_TEXT = 0.12;  // Jaccard similarity of word sets, when the need is the same
    const VERY_SIMILAR = 0.5;   // when the need is different or unknown

    // common words that say nothing about the incident
    const STOP_WORDS = ['the', 'and', 'for', 'please', 'help', 'need', 'needs', 'urgent', 'urgently', 'are',
                        'was', 'has', 'have', 'there', 'our', 'with', 'from', 'this', 'that', 'now', 'near'];

    public static function find($placeId, $needs, $text)
    {
        if (!$placeId) {
            return null;   // without a place we cannot be sure, so a human decides
        }
        $candidates = Database::fetchAll(
            "SELECT i.id, i.needs, i.category,
                    (SELECT m.raw_text FROM incident_messages im JOIN messages m ON m.id = im.message_id
                     WHERE im.incident_id = i.id ORDER BY m.id LIMIT 1) AS first_text
             FROM incidents i
             WHERE i.place_id = ? AND i.status NOT IN ('resolved', 'fake')
               AND i.created_at > NOW() - INTERVAL " . self::HOURS . " HOUR
             ORDER BY i.created_at DESC",
            [$placeId]
        );

        $best = null;
        $bestScore = 0;
        foreach ($candidates as $c) {
            $similarity = self::similarity($text, $c['first_text']);
            $sameNeed = $needs && array_intersect($needs, array_filter(explode(',', $c['needs'])));
            if (($sameNeed && $similarity >= self::SIMILAR_TEXT) || $similarity >= self::VERY_SIMILAR) {
                if ($similarity > $bestScore) {
                    $best = $c['id'];
                    $bestScore = $similarity;
                }
            }
        }
        return $best ? ['incident_id' => $best, 'similarity' => round($bestScore, 2)] : null;
    }

    // shared words / all words (ignoring very short words)
    public static function similarity($a, $b)
    {
        $wordsA = self::words($a);
        $wordsB = self::words($b);
        if (!$wordsA || !$wordsB) return 0;
        $shared = count(array_intersect($wordsA, $wordsB));
        $all = count(array_unique(array_merge($wordsA, $wordsB)));
        return $shared / $all;
    }

    private static function words($text)
    {
        $words = explode(' ', Classifier::clean($text));
        $words = array_filter($words, fn($w) => strlen($w) > 2 && !in_array($w, self::STOP_WORDS));
        return array_unique($words);
    }
}
