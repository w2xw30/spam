<?php
// Runs the trained model (exported from Python as JSON) inside PHP.
// The maths is the same as scikit-learn's TfidfVectorizer + LogisticRegression.
class Classifier
{
    private static $model = null;

    private static function model()
    {
        if (self::$model === null) {
            $json = file_get_contents(STORAGE_DIR . '/model/sahayog_model.json');
            self::$model = json_decode($json, true);
        }
        return self::$model;
    }

    public static function vocab()
    {
        return self::model()['vocab'];
    }

    // macro-F1 on the 6 held-out disaster events and on the direct test messages (from train.py)
    public static function testScores()
    {
        return ['events' => self::model()['events_macro_f1'], 'direct' => self::model()['direct_macro_f1']];
    }

    public static function version()
    {
        return self::model()['version'];
    }

    // must match clean_text() in ai/src/common.py
    public static function clean($text)
    {
        $text = mb_strtolower($text, 'UTF-8');
        $text = preg_replace('~https?://\S+|www\.\S+~', ' ', $text);
        $text = preg_replace('/@\w+/', ' ', $text);
        $text = str_replace('&amp;', ' and ', $text);
        $text = preg_replace('/[^a-z0-9\s]/', ' ', $text);
        $text = preg_replace('/(.)\1{2,}/', '$1$1', $text);
        $text = preg_replace('/\s+/', ' ', $text);
        return trim($text);
    }

    // words of 2+ characters, then pairs of words (bigrams)
    public static function tokens($cleanText)
    {
        preg_match_all('/\b\w\w+\b/', $cleanText, $m);
        $words = $m[0];
        $terms = $words;
        for ($i = 0; $i < count($words) - 1; $i++) {
            $terms[] = $words[$i] . ' ' . $words[$i + 1];
        }
        return $terms;
    }

    public static function predict($text)
    {
        $model = self::model();
        $vocab = $model['vocab'];

        // 1. count each known term
        $counts = [];
        foreach (self::tokens(self::clean($text)) as $term) {
            if (isset($vocab[$term])) {
                $index = $vocab[$term];
                $counts[$index] = ($counts[$index] ?? 0) + 1;
            }
        }

        // 2. TF-IDF weight: (1 + log(count)) * idf, then scale so the vector length is 1
        $weights = [];
        $sumSquares = 0;
        foreach ($counts as $index => $count) {
            $w = (1 + log($count)) * $model['idf'][$index];
            $weights[$index] = $w;
            $sumSquares += $w * $w;
        }
        $length = sqrt($sumSquares);
        if ($length > 0) {
            foreach ($weights as $index => $w) {
                $weights[$index] = $w / $length;
            }
        }

        // 3. one score per class = intercept + sum(weight * coefficient)
        $scores = [];
        foreach ($model['classes'] as $c => $class) {
            $score = $model['intercept'][$c];
            foreach ($weights as $index => $w) {
                $score += $w * $model['coef'][$c][$index];
            }
            $scores[$c] = $score;
        }

        // 4. softmax turns scores into probabilities that add up to 1
        $max = max($scores);
        $exp = array_map(fn($s) => exp($s - $max), $scores);
        $total = array_sum($exp);
        $probs = [];
        foreach ($model['classes'] as $c => $class) {
            $probs[$class] = $exp[$c] / $total;
        }
        arsort($probs);
        $category = array_key_first($probs);

        return [
            'category' => $category,
            'confidence' => round($probs[$category], 4),
            'probs' => array_map(fn($p) => round($p, 4), $probs),
            'top_words' => self::topWords($weights, array_search($category, $model['classes'])),
            'known_words' => count($counts),
        ];
    }

    // explainability: which words pushed the message towards the chosen class
    private static function topWords($weights, $classIndex)
    {
        $model = self::model();
        $terms = array_flip($model['vocab']);
        $effect = [];
        foreach ($weights as $index => $w) {
            $value = $w * $model['coef'][$classIndex][$index];
            if ($value > 0) {
                $effect[$terms[$index]] = round($value, 3);
            }
        }
        arsort($effect);
        return array_slice($effect, 0, 5, true);
    }
}
