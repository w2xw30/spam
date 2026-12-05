<?php
declare(strict_types=1);

/**
 * Rule-based extractors that sit on top of the ML classifier.
 * These are NOT machine learning: say so in the report.
 */
final class SahayogRules
{
    /** need type => keywords (matched as whole words or phrases on cleaned text) */
    public const NEED_KEYWORDS = [
        'rescue'  => ['trapped', 'stuck', 'buried', 'rubble', 'collapsed', 'under debris', 'stranded',
                      'cannot get out', 'rescue', 'rescued', 'save us', 'helicopter', 'chopper', 'choppers',
                      'bachau', 'thichiyeko', 'pasyo'],
        'medical' => ['injured', 'injury', 'bleeding', 'ambulance', 'hospital', 'doctor', 'medicine',
                      'unconscious', 'broken', 'pregnant', 'fracture', 'first aid', 'ghaite', 'aushadhi'],
        'food'    => ['food', 'hungry', 'rice', 'eat', 'ration', 'starving', 'khana', 'bhok'],
        'water'   => ['water', 'drinking', 'thirsty', 'pani'],
        'shelter' => ['tent', 'tents', 'shelter', 'tarpaulin', 'blanket', 'blankets', 'homeless',
                      'house destroyed', 'sleeping outside', 'tripal', 'baas'],
    ];

    private const CRITICAL_WORDS = ['trapped', 'buried', 'unconscious', 'bleeding', 'not breathing',
                                    'drowning', 'under debris', 'dying', 'not rescued', 'bachau', 'thichiyeko'];
    private const HIGH_WORDS = ['injured', 'urgent', 'emergency', 'ambulance', 'pregnant', 'baby',
                                'elderly', 'no food', 'no water', 'asap', 'ghaite'];

    private const NUMBER_WORDS = ['one' => 1, 'two' => 2, 'three' => 3, 'four' => 4, 'five' => 5,
        'six' => 6, 'seven' => 7, 'eight' => 8, 'nine' => 9, 'ten' => 10, 'twenty' => 20,
        'fifty' => 50, 'hundred' => 100, 'ek' => 1, 'dui' => 2, 'tin' => 3, 'char' => 4, 'panch' => 5];

    private const PEOPLE_NOUNS = 'people|persons|person|jana|family|families|children|kids|members|households|villagers|students';

    private array $places = [];    // list of ['name','district','lat','lng','key']
    private array $districts = []; // lowercase district => true

    public function __construct(string $placesCsv)
    {
        $fh = fopen($placesCsv, 'r');
        if ($fh === false) {
            throw new RuntimeException("Cannot open $placesCsv");
        }
        $header = fgetcsv($fh, escape: '');
        while (($row = fgetcsv($fh, escape: '')) !== false) {
            $r = array_combine($header, $row);
            $r['key'] = SahayogClassifier::clean($r['name']);
            $this->places[] = $r;
            $this->districts[SahayogClassifier::clean($r['district'])] = true;
        }
        fclose($fh);
    }

    /** true if $phrase appears as whole word(s) in cleaned $text */
    private static function has(string $clean, string $phrase): bool
    {
        return preg_match('~\b' . preg_quote($phrase, '~') . '\b~', $clean) === 1;
    }

    /** @return string[] e.g. ['rescue','medical'] */
    public function needTypes(string $clean): array
    {
        $found = [];
        foreach (self::NEED_KEYWORDS as $need => $words) {
            foreach ($words as $w) {
                if (self::has($clean, $w)) {
                    $found[] = $need;
                    break;
                }
            }
        }
        return $found;
    }

    public function peopleCount(string $clean): ?int
    {
        $num = '(\d{1,4}|' . implode('|', array_keys(self::NUMBER_WORDS)) . ')';
        if (preg_match_all('~\b' . $num . '\s+(?:\w+\s+)?(?:' . self::PEOPLE_NOUNS . ')\b~', $clean, $m)) {
            $total = 0;
            foreach ($m[1] as $n) {
                $total = max($total, ctype_digit($n) ? (int) $n : self::NUMBER_WORDS[$n]);
            }
            return $total > 0 ? $total : null;
        }
        return null;
    }

