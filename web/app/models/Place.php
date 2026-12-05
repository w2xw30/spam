<?php
class Place
{
    private static $cache = null;

    // every place with the lowercase names we search for
    public static function allForMatching()
    {
        if (self::$cache === null) {
            self::$cache = Database::fetchAll('SELECT * FROM places');
            foreach (self::$cache as &$place) {
                $names = [Classifier::clean($place['name'])];
                foreach (array_filter(explode('|', $place['alt_names'])) as $alt) {
                    $names[] = Classifier::clean($alt);
                }
                $place['search_names'] = $names;
            }
        }
        return self::$cache;
    }

    // single words the model already knows from English tweets; not treated as misspelled places
    public static function englishWords()
    {
        $words = [];
        foreach (Classifier::vocab() as $term => $i) {
            if (!str_contains($term, ' ')) $words[$term] = true;
        }
        return $words;
    }

    public static function districts()
    {
        return array_column(Database::fetchAll("SELECT DISTINCT district FROM places ORDER BY district"), 'district');
    }

    // closest municipality to a GPS point (simple distance is fine inside Nepal)
    public static function nearest($lat, $lng)
    {
        return Database::fetch(
            "SELECT *, POW(lat - ?, 2) + POW(lng - ?, 2) AS d FROM places WHERE type = 'local_level' ORDER BY d LIMIT 1",
            [$lat, $lng]
        );
    }
}
