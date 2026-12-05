<?php
$title = 'Incidents';
// keep the filters when moving between pages
$query = function ($page) use ($filters) {
    return url('/incidents') . '?' . http_build_query(array_filter($filters + ['page' => $page]));
};
?>
<div class="page-head">
    <div>
        <h1>Incidents</h1>
        <p><?= $total ?> found. New ones first, then by urgency.</p>
    </div>
</div>

<form method="get" action="<?= url('/incidents') ?>" class="filters" role="search">
    <input type="search" name="q" value="<?= e($filters['q']) ?>" placeholder="Search message or place" aria-label="Search">
    <select name="category" aria-label="Type">
        <option value="">All types</option>
        <?php foreach (Incident::CATEGORIES as $c): ?>
            <option value="<?= $c ?>" <?= selected($filters['category'], $c) ?>><?= e(label($c)) ?></option>
        <?php endforeach; ?>
    </select>
    <select name="urgency" aria-label="Urgency">
        <option value="">Any urgency</option>
        <?php foreach (Incident::URGENCIES as $u): ?>
            <option value="<?= $u ?>" <?= selected($filters['urgency'], $u) ?>><?= e(label($u)) ?></option>
        <?php endforeach; ?>
    </select>
    <select name="district" aria-label="District">
        <option value="">All districts</option>
        <?php foreach ($districts as $d): ?>
            <option value="<?= e($d) ?>" <?= selected($filters['district'], $d) ?>><?= e($d) ?></option>
        <?php endforeach; ?>
    </select>
    <select name="status" aria-label="Status">
        <option value="">Any status</option>
        <?php foreach (Incident::STATUSES as $s): ?>
            <option value="<?= $s ?>" <?= selected($filters['status'], $s) ?>><?= e(label($s)) ?></option>
        <?php endforeach; ?>
    </select>
    <button type="submit" class="secondary">Filter</button>
</form>

<?php if (!$incidents): ?>
    <div class="empty">No incidents match these filters.</div>
<?php else: ?>
    <div class="table-wrap">
        <table>
            <thead>
            <tr>
                <th>Ref</th><th>Message</th><th>Urgency</th><th>Needs</th><th>Place</th>
                <th class="num">Reports</th><th class="num">Trust</th><th>Status</th><th>Received</th>
            </tr>
            </thead>
            <tbody>
            <?php foreach ($incidents as $i): ?>
                <tr>
                    <td class="mono"><?= (int)$i['id'] ?></td>
                    <td class="summary-cell">
                        <a href="<?= url('/incidents/' . $i['id']) ?>"><?= e(mb_strimwidth($i['summary'], 0, 100, '...')) ?></a>
                        <div class="small muted"><?= e(label($i['category'])) ?></div>
                    </td>
                    <td><?= urgency_badge($i['urgency']) ?></td>
                    <td><?= needs_text($i['needs']) ?></td>
                    <td><?= $i['place_name'] ? e($i['place_name']) . '<div class="small muted">' . e($i['district']) . '</div>' : '<span class="muted">Unknown</span>' ?></td>
                    <td class="num"><?= (int)$i['report_count'] ?></td>
                    <td class="num"><?= trust_badge($i['trust_score']) ?></td>
                    <td><?= status_badge($i['status']) ?></td>
                    <td class="muted small"><?= e(time_ago($i['created_at'])) ?></td>
                </tr>
            <?php endforeach; ?>
            </tbody>
        </table>
    </div>

    <?php if ($pages > 1): ?>
        <nav class="pagination" aria-label="Pages">
            <?php if ($page > 1): ?><a href="<?= e($query($page - 1)) ?>">Previous</a><?php endif; ?>
            <span class="current"><?= $page ?></span>
            <span class="muted">of <?= $pages ?></span>
            <?php if ($page < $pages): ?><a href="<?= e($query($page + 1)) ?>">Next</a><?php endif; ?>
        </nav>
    <?php endif; ?>
<?php endif; ?>
