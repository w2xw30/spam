<?php
// Active disaster zones, defined by the admin.
class Zone
{
    public static function all()
    {
        return Database::fetchAll('SELECT * FROM disaster_zones ORDER BY active_from DESC');
    }

    public static function isActive($district)
    {
        $row = Database::fetch(
            'SELECT COUNT(*) AS n FROM disaster_zones
             WHERE district = ? AND active_from <= CURDATE() AND (active_to IS NULL OR active_to >= CURDATE())',
            [$district]
        );
        return $row['n'] > 0;
    }

    public static function create($name, $type, $district, $from, $userId)
    {
        Database::query(
            'INSERT INTO disaster_zones (name, disaster_type, district, active_from, created_by) VALUES (?, ?, ?, ?, ?)',
            [$name, $type, $district, $from, $userId]
        );
    }

    public static function end($id)
    {
        Database::query('UPDATE disaster_zones SET active_to = CURDATE() - INTERVAL 1 DAY WHERE id = ?', [$id]);
    }
}
