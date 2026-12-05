<?php
// The full pipeline for every new message, whatever channel it came from:
// classify -> rules -> place -> save message -> merge duplicate or create incident -> trust score.
class IntakeService
{
    const URGENCY_ORDER = ['low' => 1, 'medium' => 2, 'high' => 3, 'critical' => 4];

    // analyse only, nothing saved (used for the live suggestion while typing)
    public static function analyse($text)
    {
        $prediction = Classifier::predict($text);
        $needs = TextRules::needs($text);
        $people = TextRules::peopleCount($text);
        $place = PlaceMatcher::match($text);

        // the model answers first, then the request rule can correct it (and we say so)
        $category = $prediction['category'];
        $rule = null;
        if ($category !== 'request' && TextRules::isClearRequest(Classifier::clean($text))) {
            $rule = 'The message clearly asks for help, so it was changed from ' . label($category) . ' to Request.';
            $category = 'request';
        }

        return [
            'category' => $category,
            'model_category' => $prediction['category'],
            'rule' => $rule,
            // below 50% the model is guessing, so the coordinator should look closely
            'unsure' => $rule === null && $prediction['confidence'] < 0.5,
            'confidence' => $prediction['confidence'],
            'probs' => $prediction['probs'],
            'top_words' => $prediction['top_words'],
            'needs' => $needs,
            'people_count' => $people,
            'urgency' => TextRules::urgency($text, $category, $needs, $people),
            'place' => $place ? [
                'id' => (int)$place['id'], 'name' => $place['name'], 'district' => $place['district'],
                'lat' => (float)$place['lat'], 'lng' => (float)$place['lng'], 'match' => $place['how'],
            ] : null,
            'scam_reasons' => TextRules::scamReasons($text),
            'model_version' => Classifier::version(),
        ];
    }

    /**
     * $options: reporter (user row or null), contact_name, contact_phone, lat, lng, photo
     */
    public static function submit($text, $channel, $options = [])
    {
        $analysis = self::analyse($text);
        $reporter = $options['reporter'] ?? null;

        // no place in the text but the phone sent a location: use the nearest municipality
        if (!$analysis['place'] && !empty($options['lat']) && !empty($options['lng'])) {
            $near = Place::nearest($options['lat'], $options['lng']);
            if ($near) {
                $analysis['place'] = ['id' => (int)$near['id'], 'name' => $near['name'], 'district' => $near['district'],
                    'lat' => (float)$near['lat'], 'lng' => (float)$near['lng'], 'match' => 'gps'];
            }
        }
        $placeId = $analysis['place']['id'] ?? null;

        $db = Database::get();
        $db->beginTransaction();
        try {
            $photo = $options['photo'] ?? null;
            $messageId = Message::create([
                'channel' => $channel,
                'raw_text' => $text,
                'reporter_id' => $reporter['id'] ?? null,
                'contact_name' => $options['contact_name'] ?? null,
                'contact_phone' => $options['contact_phone'] ?? null,
                'photo_path' => $photo['path'] ?? null,
                'photo_hash' => $photo['hash'] ?? null,
                'photo_taken_at' => $photo['taken_at'] ?? null,
                'lat' => $options['lat'] ?? null,
                'lng' => $options['lng'] ?? null,
                'ip_address' => client_ip(),
            ]);

            Database::query(
                'INSERT INTO predictions (message_id, category, confidence, top_words, model_version) VALUES (?, ?, ?, ?, ?)',
                [$messageId, $analysis['model_category'], $analysis['confidence'], json_encode($analysis['top_words']), $analysis['model_version']]
            );

            $duplicate = DuplicateFinder::find($placeId, $analysis['needs'], $text);
            if ($duplicate) {
                $incidentId = $duplicate['incident_id'];
                self::mergeInto($incidentId, $messageId, $analysis);
            } else {
                $incidentId = Incident::create([
                    'category' => $analysis['category'],
                    'needs' => implode(',', $analysis['needs']),
                    'urgency' => $analysis['urgency'],
                    'place_id' => $placeId,
                    'people_count' => $analysis['people_count'],
                    'summary' => mb_substr($text, 0, 250),
                ]);
                Database::query('INSERT INTO incident_messages (incident_id, message_id) VALUES (?, ?)', [$incidentId, $messageId]);
                Incident::addHistory($incidentId, null, 'new', $reporter['id'] ?? null, 'Received via ' . $channel);
            }

            $trust = self::recalculateTrust($incidentId);
            $db->commit();
        } catch (Exception $e) {
            $db->rollBack();
            throw $e;
        }

        return [
            'incident_id' => $incidentId,
            'message_id' => $messageId,
            'merged' => (bool)$duplicate,
            'similarity' => $duplicate['similarity'] ?? null,
            'analysis' => $analysis,
            'trust' => $trust,
        ];
    }

