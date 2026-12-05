<?php
// menu links depend on who is logged in
$links = [];
$role = $user['role'] ?? null;

if ($role === null) {
    $links = ['/report' => 'Report a need', '/track' => 'Track', '/map' => 'Map'];
} elseif ($role === 'reporter') {
    $links = ['/report' => 'Report a need', '/my-reports' => 'My reports', '/map' => 'Map'];
} elseif ($role === 'volunteer') {
    $links = ['/volunteer' => 'My tasks', '/incidents' => 'Incidents', '/map' => 'Map', '/report' => 'Report'];
} else {
    $links = ['/incidents' => 'Incidents', '/report/bulk' => 'Bulk paste', '/report' => 'New report',
              '/map' => 'Map', '/dashboard' => 'Dashboard'];
    if ($role === 'admin') {
        $links['/admin'] = 'Admin';
    }
}
$current = request_path();
?>
<nav class="nav" aria-label="Main">
    <?php foreach ($links as $path => $text): ?>
        <a href="<?= url($path) ?>" <?= ($current === $path || ($path !== '/' && str_starts_with($current, $path . '/'))) ? 'aria-current="page"' : '' ?>><?= e($text) ?></a>
    <?php endforeach; ?>

    <?php if ($user): ?>
        <span class="nav-user"><?= e($user['name']) ?> <span class="muted">· <?= e($role) ?></span></span>
        <form method="post" action="<?= url('/logout') ?>" class="inline">
            <?= Csrf::field() ?>
            <button type="submit" class="link-button">Log out</button>
        </form>
    <?php else: ?>
        <a href="<?= url('/login') ?>" class="nav-login">Log in</a>
    <?php endif; ?>
</nav>
