<?php
// Run from the ai folder:  php php/rules_test.php
declare(strict_types=1);
require __DIR__ . '/SahayogClassifier.php';
require __DIR__ . '/SahayogRules.php';

$model = new SahayogClassifier(__DIR__ . '/../models/sahayog_model.json');
$rules = new SahayogRules(__DIR__ . '/../models/places.csv');
$c = fn(string $t): string => SahayogClassifier::clean($t);

$pass = 0;
$fail = 0;
function check(string $name, mixed $got, mixed $want): void
{
    global $pass, $fail;
    if ($got === $want) {
        $pass++;
    } else {
        $fail++;
        echo "FAIL $name\n  got:  " . json_encode($got) . "\n  want: " . json_encode($want) . "\n";
    }
}

// need types
check('needs rescue+medical', $rules->needTypes($c('2 people trapped under a collapsed house, need ambulance')), ['rescue', 'medical']);
check('needs food+water+shelter', $rules->needTypes($c('We need food, drinking water and tents')), ['food', 'water', 'shelter']);
check('needs rescue (choppers)', $rules->needTypes($c('Survivors not rescued yet. Need 3 choppers please')), ['rescue']);
check('needs none', $rules->needTypes($c('Praying for Nepal')), []);
// people count
check('people digits', $rules->peopleCount($c('2 people trapped')), 2);
check('people words', $rules->peopleCount($c('three children are missing')), 3);
check('people jana', $rules->peopleCount($c('5 jana ghaite')), 5);
check('people families', $rules->peopleCount($c('food for 50 families in Gorkha')), 50);
check('people adjective', $rules->peopleCount($c('20 elderly people stuck')), 20);
check('people none', $rules->peopleCount($c('road blocked in 2 places')), null);
// urgency
check('urgency critical', $rules->urgency($c('2 people trapped'), 'request', ['rescue'], 2)['level'], 'CRITICAL');
check('urgency critical (not rescued)', $rules->urgency($c('survivors not rescued yet'), 'damage', ['rescue'], null)['level'], 'CRITICAL');
check('urgency high', $rules->urgency($c('injured man needs help'), 'request', ['medical'], null)['level'], 'HIGH');
check('urgency medium', $rules->urgency($c('we need tents'), 'request', ['shelter'], null)['level'], 'MEDIUM');
check('urgency low', $rules->urgency($c('praying for nepal'), 'not_actionable', [], null)['level'], 'LOW');
// places
check('place exact', $rules->place($c('house collapsed in Barhabise'))['name'] ?? null, 'Barhabise');
check('place typo', $rules->place($c('house collapsed in Barhabse'))['name'] ?? null, 'Barhabise');
check('place two words', $rules->place($c('flooding in Madhyapur Thimi'))['name'] ?? null, 'Madhyapur Thimi');
check('place district decides', $rules->place($c('Annapurna rural municipality, Myagdi'))['district'] ?? null, 'Myagdi');
check('place none', $rules->place($c('need help please')), null);
// duplicates
$report = function (string $text, int $minutes) use ($model, $rules, $c): array {
    $clean = $c($text);
    return ['vector' => $model->vectorise($clean), 'place' => $rules->place($clean)['name'] ?? null,
            'needs' => $rules->needTypes($clean), 'time' => $minutes * 60];
};
$a = $report('2 people trapped in collapsed house in Barhabise need ambulance', 0);
$b = $report('Two people trapped under house Barhabise, please send ambulance', 40);
$d = $report('Need food in Barhabise', 50);
$e = $report('Two people trapped under house Barhabise, please send ambulance', 60 * 30);
check('duplicate: same incident', SahayogRules::isDuplicate($a, $b), true);
check('not duplicate: different need', SahayogRules::isDuplicate($a, $d), false);
check('not duplicate: 30 hours later', SahayogRules::isDuplicate($a, $e), false);

echo "\n$pass passed, $fail failed\n";
