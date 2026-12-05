<?php
class User
{
    const ROLES = ['reporter', 'volunteer', 'coordinator', 'operator', 'admin'];

    public static function find($id)
    {
        return Database::fetch('SELECT * FROM users WHERE id = ?', [$id]);
    }

    public static function findByEmail($email)
    {
        return Database::fetch('SELECT * FROM users WHERE email = ?', [$email]);
    }

    public static function create($data)
    {
        Database::query(
            'INSERT INTO users (name, email, phone, password_hash, role, verify_code) VALUES (?, ?, ?, ?, ?, ?)',
            [$data['name'], $data['email'], $data['phone'], password_hash($data['password'], PASSWORD_DEFAULT),
             $data['role'], $data['verify_code']]
        );
        return Database::lastId();
    }

    public static function all()
    {
        return Database::fetchAll(
            'SELECT u.*, o.name AS organisation FROM users u LEFT JOIN organisations o ON o.id = u.organisation_id ORDER BY u.created_at DESC'
        );
    }

    public static function update($id, $role, $active, $organisationId)
    {
        Database::query('UPDATE users SET role = ?, is_active = ?, organisation_id = ? WHERE id = ?',
            [$role, $active, $organisationId ?: null, $id]);
    }

    // how many of this person's earlier reports turned out real or fake
    public static function reportHistory($userId, $exceptIncidentId)
    {
        $row = Database::fetch(
            "SELECT SUM(i.status IN ('verified','assigned','on_the_way','resolved')) AS verified,
                    SUM(i.status = 'fake') AS fake
             FROM incidents i
             WHERE i.id <> ? AND i.id IN (
                SELECT im.incident_id FROM incident_messages im JOIN messages m ON m.id = im.message_id WHERE m.reporter_id = ?)",
            [$exceptIncidentId, $userId]
        );
        return ['verified' => (int)$row['verified'], 'fake' => (int)$row['fake']];
    }
}