    /** CRITICAL / HIGH / MEDIUM / LOW plus the reasons, so humans can check */
    public function urgency(string $clean, string $mlLabel, array $needs, ?int $people): array
    {
        $reasons = [];
        foreach (self::CRITICAL_WORDS as $w) {
            if (self::has($clean, $w)) { $reasons[] = "keyword '$w'"; }
        }
        if ($reasons) {
            return ['level' => 'CRITICAL', 'reasons' => $reasons];
        }
        foreach (self::HIGH_WORDS as $w) {
            if (self::has($clean, $w)) { $reasons[] = "keyword '$w'"; }
        }
        if (in_array('medical', $needs, true)) { $reasons[] = 'medical need'; }
        if ($people !== null && $people >= 10) { $reasons[] = "$people people"; }
        if ($reasons) {
            return ['level' => 'HIGH', 'reasons' => $reasons];
        }
        if (in_array($mlLabel, ['request', 'people_affected'], true) || $needs) {
            return ['level' => 'MEDIUM', 'reasons' => ["category $mlLabel"]];
        }
        return ['level' => 'LOW', 'reasons' => ['no urgent signal']];
    }

    /**
     * Find a local level named in the text. Exact match first, then 1-typo match
     * for names of 6+ letters. If several places share the name, prefer the one
     * whose district is also mentioned.
     */
    public function place(string $clean): ?array
    {
        $tokens = explode(' ', $clean);
        $phrases = [];
        $n = count($tokens);
        for ($size = 3; $size >= 1; $size--) {           // longest names first
            for ($i = 0; $i + $size <= $n; $i++) {
                $phrases[] = implode(' ', array_slice($tokens, $i, $size));
            }
        }
        $mentionedDistricts = array_filter($tokens, fn($t) => isset($this->districts[$t]));

        $candidates = [];
        foreach ($phrases as $ph) {
            foreach ($this->places as $p) {
                if ($p['key'] === $ph) {
                    $candidates[] = $p + ['match' => 'exact'];
                }
            }
            if ($candidates) break;
        }
        if (!$candidates) {
            foreach ($phrases as $ph) {
                if (strlen($ph) < 6) continue;
                foreach ($this->places as $p) {
                    if (abs(strlen($p['key']) - strlen($ph)) <= 1 && levenshtein($p['key'], $ph) === 1) {
                        $candidates[] = $p + ['match' => 'fuzzy'];
                    }
                }
                if ($candidates) break;
            }
        }
        if (!$candidates) {
            return null;
        }
        foreach ($candidates as $c) {
            if (in_array(SahayogClassifier::clean($c['district']), $mentionedDistricts, true)) {
                return $c;
            }
        }
        $c = $candidates[0];
        if (count($candidates) > 1) {
            $c['match'] .= ' (ambiguous: ' . count($candidates) . ' places share this name)';
        }
        return $c;
    }

    /** cosine similarity of two TF-IDF vectors (both already L2-normalised) */
    public static function cosine(array $a, array $b): float
    {
        $dot = 0.0;
        foreach ($a as $term => $v) {
            if (isset($b[$term])) {
                $dot += $v * $b[$term];
            }
        }
        return $dot;
    }

    /**
     * Two reports describe the same incident if ALL of these hold:
     * same place, at least one shared need (or both have none), close in time, similar text.
     * Each report: ['vector' => array, 'place' => ?string, 'needs' => string[], 'time' => unix seconds]
     */
    public static function isDuplicate(array $a, array $b, float $minSimilarity = 0.2, int $maxHours = 6): bool
    {
        if ($a['place'] === null || $a['place'] !== $b['place']) {
            return false;                                   // unknown or different place: never merge
        }
        $sharedNeed = array_intersect($a['needs'], $b['needs']) || (!$a['needs'] && !$b['needs']);
        if (!$sharedNeed) {
            return false;
        }
        if (abs($a['time'] - $b['time']) > $maxHours * 3600) {
            return false;
        }
        return self::cosine($a['vector'], $b['vector']) >= $minSimilarity;
    }
}
