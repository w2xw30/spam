<?php
class Volunteer
{
    const SKILLS = ['medical', 'rescue', 'driving', 'cooking', 'shelter', 'counselling'];

    public static function profile($userId)
    {
        return Database::fetch('SELECT * FROM volunteer_profiles WHERE user_id = ?', [$userId]);
    }

    public static function saveProfile($userId, $skills, $district, $available)
    {
        Database::query(
            'INSERT INTO volunteer_profiles (user_id, skills, district, available) VALUES (?, ?, ?, ?)
             ON DUPLICATE KEY UPDATE skills = VALUES(skills), district = VALUES(district), available = VALUES(available)',
            [$userId, implode(',', $skills), $district, $available ? 1 : 0]
        );
    }

    public static function team($userId)
    {
        return Database::fetch(
            'SELECT t.* FROM teams t JOIN team_members tm ON tm.team_id = t.id WHERE tm.user_id = ? LIMIT 1',
            [$userId]
        );
    }

    // incidents assigned to the volunteer's team
    public static function tasks($teamId)
    {
        return Database::fetchAll(
            "SELECT i.*, p.name AS place_name, p.district, a.assigned_at, a.eta_minutes
             FROM assignments a
             JOIN incidents i ON i.id = a.incident_id
             LEFT JOIN places p ON p.id = i.place_id
             WHERE a.team_id = ? AND a.completed_at IS NULL
             ORDER BY FIELD(i.urgency, 'critical','high','medium','low'), a.assigned_at",
            [$teamId]
        );
    }

    public static function confirm($incidentId, $userId, $result, $note)
    {
        Database::query(
            'INSERT INTO confirmations (incident_id, user_id, result, note) VALUES (?, ?, ?, ?)
             ON DUPLICATE KEY UPDATE result = VALUES(result), note = VALUES(note), created_at = NOW()',
            [$incidentId, $userId, $result, $note]
        );
    }
}
