<?php
// Limits how often something can happen, e.g. 5 login attempts per 15 minutes.
class RateLimiter
{
    public static function tooMany($key, $maxHits, $minutes)
    {
        $row = Database::fetch(
            'SELECT COUNT(*) AS hits FROM rate_limits WHERE limit_key = ? AND hit_at > NOW() - INTERVAL ? MINUTE',
            [$key, $minutes]
        );
        return $row['hits'] >= $maxHits;
    }

    public static function hit($key)
    {
        Database::query('INSERT INTO rate_limits (limit_key) VALUES (?)', [$key]);
        // clean old rows now and then
        if (random_int(1, 50) === 1) {
            Database::query('DELETE FROM rate_limits WHERE hit_at < NOW() - INTERVAL 1 DAY');
        }
    }

    public static function clear($key)
    {
        Database::query('DELETE FROM rate_limits WHERE limit_key = ?', [$key]);
    }
}
