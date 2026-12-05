<?php
// Fills the database with DEMO messages (written by us for testing, not real reports).
// Every message goes through the real pipeline, so predictions, duplicates and trust scores are real.
// Run after loading database/schema.sql, seed_places.sql and seed_demo.sql:
//   php scripts/seed_messages.php

require dirname(__DIR__) . '/app/bootstrap.php';

$reporter = User::find(5);    // Ram Reporter
$messages = [
    // [text, channel, reporter?, phone]
    ['2 people trapped under a collapsed house in Barhabise, Sindhupalchok. Need rescue team and ambulance now', 'web', true, null],
    ['Barhabise ma ghar dhalyo, 2 jana thichiyeko, please send rescue team urgently', 'sms', false, '9841000011'],
    ['House collapsed in Barhabise, two people stuck inside, we need help to get them out', 'paste', false, null],
    ['Need food and drinking water for 40 families in Melamchi, the road is blocked since yesterday', 'web', true, null],
    ['Melamchi flood: around 40 families have no food or clean water. Please help', 'hotline', false, '9851000022'],
    ['Bridge over Indrawati river destroyed near Melamchi, vehicles cannot pass', 'paste', false, null],
    ['Elderly woman injured and bleeding in Kirtipur after wall fell, needs ambulance', 'sms', false, '9803000033'],
    ['15 people displaced in Bhaktapur, houses flooded, they need tents and blankets tonight', 'web', true, null],
    ['Our youth club is collecting rice and blankets for flood victims in Lalitpur, volunteers welcome', 'paste', false, null],
    ['Landslide in Gorkha Aarughat buried 3 houses, people missing, need rescue', 'hotline', false, '9846000044'],
    ['Pregnant woman in Dhading needs to reach hospital, road blocked by landslide', 'sms', false, '9808000055'],
    ['Praying for everyone affected by the floods in Kathmandu, stay safe', 'paste', false, null],
    ['Urgent!! send money to esewa 9800000000 for flood victims, account number 0123456789012', 'paste', false, null],
    ['Need medicine and first aid kits in Sankhu, 10 people injured', 'web', true, null],
    ['Water level rising fast in Balaju, 5 families stranded on roofs, rescue needed', 'sms', false, '9813000066'],
    ['Electricity poles fallen and road damaged in Thimi after heavy rain', 'paste', false, null],
];

$created = [];
foreach ($messages as [$text, $channel, $useReporter, $phone]) {
    $result = IntakeService::submit($text, $channel, [
        'reporter' => $useReporter ? $reporter : null,
        'contact_phone' => $phone,
    ]);
    $a = $result['analysis'];
    printf("#%-3d %-8s %-16s %-9s %-14s trust %3d %s\n", $result['incident_id'], $channel, $a['category'],
        $a['urgency'], $a['place']['name'] ?? '-', $result['trust']['score'], $result['merged'] ? '(merged)' : '');
    $created[] = $result['incident_id'];
}

// move a few incidents along so the dashboard and volunteer pages have something to show
$coordinator = 2;
$ids = array_values(array_unique($created));
Incident::changeStatus($ids[0], 'verified', $coordinator, 'Called back, confirmed', Incident::find($ids[0])['version']);
Database::query('UPDATE incidents SET status = ?, version = version + 1 WHERE id = ?', ['assigned', $ids[0]]);
Database::query('INSERT INTO assignments (incident_id, team_id, assigned_by, assigned_at, eta_minutes) VALUES (?, 1, ?, NOW(), 40)', [$ids[0], $coordinator]);
Incident::addHistory($ids[0], 'verified', 'assigned', $coordinator, 'Assigned to NRN Rescue Team A');

Incident::changeStatus($ids[1], 'verified', $coordinator, null, Incident::find($ids[1])['version']);
Incident::changeStatus($ids[3], 'verified', $coordinator, null, Incident::find($ids[3])['version']);

// pretend one incident was reported 3 hours ago and resolved in 2 hours, for the response-time table
$old = $ids[4];
Database::query('UPDATE incidents SET created_at = NOW() - INTERVAL 3 HOUR WHERE id = ?', [$old]);
Incident::changeStatus($old, 'verified', $coordinator, null, Incident::find($old)['version']);
Database::query('INSERT INTO assignments (incident_id, team_id, assigned_by, assigned_at, completed_at) VALUES (?, 4, ?, NOW() - INTERVAL 150 MINUTE, NOW() - INTERVAL 60 MINUTE)', [$old, $coordinator]);
Database::query("UPDATE incidents SET status = 'resolved', version = version + 1 WHERE id = ?", [$old]);
Database::query("INSERT INTO status_history (incident_id, from_status, to_status, changed_by, changed_at) VALUES (?, 'verified', 'assigned', ?, NOW() - INTERVAL 150 MINUTE), (?, 'assigned', 'resolved', ?, NOW() - INTERVAL 60 MINUTE)", [$old, $coordinator, $old, $coordinator]);

echo "\nDone. " . count($ids) . " incidents from " . count($messages) . " messages.\n";