    private static function mergeInto($incidentId, $messageId, $analysis)
    {
        $incident = Incident::find($incidentId);
        Database::query('INSERT INTO incident_messages (incident_id, message_id) VALUES (?, ?)', [$incidentId, $messageId]);

        // keep the highest urgency, add any new needs, keep the biggest people count
        $urgency = self::URGENCY_ORDER[$analysis['urgency']] > self::URGENCY_ORDER[$incident['urgency']]
            ? $analysis['urgency'] : $incident['urgency'];
        $needs = array_unique(array_filter(array_merge(explode(',', $incident['needs']), $analysis['needs'])));
        $people = max((int)$incident['people_count'], (int)$analysis['people_count']) ?: null;

        Database::query(
            'UPDATE incidents SET report_count = report_count + 1, urgency = ?, needs = ?, people_count = ? WHERE id = ?',
            [$urgency, implode(',', $needs), $people, $incidentId]
        );
    }

    // gather all evidence for an incident and save the new score + reasons
    public static function recalculateTrust($incidentId)
    {
        $incident = Incident::find($incidentId);
        $messages = Database::fetchAll(
            'SELECT m.* FROM messages m JOIN incident_messages im ON im.message_id = m.id WHERE im.incident_id = ? ORDER BY m.id',
            [$incidentId]
        );
        $first = $messages[0];
        $reporter = $first['reporter_id'] ? User::find($first['reporter_id']) : null;

        $scam = [];
        $photoReused = false;
        $photoTakenAt = null;
        foreach ($messages as $m) {
            $scam = array_merge($scam, TextRules::scamReasons($m['raw_text']));
            if ($m['photo_hash']) {
                $photoTakenAt = $photoTakenAt ?: $m['photo_taken_at'];
                $other = Database::fetch(
                    'SELECT COUNT(*) AS n FROM messages m JOIN incident_messages im ON im.message_id = m.id
                     WHERE m.photo_hash = ? AND im.incident_id <> ?',
                    [$m['photo_hash'], $incidentId]
                );
                $photoReused = $photoReused || $other['n'] > 0;
            }
        }

        $confirm = Database::fetch(
            "SELECT SUM(result = 'confirmed') AS confirmed, SUM(result = 'not_found') AS not_found
             FROM confirmations WHERE incident_id = ?",
            [$incidentId]
        );

        $result = TrustScorer::score([
            'reporter' => $reporter,
            'history' => $reporter ? User::reportHistory($reporter['id'], $incidentId) : [],
            'scam_reasons' => array_unique($scam),
            'category' => $incident['category'],
            'place' => $incident['place_id'],
            'in_zone' => $incident['district'] ? Zone::isActive($incident['district']) : false,
            'photo_reused' => $photoReused,
            'photo_taken_at' => $photoTakenAt,
            'report_count' => (int)$incident['report_count'],
            'confirmed' => (int)$confirm['confirmed'],
            'not_found' => (int)$confirm['not_found'],
        ]);

        Database::query('DELETE FROM trust_signals WHERE incident_id = ?', [$incidentId]);
        foreach ($result['signals'] as [$name, $points, $reason]) {
            Database::query('INSERT INTO trust_signals (incident_id, signal_name, points, reason) VALUES (?, ?, ?, ?)',
                [$incidentId, $name, $points, $reason]);
        }
        Database::query('UPDATE incidents SET trust_score = ? WHERE id = ?', [$result['score'], $incidentId]);
        return $result;
    }
}
