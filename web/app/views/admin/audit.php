<?php $title = 'Audit log'; require __DIR__ . '/_tabs.php'; ?>

<div class="table-wrap">
    <table>
        <thead><tr><th>When</th><th>Who</th><th>Action</th><th>Item</th><th>IP</th></tr></thead>
        <tbody>
        <?php foreach ($entries as $a): ?>
            <tr>
                <td class="small"><?= e(date('j M, H:i:s', strtotime($a['created_at']))) ?></td>
                <td><?= e($a['user_name'] ?? 'system') ?></td>
                <td class="mono"><?= e($a['action']) ?></td>
                <td class="small"><?= $a['entity'] ? e($a['entity'] . ' #' . $a['entity_id']) : '' ?></td>
                <td class="mono muted"><?= e($a['ip']) ?></td>
            </tr>
        <?php endforeach; ?>
        </tbody>
    </table>
</div>
