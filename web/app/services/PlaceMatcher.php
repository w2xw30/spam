<?php
// Finds a Nepal place name inside a message.
// 1. exact name match (longest names first), 2. small spelling mistakes with levenshtein().
class PlaceMatcher
{
    // place names that are also common words in English tweets
    const IGNORE = ['modi', 'marin', 'mai', 'kamal', 'garuda', 'arun', 'hima', 'rupani', 'shivraj', 'ruru'];

    public static function match($text)
    {
        $clean = ' ' . Classifier::clean($text) . ' ';
        $places = Place::allForMatching();

        // exact match, longer names first so "Madhyapur Thimi" beats "Thimi"
        $best = null;
        foreach ($places as $place) {
            foreach ($place['search_names'] as $name) {
                if (in_array($name, self::IGNORE)) continue;
                // "Indrawati river" is a river, not the municipality
                $isRiver = preg_match('/ ' . preg_quote($name, '/') . ' (river|khola|nadi) /', $clean);
                if (str_contains($clean, ' ' . $name . ' ') && !$isRiver) {
                    if ($best === null || self::better($place, $name, $best)) {
                        $best = $place + ['matched' => $name, 'how' => 'exact'];
                    }
                }
            }
        }
        if ($best) return $best;

        // fuzzy match for spelling mistakes ("sindupalchok", "gorka")
        $knownWords = Place::englishWords();
        foreach (explode(' ', trim($clean)) as $word) {
            if (strlen($word) < 5 || isset($knownWords[$word])) continue;
            $allowed = strlen($word) >= 8 ? 2 : 1;
            foreach ($places as $place) {
                foreach ($place['search_names'] as $name) {
                    if (str_contains($name, ' ') || abs(strlen($name) - strlen($word)) > $allowed) continue;
                    if (levenshtein($word, $name) <= $allowed) {
                        return $place + ['matched' => $name, 'how' => 'fuzzy'];
                    }
                }
            }
        }
        return null;
    }

    // prefer a municipality over a district, then the longer name
    private static function better($place, $name, $best)
    {
        if ($place['type'] !== $best['type']) {
            return $place['type'] === 'local_level';
        }
        return strlen($name) > strlen($best['matched']);
    }
}
