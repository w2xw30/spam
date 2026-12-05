<?php
// Records important actions: who did what and when.
class Audit
{
    public static function log($action, $entity = null, $entityId = null)
    {
        Database::query(
            'INSERT INTO audit_log (user_id, action, entity, entity_id, ip) VALUES (?, ?, ?, ?, ?)',
            [Auth::id(), $action, $entity, $entityId, client_ip()]
        );
    }

    public static function recent($limit = 100)
    {
        return Database::fetchAll(
            'SELECT a.*, u.name AS user_name FROM audit_log a LEFT JOIN users u ON u.id = a.user_id
             ORDER BY a.created_at DESC LIMIT ' . (int)$limit
        );
    }
}
