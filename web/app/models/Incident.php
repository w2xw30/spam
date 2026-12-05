<?php
class Incident
{
    const CATEGORIES = ['request', 'people_affected', 'damage', 'help_offered', 'not_actionable'];
    const URGENCIES = ['critical', 'high', 'medium', 'low'];
    const STATUSES = ['new', 'verified', 'assigned', 'on_the_way', 'resolved', 'fake'];

    // which status can follow which (same rules as Status.java in the Relief Desk)
    const NEXT_STATUS = [
        'new' => ['verified', 'fake'],
        'verified' => ['assigned', 'resolved', 'fake'],
        'assigned' => ['on_the_way', 'resolved'],
        'on_the_way' => ['resolved'],
        'resolved' => [],
        'fake' => ['new'],
    ];

    const SELECT = 'SELECT i.*, p.name AS place_name, p.district, p.lat, p.lng FROM incidents i LEFT JOIN places p ON p.id = i.place_id';

    public static function find($id)
    {
        return Database::fetch(self::SELECT . ' WHERE i.id = ?', [$id]);
    }

    public static function create($d)
    {
        Database::query(
            'INSERT INTO incidents (category, needs, urgency, place_id, people_count, summary) VALUES (?, ?, ?, ?, ?, ?)',
            [$d['category'], $d['needs'], $d['urgency'], $d['place_id'], $d['people_count'], $d['summary']]
        );
        return Database::lastId();
    }

    // list page: filters + pagination. Returns [rows, total]
    public static function search($filters, $page, $perPage, $onlyStatuses = null)
    {
        $where = [];
        $params = [];

        if (!empty($filters['q'])) {
            $where[] = '(i.summary LIKE ? OR p.name LIKE ?)';
            $params[] = '%' . $filters['q'] . '%';
            $params[] = '%' . $filters['q'] . '%';
        }
        foreach (['category', 'urgency', 'status'] as $field) {
            if (!empty($filters[$field])) {
                $where[] = "i.$field = ?";
                $params[] = $filters[$field];
            }
        }
        if (!empty($filters['district'])) {
            $where[] = 'p.district = ?';
            $params[] = $filters['district'];
        }
        if ($onlyStatuses) {
            $where[] = 'i.status IN (' . implode(',', array_fill(0, count($onlyStatuses), '?')) . ')';
            $params = array_merge($params, $onlyStatuses);
        }

        $whereSql = $where ? ' WHERE ' . implode(' AND ', $where) : '';
        $total = Database::fetch('SELECT COUNT(*) AS n FROM incidents i LEFT JOIN places p ON p.id = i.place_id' . $whereSql, $params)['n'];

        $offset = ($page - 1) * $perPage;
        $rows = Database::fetchAll(
            self::SELECT . $whereSql .
            " ORDER BY FIELD(i.status, 'new', 'verified', 'assigned', 'on_the_way', 'resolved', 'fake'),
                       FIELD(i.urgency, 'critical', 'high', 'medium', 'low'), i.created_at DESC
              LIMIT $perPage OFFSET $offset",
            $params
        );
        return [$rows, (int)$total];
    }

    // incidents a reporter sent
    public static function forReporter($userId)
    {
        return Database::fetchAll(
            self::SELECT . ' WHERE i.id IN (SELECT im.incident_id FROM incident_messages im
                                             JOIN messages m ON m.id = im.message_id WHERE m.reporter_id = ?)
             ORDER BY i.created_at DESC',
            [$userId]
        );
    }

    // change status with optimistic locking: fails if someone else changed it first
    public static function changeStatus($id, $to, $userId, $note, $version)
    {
        $incident = self::find($id);
        if (!$incident || !in_array($to, self::NEXT_STATUS[$incident['status']])) {
            return 'This status change is not allowed.';
        }
        $stmt = Database::query(
            'UPDATE incidents SET status = ?, version = version + 1 WHERE id = ? AND version = ?',
            [$to, $id, $version]
        );
        if ($stmt->rowCount() === 0) {
            return 'Someone else updated this incident. Refresh and try again.';
        }
        self::addHistory($id, $incident['status'], $to, $userId, $note);
        return null;
    }

    public static function addHistory($id, $from, $to, $userId, $note)
    {
        Database::query(
            'INSERT INTO status_history (incident_id, from_status, to_status, changed_by, note) VALUES (?, ?, ?, ?, ?)',
            [$id, $from, $to, $userId, $note]
        );
    }

    public static function history($id)
    {
        return Database::fetchAll(
            'SELECT h.*, u.name AS user_name FROM status_history h LEFT JOIN users u ON u.id = h.changed_by
             WHERE h.incident_id = ? ORDER BY h.changed_at, h.id',
            [$id]
        );
    }

    public static function trustSignals($id)
    {
        return Database::fetchAll('SELECT * FROM trust_signals WHERE incident_id = ? ORDER BY points DESC', [$id]);
    }

    public static function assignment($id)
    {
        return Database::fetch(
            'SELECT a.*, t.name AS team_name FROM assignments a JOIN teams t ON t.id = a.team_id
             WHERE a.incident_id = ? ORDER BY a.assigned_at DESC LIMIT 1',
            [$id]
        );
    }

    // for the map: verified and open incidents with a place
    public static function forMap($filters)
    {
        $where = "i.status IN ('new','verified','assigned','on_the_way') AND i.place_id IS NOT NULL AND i.category <> 'not_actionable'";
        $params = [];
        foreach (['category', 'urgency'] as $field) {
            if (!empty($filters[$field])) {
                $where .= " AND i.$field = ?";
                $params[] = $filters[$field];
            }
        }
        return Database::fetchAll(self::SELECT . " WHERE $where ORDER BY i.created_at DESC LIMIT 500", $params);
    }

    // public map: only counts per district, only verified incidents, no text
    public static function publicDistrictCounts()
    {
        return Database::fetchAll(
            "SELECT p.district, COUNT(*) AS incidents, AVG(d.lat) AS lat, AVG(d.lng) AS lng
             FROM incidents i
             JOIN places p ON p.id = i.place_id
             JOIN places d ON d.district = p.district AND d.type = 'district'
             WHERE i.status IN ('verified','assigned','on_the_way')
             GROUP BY p.district"
        );
    }
}
