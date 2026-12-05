<?php
class Organisation
{
    public static function all()
    {
        return Database::fetchAll(
            'SELECT o.*, (SELECT COUNT(*) FROM users u WHERE u.organisation_id = o.id) AS members
             FROM organisations o ORDER BY o.name'
        );
    }

    public static function create($name, $type, $contact)
    {
        Database::query('INSERT INTO organisations (name, type, contact) VALUES (?, ?, ?)', [$name, $type, $contact]);
    }

    public static function setVerified($id, $verified)
    {
        Database::query('UPDATE organisations SET verified = ? WHERE id = ?', [$verified ? 1 : 0, $id]);
    }
}
