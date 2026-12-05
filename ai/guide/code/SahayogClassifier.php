<?php
declare(strict_types=1);

/**
 * Runs the Sahayog text classifier exported from scikit-learn.
 * Same maths as TfidfVectorizer + LogisticRegression.predict_proba.
 */
final class SahayogClassifier
{
    private array $classes;
    private array $intercept;
    private array $terms;      // term => [idf, w_class0, w_class1, ...]
    private int $ngramMax;
    private bool $sublinearTf;
    public string $version;

    public function __construct(string $jsonPath)
    {
        $raw = file_get_contents($jsonPath);
        if ($raw === false) {
            throw new RuntimeException("Model file not found: $jsonPath");
        }
        $m = json_decode($raw, true, 512, JSON_THROW_ON_ERROR);
        $this->classes = $m['classes'];
        $this->intercept = $m['intercept'];
        $this->terms = $m['terms'];
        $this->ngramMax = (int) $m['ngram_max'];
        $this->sublinearTf = (bool) $m['sublinear_tf'];
        $this->version = $m['model_version'];
    }

    /** Must match clean_text() in sahayog_text.py exactly. */
    public static function clean(string $text): string
    {
        $t = strtolower($text);
        $t = preg_replace('~https?://\S+|www\.\S+~', ' ', $t);
        $t = preg_replace('~@[a-z0-9_]+~', ' ', $t);
        $t = preg_replace('~\brt\b~', ' ', $t);
        $t = preg_replace('~[^a-z0-9]+~', ' ', $t);
        $t = preg_replace('~([a-z])\1{2,}~', '$1$1', $t);
        return trim($t);
    }

    /** Tokens of 2+ characters, then 1..n-grams (like scikit-learn). */
    private function ngrams(string $clean): array
    {
        $tokens = array_values(array_filter(
            explode(' ', $clean),
            fn($w) => strlen($w) >= 2
        ));
        $grams = [];
        $n = count($tokens);
        for ($size = 1; $size <= $this->ngramMax; $size++) {
            for ($i = 0; $i + $size <= $n; $i++) {
                $grams[] = implode(' ', array_slice($tokens, $i, $size));
            }
        }
        return $grams;
    }

    /** TF-IDF vector as [term => value], L2-normalised, only known terms. */
    public function vectorise(string $clean): array
    {
        $counts = [];
        foreach ($this->ngrams($clean) as $g) {
            if (isset($this->terms[$g])) {
                $counts[$g] = ($counts[$g] ?? 0) + 1;
            }
        }
        $vec = [];
        $norm = 0.0;
        foreach ($counts as $term => $tf) {
            $tfw = $this->sublinearTf ? 1.0 + log($tf) : (float) $tf;
            $v = $tfw * $this->terms[$term][0];      // tf * idf
            $vec[$term] = $v;
            $norm += $v * $v;
        }
        if ($norm > 0) {
            $norm = sqrt($norm);
            foreach ($vec as $term => $v) {
                $vec[$term] = $v / $norm;
            }
        }
        return $vec;
    }

    /**
     * @return array{label:string, confidence:float, probabilities:array<string,float>,
     *               top_words:array<int,array{0:string,1:float}>, model_version:string}
     */
    public function predict(string $text, int $topN = 5): array
    {
        $vec = $this->vectorise(self::clean($text));
        $k = count($this->classes);

        $scores = $this->intercept;                    // start from b_k
        foreach ($vec as $term => $x) {
            $w = $this->terms[$term];
            for ($c = 0; $c < $k; $c++) {
                $scores[$c] += $x * $w[$c + 1];        // + x_j * w_kj
            }
        }
        // softmax (subtract max for numerical safety)
        $max = max($scores);
        $exp = array_map(fn($s) => exp($s - $max), $scores);
        $sum = array_sum($exp);
        $proba = array_map(fn($e) => $e / $sum, $exp);

        $best = array_keys($proba, max($proba))[0];

        // explanation: which words pushed the winning class up the most
        $contrib = [];
        foreach ($vec as $term => $x) {
            $contrib[$term] = $x * $this->terms[$term][$best + 1];
        }
        arsort($contrib);
        $top = [];
        foreach (array_slice($contrib, 0, $topN, true) as $term => $v) {
            if ($v > 0) {
                $top[] = [$term, round($v, 3)];
            }
        }

        return [
            'label' => $this->classes[$best],
            'confidence' => round($proba[$best], 4),
            'probabilities' => array_combine($this->classes, array_map(fn($p) => round($p, 4), $proba)),
            'top_words' => $top,
            'model_version' => $this->version,
        ];
    }
}
