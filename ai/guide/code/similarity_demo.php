<?php
// Run from the ai folder:  php php/similarity_demo.php
declare(strict_types=1);
require __DIR__ . '/SahayogClassifier.php';
require __DIR__ . '/SahayogRules.php';

$model = new SahayogClassifier(__DIR__ . '/../models/sahayog_model.json');
$vec = fn(string $t): array => $model->vectorise(SahayogClassifier::clean($t));

$pairs = [
    ['2 people trapped in collapsed house in Barhabise need ambulance',
     'Two people trapped under house Barhabise, please send ambulance'],
    ['We need food and tents for 50 families in Gorkha',
     'Gorkha: 50 families have no food or tents, please help'],
    ['Need water in Bhaktapur', 'Need food in Bhaktapur'],
    ['We need food and tents for 50 families in Gorkha',
     '2 people trapped in collapsed house in Barhabise need ambulance'],
];
foreach ($pairs as [$a, $b]) {
    printf("%.2f  %s\n      %s\n", SahayogRules::cosine($vec($a), $vec($b)), $a, $b);
}
