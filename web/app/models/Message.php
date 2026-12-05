<?php
class Message
{
    public static function create($d)
    {
        Database::query(
            'INSERT INTO messages (channel, raw_text, reporter_id, contact_name, contact_phone, photo_path, photo_hash,
                                   photo_taken_at, lat, lng, ip_address)
             VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)',
            [$d['channel'], $d['raw_text'], $d['reporter_id'], $d['contact_name'], $d['contact_phone'],
             $d['photo_path'], $d['photo_hash'], $d['photo_taken_at'], $d['lat'], $d['lng'], $d['ip_address']]
        );
        return Database::lastId();
    }

    public static function find($id)
    {
        return Database::fetch('SELECT * FROM messages WHERE id = ?', [$id]);
    }

    public static function forIncident($incidentId)
    {
        return Database::fetchAll(
            'SELECT m.*, u.name AS reporter_name, p.category AS predicted, p.confidence, p.top_words
             FROM messages m
             JOIN incident_messages im ON im.message_id = m.id
             LEFT JOIN users u ON u.id = m.reporter_id
             LEFT JOIN predictions p ON p.message_id = m.id
             WHERE im.incident_id = ?
             ORDER BY m.received_at',
            [$incidentId]
        );
    }

    public static function recent($limit = 50)
    {
        return Database::fetchAll(
            'SELECT m.*, u.name AS reporter_name, im.incident_id
             FROM messages m
             LEFT JOIN users u ON u.id = m.reporter_id
             LEFT JOIN incident_messages im ON im.message_id = m.id
             ORDER BY m.received_at DESC LIMIT ' . (int)$limit
        );
    }

    public static function setHidden($id, $hidden)
    {
        Database::query('UPDATE messages SET hidden = ? WHERE id = ?', [$hidden ? 1 : 0, $id]);
    }
}
