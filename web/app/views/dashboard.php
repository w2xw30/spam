<?php
$title = 'Dashboard';
$maxDistrict = max(array_column($byDistrict, 'incidents') ?: [1]);
$maxCategory = max(array_column($byCategory, 'n') ?: [1]);
?>
<div class="page-head">
    <div>
        <h1>Dashboard</h1>
        <p>Model <?= e($modelInfo['version']) ?> · macro-F1 on unseen disaster events: <?= e($modelInfo['scores']['events']) ?>, on direct test messages: <?= e($modelInfo['scores']['direct']) ?> · <?= (int)$corrections ?> coordinator corrections saved</p>
    </div>
</div>

<div class="stats">
    <div class="stat"><div class="stat-value"><?= (int)$totals['new_count'] ?></div><div class="stat-label">Waiting to be checked</div></div>
    <div class="stat"><div class="stat-value"><?= (int)$totals['active'] ?></div><div class="stat-label">Verified or in progress</div></div>
    <div class="stat"><div class="stat-value"><?= (int)$totals['critical'] ?></div><div class="stat-label">Critical and open</div></div>
    <div class="stat"><div class="stat-value"><?= (int)$totals['resolved'] ?></div><div class="stat-label">Resolved</div></div>
</div>

<div class="two-col">
    <div>
        <h2>Open needs by district</h2>
        <?php if (!$byDistrict): ?><p class="muted">No open incidents with a known place.</p><?php endif; ?>
        <?php foreach ($byDistrict as $d): ?>
            <div class="bar-row">
                <span><?= e($d['district']) ?></span>
                <progress max="<?= (int)$maxDistrict ?>" value="<?= (int)$d['incidents'] ?>"></progress>
                <span class="right"><?= (int)$d['incidents'] ?></span>
            </div>
        <?php endforeach; ?>
        <p class="small muted">From the SQL view <span class="mono">v_needs_by_district</span>.</p>
    </div>
    <div>
        <h2>Open incidents by type</h2>
        <?php foreach ($byCategory as $c): ?>
            <div class="bar-row">
                <span><?= e(label($c['category'])) ?></span>
                <progress max="<?= (int)$maxCategory ?>" value="<?= (int)$c['n'] ?>"></progress>
                <span class="right"><?= (int)$c['n'] ?></span>
            </div>
        <?php endforeach; ?>
    </div>
</div>

<h2>Response time by urgency</h2>
<div class="table-wrap">
    <table>
        <thead><tr><th>Urgency</th><th class="num">Incidents assigned</th><th class="num">Avg. minutes to assign</th><th class="num">Avg. minutes to resolve</th></tr></thead>
        <tbody>
        <?php foreach ($responseTimes as $r): ?>
            <tr>
                <td><?= urgency_badge($r['urgency']) ?></td>
                <td class="num"><?= (int)$r['assigned'] ?></td>
                <td class="num"><?= $r['avg_assign_min'] !== null ? (int)$r['avg_assign_min'] : '-' ?></td>
                <td class="num"><?= $r['avg_resolve_min'] !== null ? (int)$r['avg_resolve_min'] : '-' ?></td>
            </tr>
        <?php endforeach; ?>
        </tbody>
    </table>
</div>

<div class="two-col">
    <div>
        <h2>Messages by channel</h2>
        <div class="table-wrap">
            <table>
                <tbody>
                <?php foreach ($byChannel as $c): ?>
                    <tr><td><?= e(label($c['channel'])) ?></td><td class="num"><?= (int)$c['n'] ?></td></tr>
                <?php endforeach; ?>
                </tbody>
            </table>
        </div>
    </div>
    <div>
        <h2>Low stock</h2>
        <?php if (!$lowStock): ?>
            <p class="muted">All supplies are above their minimum.</p>
        <?php else: ?>
            <div class="table-wrap">
                <table>
                    <tbody>
                    <?php foreach ($lowStock as $s): ?>
                        <tr><td><?= e($s['item_name']) ?></td><td class="num minus"><?= (int)$s['stock'] ?> <?= e($s['unit']) ?></td></tr>
                    <?php endforeach; ?>
                    </tbody>
                </table>
            </div>
        <?php endif; ?>
        <p class="small muted">Stock is managed in the Relief Desk app.</p>
    </div>
</div>
