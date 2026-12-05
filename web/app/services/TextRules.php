<?php
// Rule-based parts of the AI pipeline (not machine learning):
// need type, number of people and urgency.
class TextRules
{
    const NEED_WORDS = [
        'rescue'  => ['trapped', 'stuck', 'buried', 'rescue', 'collapsed', 'under rubble', 'drowning',
                      'swept away', 'roof', 'cannot get out', 'stranded', 'thichiyeko', 'fasiyeko', 'bachau'],
        'medical' => ['injured', 'injury', 'ambulance', 'hospital', 'medicine', 'doctor', 'bleeding', 'blood',
                      'pregnant', 'unconscious', 'fracture', 'wounded', 'first aid', 'ghaite', 'aushadhi'],
        'food'    => ['food', 'rice', 'hungry', 'drinking water', 'water', 'ration', 'milk', 'starving',
                      'khana', 'pani', 'chamal'],
        'shelter' => ['shelter', 'tent', 'tarpaulin', 'blanket', 'homeless', 'house destroyed',
                      'displaced', 'no place to stay', 'cold', 'ghar dhalyo', 'tripal'],
    ];

    const CRITICAL_WORDS = ['trapped', 'buried', 'stuck', 'under rubble', 'unconscious', 'bleeding', 'dying',
                            'drowning', 'swept away', 'not breathing', 'collapsed', 'thichiyeko', 'bachau', 'sos'];
    const HIGH_WORDS = ['injured', 'ambulance', 'urgent', 'urgently', 'emergency', 'pregnant', 'children',
                        'elderly', 'no food', 'no water', 'stranded', 'hospital', 'ghaite', 'turunt'];

    const NUMBER_WORDS = ['one' => 1, 'two' => 2, 'three' => 3, 'four' => 4, 'five' => 5, 'six' => 6,
                          'seven' => 7, 'eight' => 8, 'nine' => 9, 'ten' => 10, 'eleven' => 11, 'twelve' => 12,
                          'fifteen' => 15, 'twenty' => 20, 'thirty' => 30, 'fifty' => 50, 'hundred' => 100,
                          'dozen' => 12, 'dozens' => 24, 'hundreds' => 200];

    private static function contains($text, $phrase)
    {
        return preg_match('/\b' . preg_quote($phrase, '/') . '\b/', $text) === 1;
    }

    // returns e.g. ['rescue', 'medical'] in order of importance
    public static function needs($text)
    {
        $text = strtolower($text);
        $found = [];
        foreach (self::NEED_WORDS as $need => $words) {
            foreach ($words as $word) {
                if (self::contains($text, $word)) {
                    $found[] = $need;
                    break;
                }
            }
        }
        return $found;
    }

    public static function peopleCount($text)
    {
        $text = strtolower($text);
        $unit = '(people|persons|person|families|family|jana|individuals|children|kids|members|villagers|households|houses|students)';

        if (preg_match('/(\d{1,5})\s*\+?\s*' . $unit . '\b/', $text, $m)) {
            return (int)$m[1];
        }
        $words = implode('|', array_keys(self::NUMBER_WORDS));
        if (preg_match('/\b(' . $words . ')\s+(of\s+)?' . $unit . '\b/', $text, $m)) {
            return self::NUMBER_WORDS[$m[1]];
        }
        return null;
    }

    // critical / high / medium / low
    public static function urgency($text, $category, $needs, $people)
    {
        $text = strtolower($text);
        foreach (self::CRITICAL_WORDS as $word) {
            if (self::contains($text, $word)) {
                return 'critical';
            }
        }

        $points = 0;
        foreach (self::HIGH_WORDS as $word) {
            if (self::contains($text, $word)) {
                $points += 2;
            }
        }
        if ($category === 'request' || $category === 'people_affected') $points += 2;
        if (in_array('medical', $needs) || in_array('rescue', $needs)) $points += 2;
        if (in_array('food', $needs) || in_array('shelter', $needs)) $points += 1;
        if ($people !== null && $people >= 10) $points += 1;

        if ($points >= 5) return 'high';
        if ($points >= 2) return 'medium';
        return 'low';
    }

    // scam signs in donation requests
    public static function scamReasons($text)
    {
        $text = strtolower($text);
        $reasons = [];
        if (preg_match('/\b(esewa|khalti|ime pay|imepay|fonepay|connectips)\b/', $text)) {
            $reasons[] = 'asks for payment through a wallet app';
        }
        if (preg_match('/\b(account|a\/c|acc)\s*(no|number|num)?\.?\s*:?\s*\d{6,}/', $text)) {
            $reasons[] = 'contains a bank account number';
        }
        if (preg_match('/\b(send|transfer|deposit)\s+(money|cash|rs|npr|funds)\b/', $text)) {
            $reasons[] = 'asks to send money';
        }
        return $reasons;
    }

    // Same rule as is_clear_request() in ai/src/common.py. If you change one, change both.
    // The tweets taught the model that "rescue" usually means a rescue that already happened,
    // so "please send rescue team" can come out as help_offered. A clear ask + a need, and no offer words, is a request.
    const ASK_PHRASE = '/\b(please send|pls send|send (a |an |the )?(rescue|ambulance|doctor|boat|boats|helicopter)|we need|i need|we urgently need|need (a |an )?(rescue|ambulance|doctor)|rescue us|evacuate us)\b/';
    const NEED_WORD = '/\b(rescue|ambulance|doctor|medicine|medical|first aid|food|water|rice|tent|tents|tarpaulin|blanket|blankets|shelter|boat|boats|helicopter|evacuate|blood|insulin|help|trapped|stuck|stranded)\b/';
    const OFFER_WORD = '/\b(offering|offer|we can|i can|available|ready to|donate|donated|donation|free|volunteers welcome|distributed|delivering|deployed|reached|arrived|rescued|anyone who)\b/';

    // $cleaned must already be cleaned with Classifier::clean()
    public static function isClearRequest($cleaned)
    {
        return preg_match(self::ASK_PHRASE, $cleaned) && preg_match(self::NEED_WORD, $cleaned)
            && !preg_match(self::OFFER_WORD, $cleaned);
    }
}
